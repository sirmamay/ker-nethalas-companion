package com.sirmamay.kernethalas.data

import android.content.Context
import com.sirmamay.kernethalas.model.CharacterState
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

@Serializable
data class CharacterSlot(
    val id: String,
    val state: CharacterState
)

@Serializable
data class CharacterRoster(
    val activeId: String,
    val slots: List<CharacterSlot>
)

class CharacterStorage(context: Context) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val legacyFile = File(context.filesDir, "ker_nethalas_character.json")
    private val rosterFile = File(context.filesDir, "ker_nethalas_roster.json")

    fun loadRoster(): CharacterRoster {
        try {
            if (rosterFile.exists()) {
                val parsed = json.decodeFromString(CharacterRoster.serializer(), rosterFile.readText())
                if (parsed.slots.isNotEmpty()) {
                    val validActiveId = if (parsed.slots.any { it.id == parsed.activeId }) {
                        parsed.activeId
                    } else {
                        parsed.slots.first().id
                    }
                    return parsed.copy(activeId = validActiveId)
                }
            }
        } catch (_: Exception) {
            // Si el archivo del roster falla, intenta recuperar el guardado anterior
        }

        val initialState = loadLegacy()
        val firstSlot = CharacterSlot(id = UUID.randomUUID().toString(), state = initialState)
        val migrated = CharacterRoster(activeId = firstSlot.id, slots = listOf(firstSlot))
        saveRoster(migrated)
        return migrated
    }

    fun saveRoster(roster: CharacterRoster) {
        try {
            rosterFile.writeText(json.encodeToString(CharacterRoster.serializer(), roster))
        } catch (_: Exception) {
            // Manejo seguro si el almacenamiento falla momentáneamente
        }
    }

    private fun loadLegacy(): CharacterState {
        return try {
            if (legacyFile.exists()) {
                json.decodeFromString(CharacterState.serializer(), legacyFile.readText())
            } else {
                CharacterState()
            }
        } catch (_: Exception) {
            CharacterState()
        }
    }

    fun load(): CharacterState {
        val roster = loadRoster()
        return roster.slots.firstOrNull { it.id == roster.activeId }?.state ?: CharacterState()
    }

    fun save(state: CharacterState) {
        val roster = loadRoster()
        val updatedSlots = roster.slots.map { slot ->
            if (slot.id == roster.activeId) slot.copy(state = state) else slot
        }
        saveRoster(roster.copy(slots = updatedSlots))
    }
}