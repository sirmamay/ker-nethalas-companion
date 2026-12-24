package com.sirmamay.kernethalasv2

import com.sirmamay.kernethalasv2.engine.ExplorationEngine
import com.sirmamay.kernethalasv2.model.CharacterState
import com.sirmamay.kernethalasv2.model.ExplorationState
import com.sirmamay.kernethalasv2.model.TileEntry
import org.junit.Assert.assertEquals
import org.junit.Test

class TilePickerLogicTest {
    @Test
    fun tileEntryFormattingWorksWithAndWithoutCategory() {
        val roomTile = TileEntry(roll = 77, file = "map_tiles/tile_077.png", category = "room")
        val plainTile = TileEntry(roll = 5, file = "map_tiles/tile_005.png", category = "")

        assertEquals("tile_077", roomTile.id)
        assertEquals("Tile #77 · room", roomTile.label)
        assertEquals("Tile #5", plainTile.label)
    }

    @Test
    fun enterRoomPersistsTileFileAndConsumesLight() {
        val initial = ExplorationState(roomNumber = 4, currentTileName = "Entrada")
        val next = ExplorationEngine.enterRoom(
            state = initial,
            tileName = "Tile #77 · room",
            tileId = "tile_077",
            lightCost = 1,
            tileFile = "map_tiles/tile_077.png"
        )
        val playerAfter = ExplorationEngine.consumeLightsource(CharacterState(lightsource = 12), 1)

        assertEquals(5, next.roomNumber)
        assertEquals("tile_077", next.currentTileId)
        assertEquals("map_tiles/tile_077.png", next.currentTileFile)
        assertEquals(11, playerAfter.lightsource)
    }
}