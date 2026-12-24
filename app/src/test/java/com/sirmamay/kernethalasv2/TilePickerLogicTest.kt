package com.sirmamay.kernethalasv2

import com.sirmamay.kernethalasv2.engine.ExplorationEngine
import com.sirmamay.kernethalasv2.model.CharacterState
import com.sirmamay.kernethalasv2.model.ExplorationState
import com.sirmamay.kernethalasv2.model.TileEntry
import com.sirmamay.kernethalasv2.engine.normalizeTileAssetPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

    @Test
    fun successiveEnterRoomPreservesPreviousTileWhenNullAndReplacesWhenProvided() {
        val s0 = ExplorationState(roomNumber = 0, currentTileName = "Inicio", currentTileFile = null)
        val s1 = ExplorationEngine.enterRoom(s0, "Sala 1", "tile_001", "map_tiles/tile_001.png", 1)
        val s2 = ExplorationEngine.enterRoom(s1, "Sala 2", "tile_002", null, 1)
        val s3 = ExplorationEngine.enterRoom(s2, "Sala 3", "tile_003", "map_tiles/tile_003.png", 1)

        assertEquals("map_tiles/tile_001.png", s1.currentTileFile)
        assertEquals("map_tiles/tile_001.png", s2.currentTileFile)
        assertEquals("map_tiles/tile_003.png", s3.currentTileFile)
        assertEquals(3, s3.roomNumber)
    }

    @Test
    fun consumeLightsourceClampsAtZero() {
        val player = CharacterState(lightsource = 1)
        val after = ExplorationEngine.consumeLightsource(player, 5)
        assertEquals(0, after.lightsource)
    }

    @Test
    fun normalizeTileAssetPathHandlesPrefixAndBackslashes() {
        assertEquals("map_tiles/tile_012.png", normalizeTileAssetPath("assets/map_tiles/tile_012.png"))
        assertEquals("map_tiles/tile_012.png", normalizeTileAssetPath("map_tiles\\tile_012.png"))
        assertEquals("map_tiles/tile_012.png", normalizeTileAssetPath("assets\\map_tiles\\tile_012.png"))
        assertNull(null as String?)
    }
}