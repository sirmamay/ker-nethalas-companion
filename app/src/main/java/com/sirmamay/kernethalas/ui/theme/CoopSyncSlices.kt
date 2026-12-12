package com.sirmamay.kernethalas.ui.theme

import com.sirmamay.kernethalas.model.UsageDie
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class CoopDomainSlice(
    val tensionDie: UsageDie = UsageDie.D8,
    val defaultTensionDie: UsageDie = UsageDie.D8,
    val domainDie: UsageDie = UsageDie.D12,
    val lairFound: Boolean = false,
    val domainOverseerName: String = "",
    val domainInfluence: String = "",
    val overseerDefeated: Boolean = false,
    val thickDarknessActive: Boolean = false,
    val growingDarknessAlert: Boolean = false
)

@Serializable
data class CoopTurnSlice(
    val activeTurnPlayerId: String? = null,
    val turnSequence: Long = 0L,
    val lastTurnMessage: String = ""
)

object CoopSyncDiff {
    const val NODE_MAP = "mapJson"
    const val NODE_COMBAT = "combatJson"
    const val NODE_DOMAIN = "domainJson"
    const val NODE_GUIDE = "guideJson"
    const val NODE_TURN = "turnJson"

    fun encodeNodes(payload: CoopSharedPayload, json: Json): Map<String, String> {
        val domainSlice = CoopDomainSlice(
            tensionDie = payload.tensionDie,
            defaultTensionDie = payload.defaultTensionDie,
            domainDie = payload.domainDie,
            lairFound = payload.lairFound,
            domainOverseerName = payload.domainOverseerName,
            domainInfluence = payload.domainInfluence,
            overseerDefeated = payload.overseerDefeated,
            thickDarknessActive = payload.thickDarknessActive,
            growingDarknessAlert = payload.growingDarknessAlert
        )
        val turnSlice = CoopTurnSlice(
            activeTurnPlayerId = payload.activeTurnPlayerId,
            turnSequence = payload.turnSequence,
            lastTurnMessage = payload.lastTurnMessage
        )
        return mapOf(
            NODE_MAP to json.encodeToString(payload.dungeonMap),
            NODE_COMBAT to json.encodeToString(payload.combat),
            NODE_DOMAIN to json.encodeToString(domainSlice),
            NODE_GUIDE to json.encodeToString(payload.storyGuide),
            NODE_TURN to json.encodeToString(turnSlice)
        )
    }

    /**
     * Devuelve únicamente los sub-nodos que cambiaron respecto al último estado sincronizado.
     * Evita sobrescribir en Firebase un sub-nodo que no fue modificado localmente.
     */
    fun computeChangedNodes(
        previous: Map<String, String>,
        current: Map<String, String>
    ): Map<String, String> {
        return current.filter { (key, value) -> previous[key] != value }
    }
}
