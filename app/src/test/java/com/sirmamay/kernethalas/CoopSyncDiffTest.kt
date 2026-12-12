package com.sirmamay.kernethalas

import com.sirmamay.kernethalas.model.CombatSavedState
import com.sirmamay.kernethalas.model.DungeonMapState
import com.sirmamay.kernethalas.model.UsageDie
import com.sirmamay.kernethalas.ui.theme.CoopSharedPayload
import com.sirmamay.kernethalas.ui.theme.CoopSyncDiff
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoopSyncDiffTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun computeChangedNodes_emptyWhenNothingChanged() {
        val payload = CoopSharedPayload()
        val encoded = CoopSyncDiff.encodeNodes(payload, json)
        val diff = CoopSyncDiff.computeChangedNodes(encoded, encoded)
        assertTrue(diff.isEmpty())
    }

    @Test
    fun computeChangedNodes_onlyEmitsMapNode_whenOnlyMapChanges() {
        val base = CoopSharedPayload()
        val next = base.copy(dungeonMap = DungeonMapState(playerRow = 9, playerCol = 3))

        val prevNodes = CoopSyncDiff.encodeNodes(base, json)
        val currNodes = CoopSyncDiff.encodeNodes(next, json)
        val diff = CoopSyncDiff.computeChangedNodes(prevNodes, currNodes)

        assertEquals(setOf(CoopSyncDiff.NODE_MAP), diff.keys)
    }

    @Test
    fun computeChangedNodes_emitsOnlyCombatAndTurn_whenBothChange() {
        val base = CoopSharedPayload()
        val next = base.copy(
            combat = CombatSavedState(round = 4),
            activeTurnPlayerId = "p2",
            turnSequence = 5L,
            lastTurnMessage = "Tu turno"
        )

        val prevNodes = CoopSyncDiff.encodeNodes(base, json)
        val currNodes = CoopSyncDiff.encodeNodes(next, json)
        val diff = CoopSyncDiff.computeChangedNodes(prevNodes, currNodes)

        assertEquals(setOf(CoopSyncDiff.NODE_COMBAT, CoopSyncDiff.NODE_TURN), diff.keys)
    }

    @Test
    fun computeChangedNodes_domainChangeDoesNotTouchMapOrCombat() {
        val base = CoopSharedPayload(domainDie = UsageDie.D12)
        val next = base.copy(domainDie = UsageDie.D10, lairFound = false)

        val prevNodes = CoopSyncDiff.encodeNodes(base, json)
        val currNodes = CoopSyncDiff.encodeNodes(next, json)
        val diff = CoopSyncDiff.computeChangedNodes(prevNodes, currNodes)

        assertEquals(setOf(CoopSyncDiff.NODE_DOMAIN), diff.keys)
    }
}
