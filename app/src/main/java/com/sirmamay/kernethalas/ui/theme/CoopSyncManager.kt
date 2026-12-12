package com.sirmamay.kernethalas.ui.theme

import android.content.Context
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.sirmamay.kernethalas.model.CharacterState
import com.sirmamay.kernethalas.model.CombatSavedState
import com.sirmamay.kernethalas.model.DungeonMapState
import com.sirmamay.kernethalas.model.UsageDie
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

@Serializable
data class CoopSharedPayload(
    val dungeonMap: DungeonMapState = DungeonMapState(),
    val tensionDie: UsageDie = UsageDie.D8,
    val defaultTensionDie: UsageDie = UsageDie.D8,
    val domainDie: UsageDie = UsageDie.D12,
    val lairFound: Boolean = false,
    val domainOverseerName: String = "",
    val domainInfluence: String = "",
    val overseerDefeated: Boolean = false,
    val thickDarknessActive: Boolean = false,
    val growingDarknessAlert: Boolean = false,
    val combat: CombatSavedState = CombatSavedState(),
    val storyGuide: StoryGuideSession = StoryGuideSession(),
    val activeTurnPlayerId: String? = null,
    val turnSequence: Long = 0L,
    val lastTurnMessage: String = ""
)

@Serializable
data class CoopPlayerStatus(
    val playerId: String = "",
    val name: String = "Sobreviviente",
    val level: Int = 1,
    val health: Int = 12,
    val maxHealth: Int = 12,
    val toughness: Int = 18,
    val maxToughness: Int = 18,
    val lightsource: Int = 20,
    val maxLightsource: Int = 20,
    val lastSeen: Long = 0L
)

data class CoopUiState(
    val roomCode: String? = null,
    val isConnecting: Boolean = false,
    val errorMessage: String? = null,
    val localPlayerId: String = "",
    val players: List<CoopPlayerStatus> = emptyList(),
    val activeTurnPlayerId: String? = null,
    val turnSequence: Long = 0L,
    val lastTurnMessage: String = ""
) {
    val isConnected: Boolean get() = !roomCode.isNullOrBlank()
    val partners: List<CoopPlayerStatus> get() = players.filter { it.playerId != localPlayerId }
    val isMyTurn: Boolean get() = isConnected && !activeTurnPlayerId.isNullOrBlank() && activeTurnPlayerId == localPlayerId
}

class CoopSyncManager(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("ker_nethalas_coop", Context.MODE_PRIVATE)
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val localPlayerId: String = prefs.getString("player_id", null)
        ?: UUID.randomUUID().toString().take(8).also {
            prefs.edit().putString("player_id", it).apply()
        }

    private val _uiState = MutableStateFlow(CoopUiState(localPlayerId = localPlayerId))
    val uiState: StateFlow<CoopUiState> = _uiState.asStateFlow()

    private val _incomingPayload = MutableStateFlow<CoopSharedPayload?>(null)
    val incomingPayload: StateFlow<CoopSharedPayload?> = _incomingPayload.asStateFlow()

    private var roomRef: DatabaseReference? = null
    private var roomListener: ValueEventListener? = null
    private var lastSyncedPayloadJson: String? = null
    private var lastPushedPlayerJson: String? = null
    private var lastNotifiedTurnSeq: Long = 0L

    private fun roomsRoot(): DatabaseReference {
        return FirebaseDatabase.getInstance().reference.child("rooms")
    }

    private fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..4).map { chars.random() }.joinToString("")
    }

    fun createRoom(initialPayload: CoopSharedPayload, localChar: CharacterState) {
        disconnect()
        val code = generateRoomCode()
        _uiState.update { it.copy(isConnecting = true, errorMessage = null) }

        runCatching {
            val ref = roomsRoot().child(code)
            val seededPayload = initialPayload.copy(
                activeTurnPlayerId = localPlayerId,
                turnSequence = 0L,
                lastTurnMessage = ""
            )
            val payloadJson = json.encodeToString(seededPayload)
            val playerJson = json.encodeToString(localChar.toPlayerStatus(localPlayerId))
            val initialData = mapOf(
                "createdAt" to System.currentTimeMillis(),
                "payloadJson" to payloadJson,
                "updatedBy" to localPlayerId,
                "players" to mapOf(localPlayerId to playerJson)
            )
            lastSyncedPayloadJson = payloadJson
            lastPushedPlayerJson = playerJson
            lastNotifiedTurnSeq = 0L

            ref.setValue(initialData)
                .addOnSuccessListener {
                    _uiState.update { it.copy(activeTurnPlayerId = localPlayerId, turnSequence = 0L, lastTurnMessage = "") }
                    attachToRoom(code, ref)
                }
                .addOnFailureListener { err ->
                    _uiState.update {
                        it.copy(
                            isConnecting = false,
                            errorMessage = "No se pudo crear la sala: ${err.localizedMessage ?: "revisa tu conexión"}"
                        )
                    }
                }
        }.onFailure { err ->
            _uiState.update {
                it.copy(
                    isConnecting = false,
                    errorMessage = "Error Firebase: ${err.localizedMessage ?: "verifica google-services.json"}"
                )
            }
        }
    }

    fun joinRoom(rawCode: String, localChar: CharacterState) {
        val code = rawCode.trim().uppercase().filter { it.isLetterOrDigit() }
        if (code.length < 4) {
            _uiState.update { it.copy(errorMessage = "Escribe el código de 4 caracteres.") }
            return
        }
        disconnect()
        _uiState.update { it.copy(isConnecting = true, errorMessage = null) }

        runCatching {
            val ref = roomsRoot().child(code)
            ref.get()
                .addOnSuccessListener { snap ->
                    if (!snap.exists()) {
                        _uiState.update {
                            it.copy(
                                isConnecting = false,
                                errorMessage = "No existe ninguna sala con el código $code."
                            )
                        }
                        return@addOnSuccessListener
                    }
                    attachToRoom(code, ref)
                    pushLocalPlayer(localChar, force = true)
                }
                .addOnFailureListener { err ->
                    _uiState.update {
                        it.copy(
                            isConnecting = false,
                            errorMessage = "No se pudo unir: ${err.localizedMessage ?: "revisa tu conexión"}"
                        )
                    }
                }
        }.onFailure { err ->
            _uiState.update {
                it.copy(
                    isConnecting = false,
                    errorMessage = "Error Firebase: ${err.localizedMessage ?: "verifica google-services.json"}"
                )
            }
        }
    }

    private fun attachToRoom(code: String, ref: DatabaseReference) {
        roomRef = ref
        ref.child("players").child(localPlayerId).onDisconnect().removeValue()

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (!snapshot.exists()) return

                val remotePayloadJson = snapshot.child("payloadJson").getValue(String::class.java)
                val updatedBy = snapshot.child("updatedBy").getValue(String::class.java)

                var nextTurnPlayer = _uiState.value.activeTurnPlayerId
                var nextTurnSeq = _uiState.value.turnSequence
                var nextTurnMsg = _uiState.value.lastTurnMessage

                if (!remotePayloadJson.isNullOrBlank()) {
                    runCatching { json.decodeFromString<CoopSharedPayload>(remotePayloadJson) }
                        .onSuccess { decoded ->
                            nextTurnPlayer = decoded.activeTurnPlayerId
                            nextTurnSeq = decoded.turnSequence
                            nextTurnMsg = decoded.lastTurnMessage

                            if (updatedBy != localPlayerId &&
                                decoded.turnSequence > lastNotifiedTurnSeq &&
                                decoded.activeTurnPlayerId == localPlayerId
                            ) {
                                lastNotifiedTurnSeq = decoded.turnSequence
                                CoopTurnNotifier.notifyTurn(
                                    context = appContext,
                                    title = "¡Es tu turno en Ker Nethalas!",
                                    message = decoded.lastTurnMessage.ifBlank { "Tu compañero terminó su parte." }
                                )
                            }

                            if (remotePayloadJson != lastSyncedPayloadJson && updatedBy != localPlayerId) {
                                lastSyncedPayloadJson = remotePayloadJson
                                _incomingPayload.value = decoded
                            }
                        }
                }

                val parsedPlayers = mutableListOf<CoopPlayerStatus>()
                snapshot.child("players").children.forEach { child ->
                    val raw = child.getValue(String::class.java) ?: return@forEach
                    runCatching { json.decodeFromString<CoopPlayerStatus>(raw) }
                        .onSuccess { parsedPlayers.add(it) }
                }

                _uiState.update {
                    it.copy(
                        roomCode = code,
                        isConnecting = false,
                        errorMessage = null,
                        players = parsedPlayers.sortedBy { p -> p.name },
                        activeTurnPlayerId = nextTurnPlayer,
                        turnSequence = nextTurnSeq,
                        lastTurnMessage = nextTurnMsg
                    )
                }
            }

            override fun onCancelled(error: DatabaseError) {
                _uiState.update {
                    it.copy(
                        isConnecting = false,
                        errorMessage = "Conexión cancelada: ${error.message}"
                    )
                }
            }
        }

        roomListener = listener
        ref.addValueEventListener(listener)
    }

    fun consumeIncomingPayload() {
        _incomingPayload.value = null
    }

    fun passTurnToPartner(
        senderName: String,
        basePayload: CoopSharedPayload,
        customMessage: String = ""
    ) {
        val partner = _uiState.value.partners.firstOrNull()
        val targetId = partner?.playerId ?: return
        val nextSeq = maxOf(_uiState.value.turnSequence, basePayload.turnSequence) + 1L
        val msg = customMessage.ifBlank { "$senderName terminó su parte. ¡Te toca!" }

        val updated = basePayload.copy(
            activeTurnPlayerId = targetId,
            turnSequence = nextSeq,
            lastTurnMessage = msg
        )
        _uiState.update {
            it.copy(
                activeTurnPlayerId = targetId,
                turnSequence = nextSeq,
                lastTurnMessage = msg
            )
        }
        pushSharedPayload(updated)
    }

    fun pushSharedPayload(payload: CoopSharedPayload) {
        val ref = roomRef ?: return
        val encoded = json.encodeToString(payload)
        if (encoded == lastSyncedPayloadJson) return
        lastSyncedPayloadJson = encoded
        ref.updateChildren(
            mapOf(
                "payloadJson" to encoded,
                "updatedBy" to localPlayerId,
                "updatedAt" to System.currentTimeMillis()
            )
        )
    }

    fun pushLocalPlayer(state: CharacterState, force: Boolean = false) {
        val ref = roomRef ?: return
        val status = state.toPlayerStatus(localPlayerId)
        val encoded = json.encodeToString(status)
        if (!force && encoded == lastPushedPlayerJson) return
        lastPushedPlayerJson = encoded
        ref.child("players").child(localPlayerId).setValue(encoded)
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun disconnect() {
        val ref = roomRef
        val listener = roomListener
        if (ref != null && listener != null) {
            ref.removeEventListener(listener)
            ref.child("players").child(localPlayerId).removeValue()
        }
        roomRef = null
        roomListener = null
        lastSyncedPayloadJson = null
        lastPushedPlayerJson = null
        lastNotifiedTurnSeq = 0L
        _incomingPayload.value = null
        _uiState.update {
            it.copy(
                roomCode = null,
                isConnecting = false,
                players = emptyList(),
                activeTurnPlayerId = null,
                turnSequence = 0L,
                lastTurnMessage = ""
            )
        }
    }
}

private fun CharacterState.toPlayerStatus(playerId: String) = CoopPlayerStatus(
    playerId = playerId,
    name = name,
    level = level,
    health = health,
    maxHealth = maxHealth,
    toughness = toughness,
    maxToughness = maxToughness,
    lightsource = lightsource,
    maxLightsource = maxLightsource,
    lastSeen = System.currentTimeMillis()
)