package com.sirmamay.kernethalas.ui

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sirmamay.kernethalas.R
import com.sirmamay.kernethalas.model.DungeonMapState
import com.sirmamay.kernethalas.model.TileType
import com.sirmamay.kernethalas.ui.theme.*
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.random.Random

private enum class MapTool(val label: String, val tileType: TileType?, val color: Color) {
    TILE("Loseta", TileType.ROOM, Color(0xFF475569)),
    ROTATE("Rotar", null, AmberToughness),
    MOVE("Héroe", null, CrimsonAccent),
    CAMP("Camp", TileType.CAMP, Color(0xFF2E6F40)),
    TRAP("Trampa", TileType.TRAP, Color(0xFF9E2A2B)),
    LOCKED("Bloqueo", TileType.LOCKED, Color(0xFFB07D2B)),
    LAIR("Guarida", TileType.LAIR, Color(0xFF6B3FA0)),
    ERASE("Borrar", null, Color(0xFF1A1E26))
}

@Serializable
private data class PlacedTileVisual(
    val tileId: Int,
    val rotation: Int = 0
)

private object MapTileVisualStore {
    private const val PREFS_NAME = "ker_nethalas_map_tiles"
    private const val KEY_PLACED = "placed_tiles_json"
    private val json = Json { ignoreUnknownKeys = true }

    fun load(context: Context): Map<String, PlacedTileVisual> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PLACED, null)
            ?: return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, PlacedTileVisual>>(raw)
        }.getOrDefault(emptyMap())
    }

    fun save(context: Context, tiles: Map<String, PlacedTileVisual>) {
        val encoded = runCatching { json.encodeToString(tiles) }.getOrNull() ?: return
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PLACED, encoded)
            .apply()
    }
}

private object MapTileAssetCache {
    private val cache = ConcurrentHashMap<Int, ImageBitmap>()

    fun get(context: Context, tileId: Int): ImageBitmap? {
        if (tileId !in 1..100) return null
        cache[tileId]?.let { return it }
        val path = String.format(Locale.US, "map_tiles/tile_%03d.png", tileId)
        val loaded = runCatching {
            context.assets.open(path).use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
            }
        }.getOrNull()
        if (loaded != null) {
            cache[tileId] = loaded
        }
        return loaded
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DungeonMapPane(map: DungeonMapState, vm: KerNethalasViewModel) {
    val context = LocalContext.current

    var activeTool by remember { mutableStateOf(MapTool.TILE) }
    var cellSizeDp by remember { mutableIntStateOf(52) }
    var noteTarget by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }
    var showTilePicker by remember { mutableStateOf(false) }

    var selectedTileId by remember { mutableIntStateOf(26) }
    var brushRotation by remember { mutableIntStateOf(0) }
    var placedTiles by remember { mutableStateOf(MapTileVisualStore.load(context)) }

    fun updatePlacedTiles(transform: (Map<String, PlacedTileVisual>) -> Map<String, PlacedTileVisual>) {
        val next = transform(placedTiles)
        placedTiles = next
        MapTileVisualStore.save(context, next)
    }

    val currentKey = DungeonMapState.key(map.playerRow, map.playerCol)
    val currentCellNote = map.cells[currentKey]?.note.orEmpty()
    val brushBitmap = remember(selectedTileId) { MapTileAssetCache.get(context, selectedTileId) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Barra superior: instrucciones, zoom y limpiar Domain
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.map_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { cellSizeDp = (cellSizeDp - 8).coerceAtLeast(32) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "Alejar", modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = { cellSizeDp = (cellSizeDp + 8).coerceAtMost(96) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Acercar", modifier = Modifier.size(18.dp))
                }
                TextButton(onClick = { showClearDialog = true }) {
                    Text(stringResource(R.string.map_clear), color = CrimsonAccent)
                }
            }
        }

        // Selector de loseta D100 (vista previa, aleatorio, rotación y galería)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = CryptVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(ObsidianBg)
                        .border(1.dp, AmberToughness, RoundedCornerShape(4.dp))
                        .clickable { showTilePicker = true },
                    contentAlignment = Alignment.Center
                ) {
                    if (brushBitmap != null) {
                        Image(
                            bitmap = brushBitmap,
                            contentDescription = "Loseta #$selectedTileId",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier
                                .fillMaxSize()
                                .rotate(brushRotation.toFloat())
                        )
                    } else {
                        Text("#$selectedTileId", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "#$selectedTileId · ${if (selectedTileId <= 25) "Pasillo" else "Cuarto"}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = "Rotación: ${brushRotation}°",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                FilledTonalButton(
                    onClick = {
                        selectedTileId = Random.nextInt(1, 101)
                        brushRotation = 0
                        activeTool = MapTool.TILE
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("D100", fontSize = 12.sp)
                }

                IconButton(
                    onClick = {
                        brushRotation = (brushRotation + 90) % 360
                        activeTool = MapTool.TILE
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.Default.RotateRight, contentDescription = "Rotar 90°")
                }

                OutlinedButton(
                    onClick = { showTilePicker = true },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("Elegir", fontSize = 12.sp)
                }
            }
        }

        // Paleta de herramientas desplazable horizontalmente
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MapTool.entries.forEach { tool ->
                val selected = activeTool == tool
                FilterChip(
                    selected = selected,
                    onClick = { activeTool = tool },
                    label = { Text(tool.label, fontSize = 12.sp) },
                    leadingIcon = {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(tool.color)
                        )
                    }
                )
            }
        }

        // Nota de la casilla actual del jugador (si existe)
        if (currentCellNote.isNotBlank()) {
            Card(colors = CardDefaults.cardColors(containerColor = CryptVariant)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Flag, contentDescription = null, tint = AmberToughness, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "(${map.playerRow},${map.playerCol}): $currentCellNote",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Cuadrícula táctil con losetas PNG y desplazamiento en ambos ejes
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            colors = CardDefaults.cardColors(containerColor = ObsidianBg)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState())
                    .padding(8.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    for (r in 0 until map.gridSize) {
                        Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                            for (c in 0 until map.gridSize) {
                                val cellKey = DungeonMapState.key(r, c)
                                val cell = map.cells[cellKey]
                                val visual = placedTiles[cellKey]
                                val tileBitmap = remember(visual?.tileId) {
                                    visual?.let { MapTileAssetCache.get(context, it.tileId) }
                                }
                                val isPlayerHere = (r == map.playerRow && c == map.playerCol)

                                val bgColor = when (cell?.type) {
                                    TileType.ROOM -> Color(0xFF334155)
                                    TileType.CORRIDOR -> Color(0xFF232B38)
                                    TileType.CAMP -> Color(0xFF2E6F40)
                                    TileType.TRAP -> Color(0xFF9E2A2B)
                                    TileType.LOCKED -> Color(0xFFB07D2B)
                                    TileType.LAIR -> Color(0xFF6B3FA0)
                                    null -> Color(0xFF141820)
                                }

                                val markerTint = when (cell?.type) {
                                    TileType.CAMP -> Color(0x662E6F40)
                                    TileType.TRAP -> Color(0x669E2A2B)
                                    TileType.LOCKED -> Color(0x66B07D2B)
                                    TileType.LAIR -> Color(0x666B3FA0)
                                    else -> Color.Transparent
                                }

                                Box(
                                    modifier = Modifier
                                        .size(cellSizeDp.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(bgColor)
                                        .border(
                                            width = if (isPlayerHere) 2.dp else 0.5.dp,
                                            color = if (isPlayerHere) AmberToughness else Color(0xFF262C38),
                                            shape = RoundedCornerShape(2.dp)
                                        )
                                        .combinedClickable(
                                            onClick = {
                                                when (activeTool) {
                                                    MapTool.TILE -> {
                                                        val autoType = if (selectedTileId <= 25) TileType.CORRIDOR else TileType.ROOM
                                                        vm.paintMapCell(r, c, autoType)
                                                        updatePlacedTiles {
                                                            it + (cellKey to PlacedTileVisual(selectedTileId, brushRotation))
                                                        }
                                                    }
                                                    MapTool.ROTATE -> {
                                                        val existing = placedTiles[cellKey]
                                                        if (existing != null) {
                                                            updatePlacedTiles {
                                                                it + (cellKey to existing.copy(rotation = (existing.rotation + 90) % 360))
                                                            }
                                                        }
                                                    }
                                                    MapTool.MOVE -> vm.movePlayerOnMap(r, c)
                                                    MapTool.ERASE -> {
                                                        vm.paintMapCell(r, c, null)
                                                        updatePlacedTiles { it - cellKey }
                                                    }
                                                    else -> vm.paintMapCell(r, c, activeTool.tileType)
                                                }
                                            },
                                            onLongClick = { noteTarget = r to c }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    // Imagen PNG del cuarto/pasillo
                                    if (tileBitmap != null && visual != null) {
                                        Image(
                                            bitmap = tileBitmap,
                                            contentDescription = "Loseta #${visual.tileId}",
                                            contentScale = ContentScale.FillBounds,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .rotate(visual.rotation.toFloat())
                                        )
                                        if (markerTint != Color.Transparent) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(markerTint)
                                            )
                                        }
                                    }

                                    // Ícono de héroe o marcador especial
                                    when {
                                        isPlayerHere -> Box(
                                            modifier = Modifier
                                                .size((cellSizeDp * 0.52f).dp)
                                                .clip(CircleShape)
                                                .background(CrimsonAccent.copy(alpha = 0.88f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.Person,
                                                contentDescription = "Héroe",
                                                tint = Color.White,
                                                modifier = Modifier.size((cellSizeDp * 0.36f).dp)
                                            )
                                        }
                                        cell?.type == TileType.CAMP -> MarkerBadge(cellSizeDp, Color(0xCC2E6F40)) {
                                            Icon(Icons.Default.LocalFireDepartment, null, tint = Color.White, modifier = Modifier.size((cellSizeDp * 0.34f).dp))
                                        }
                                        cell?.type == TileType.TRAP -> MarkerBadge(cellSizeDp, Color(0xCC9E2A2B)) {
                                            Icon(Icons.Default.Warning, null, tint = Color.White, modifier = Modifier.size((cellSizeDp * 0.34f).dp))
                                        }
                                        cell?.type == TileType.LOCKED -> MarkerBadge(cellSizeDp, Color(0xCCB07D2B)) {
                                            Icon(Icons.Default.Lock, null, tint = Color.White, modifier = Modifier.size((cellSizeDp * 0.34f).dp))
                                        }
                                        cell?.type == TileType.LAIR -> MarkerBadge(cellSizeDp, Color(0xCC6B3FA0)) {
                                            Text("B", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = (cellSizeDp * 0.28f).sp)
                                        }
                                    }

                                    // Indicador de nota
                                    if (!cell?.note.isNullOrBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(2.dp)
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(AmberToughness)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Galería visual de las 100 losetas D100
    if (showTilePicker) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showTilePicker = false },
            sheetState = sheetState
        ) {
            TilePickerSheet(
                selectedTileId = selectedTileId,
                onSelectTile = { id ->
                    selectedTileId = id
                    brushRotation = 0
                    activeTool = MapTool.TILE
                    showTilePicker = false
                }
            )
        }
    }

    // Diálogo de nota y rotación rápida por pulsación larga
    noteTarget?.let { (row, col) ->
        val cellKey = DungeonMapState.key(row, col)
        val existingNote = map.cells[cellKey]?.note.orEmpty()
        val existingVisual = placedTiles[cellKey]
        var text by remember(row, col) { mutableStateOf(existingNote) }

        AlertDialog(
            onDismissRequest = { noteTarget = null },
            title = { Text(stringResource(R.string.map_note_title, row, col)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (existingVisual != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Loseta #${existingVisual.tileId} (${existingVisual.rotation}°)",
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberToughness
                            )
                            OutlinedButton(
                                onClick = {
                                    updatePlacedTiles {
                                        it + (cellKey to existingVisual.copy(rotation = (existingVisual.rotation + 90) % 360))
                                    }
                                },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Default.RotateRight, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("90°", fontSize = 12.sp)
                            }
                        }
                    }
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        placeholder = { Text(stringResource(R.string.map_note_placeholder)) },
                        singleLine = false,
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.updateMapCellNote(row, col, text)
                    noteTarget = null
                }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = { noteTarget = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(stringResource(R.string.map_clear)) },
            text = { Text(stringResource(R.string.map_clear_confirm)) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent),
                    onClick = {
                        vm.clearDungeonMap()
                        updatePlacedTiles { emptyMap() }
                        showClearDialog = false
                    }
                ) { Text(stringResource(R.string.clear)) }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

@Composable
private fun MarkerBadge(
    cellSizeDp: Int,
    background: Color,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .size((cellSizeDp * 0.48f).dp)
            .clip(CircleShape)
            .background(background),
        contentAlignment = Alignment.Center,
        content = content
    )
}

@Composable
private fun TilePickerSheet(
    selectedTileId: Int,
    onSelectTile: (Int) -> Unit
) {
    val context = LocalContext.current
    var category by remember { mutableStateOf("ALL") }
    var numberQuery by remember { mutableStateOf("") }

    val tileIds = remember(category, numberQuery) {
        val base = when (category) {
            "CORRIDORS" -> (1..25).toList()
            "ROOMS" -> (26..100).toList()
            else -> (1..100).toList()
        }
        val q = numberQuery.trim()
        if (q.isEmpty()) base else base.filter { it.toString().contains(q) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Losetas D100 (${tileIds.size})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            FilledTonalButton(onClick = { onSelectTile(Random.nextInt(1, 101)) }) {
                Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Tirar D100")
            }
        }

        OutlinedTextField(
            value = numberQuery,
            onValueChange = { input -> numberQuery = input.filter { it.isDigit() }.take(3) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            placeholder = { Text("Buscar por tirada (ej. 14, 58, 100)...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (numberQuery.isNotEmpty()) {
                    IconButton(onClick = { numberQuery = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Limpiar")
                    }
                }
            }
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = category == "ALL",
                onClick = { category = "ALL" },
                label = { Text("Todas (1-100)") }
            )
            FilterChip(
                selected = category == "CORRIDORS",
                onClick = { category = "CORRIDORS" },
                label = { Text("Pasillos (1-25)") }
            )
            FilterChip(
                selected = category == "ROOMS",
                onClick = { category = "ROOMS" },
                label = { Text("Cuartos (26-100)") }
            )
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 72.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(420.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(tileIds, key = { it }) { id ->
                val bmp = remember(id) { MapTileAssetCache.get(context, id) }
                val isSelected = id == selectedTileId
                Box(
                    modifier = Modifier
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .background(ObsidianBg)
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) AmberToughness else Color(0xFF2D3545),
                            shape = RoundedCornerShape(6.dp)
                        )
                        .clickable { onSelectTile(id) }
                ) {
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = "Loseta #$id",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .background(Color(0xCC000000), RoundedCornerShape(bottomEnd = 4.dp))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = "#$id",
                            color = if (isSelected) AmberToughness else Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}