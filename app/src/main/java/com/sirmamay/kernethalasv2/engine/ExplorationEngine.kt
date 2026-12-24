package com.sirmamay.kernethalasv2.engine

import com.sirmamay.kernethalasv2.model.*

object ExplorationEngine {

    fun stepTension(state: ExplorationState, roll: Int, threshold: Int = 1): ExplorationState {
        val clamped = roll.coerceIn(1, state.tensionDie.label.removePrefix("D").toIntOrNull() ?: 8)
        val triggered = clamped <= threshold
        val nextSteps = state.tensionSteps + 1
        val nextPhase = if (triggered) ExplorationPhase.ENCOUNTER_TRIGGERED else ExplorationPhase.ROOM_ROLL

        return state.copy(
            tensionSteps = nextSteps,
            phase = nextPhase,
            log = state.log + CombatLogItem(
                round = state.roomNumber,
                summary = if (triggered) {
                    "Tension ${state.tensionDie.label}[$clamped] <= $threshold -> ¡Encuentro detonado!"
                } else {
                    "Tension ${state.tensionDie.label}[$clamped] > $threshold -> Sin encuentro."
                },
                ruleRefs = listOf("domain_mapping_loop")
            )
        )
    }

    fun enterRoom(
        state: ExplorationState,
        tileName: String,
        tileId: String = "",
        tileFile: String? = null,
        lightCost: Int = 1
    ): ExplorationState {
        val nextRoom = state.roomNumber + 1
        return state.copy(
            roomNumber = nextRoom,
            currentTileId = tileId,
            currentTileName = tileName,
            currentTileFile = tileFile ?: state.currentTileFile,
            recentTileFiles = run {
                val nextFile = tileFile ?: state.currentTileFile
                if (nextFile.isNullOrBlank()) state.recentTileFiles
                else (listOf(nextFile) + state.recentTileFiles.filterNot { it == nextFile }).take(8)
            },
            phase = ExplorationPhase.ROOM_FEATURES,
            log = state.log + CombatLogItem(
                round = nextRoom,
                summary = "Sala #$nextRoom · $tileName (Luz -$lightCost).",
                ruleRefs = listOf("domain_mapping_loop")
            )
        )
    }

    fun consumeLightsource(player: CharacterState, amount: Int = 1): CharacterState =
        player.copy(lightsource = (player.lightsource - amount).coerceAtLeast(0))

    fun prepareEncounter(
        state: ExplorationState,
        creatureId: String,
        count: Int
    ): ExplorationState = state.copy(
        phase = ExplorationPhase.ENCOUNTER_TRIGGERED,
        pendingEncounterCreatureId = creatureId,
        pendingEncounterCount = count.coerceIn(1, 6)
    )
}

fun normalizeTileAssetPath(assetPath: String): String =
    assetPath.replace("\\", "/").removePrefix("assets/")
