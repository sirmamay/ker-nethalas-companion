package com.sirmamay.kernethalas.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sirmamay.kernethalas.R
import com.sirmamay.kernethalas.model.DungeonMapState
import com.sirmamay.kernethalas.model.TileType
import com.sirmamay.kernethalas.ui.theme.*

private enum class MapTool(val label: String, val tileType: TileType?, val color: Color) {
    MOVE("Hero", null, CrimsonAccent),
    ROOM("Room", TileType.ROOM, Color(0xFF334155)),
    CORRIDOR("Path", TileType.CORRIDOR, Color(0xFF232B38)),
    CAMP("Camp", TileType.CAMP, Color(0xFF2E6F40)),
    TRAP("Trap", TileType.TRAP, Color(0xFF9E2A2B)),
    LOCKED("Lock", TileType.LOCKED, Color(0xFFB07D2B)),
    LAIR("Lair", TileType.LAIR, Color(0xFF6B3FA0)),
    ERASE("Erase", null, Color(0xFF1A1E26))
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DungeonMapPane(map: DungeonMapState, vm: KerNethalasViewModel) {
    var activeTool by remember { mutableStateOf(MapTool.ROOM) }
    var cellSizeDp by remember { mutableIntStateOf(36) }
    var noteTarget by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }

    val currentKey = DungeonMapState.key(map.playerRow, map.playerCol)
    val currentCellNote = map.cells[currentKey]?.note.orEmpty()

    Column(
        modifier = Modifier.fillMaxSize().padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Barra superior: instrucciones, zoom y nuevo Domain
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.map_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { cellSizeDp = (cellSizeDp - 6).coerceAtLeast(24) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "Zoom out", modifier = Modifier.size(18.dp))
                }
                IconButton(
                    onClick = { cellSizeDp = (cellSizeDp + 6).coerceAtMost(54) },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Zoom in", modifier = Modifier.size(18.dp))
                }
                TextButton(onClick = { showClearDialog = true }) {
                    Text(stringResource(R.string.map_clear), color = CrimsonAccent)
                }
            }
        }

        // Paleta de herramientas desplazable horizontalmente
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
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
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Flag, contentDescription = null, tint = AmberToughness, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "(${map.playerRow},${map.playerCol}):$currentCellNote",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Cuadrícula táctil 15x15 con desplazamiento en ambos ejes
        Card(
            modifier = Modifier.fillMaxWidth().weight(1f),
            colors = CardDefaults.cardColors(containerColor = ObsidianBg)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .horizontalScroll(rememberScrollState())
                    .padding(8.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (r in 0 until map.gridSize) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            for (c in 0 until map.gridSize) {
                                val cellKey = DungeonMapState.key(r, c)
                                val cell = map.cells[cellKey]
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

                                Box(
                                    modifier = Modifier
                                        .size(cellSizeDp.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(bgColor)
                                        .border(
                                            width = if (isPlayerHere) 2.dp else 0.5.dp,
                                            color = if (isPlayerHere) AmberToughness else Color(0xFF262C38),
                                            shape = RoundedCornerShape(4.dp)
                                        )
                                        .combinedClickable(
                                            onClick = {
                                                when (activeTool) {
                                                    MapTool.MOVE -> vm.movePlayerOnMap(r, c)
                                                    MapTool.ERASE -> vm.paintMapCell(r, c, null)
                                                    else -> vm.paintMapCell(r, c, activeTool.tileType)
                                                }
                                            },
                                            onLongClick = { noteTarget = r to c }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    when {
                                        isPlayerHere -> Icon(
                                            Icons.Default.Person,
                                            contentDescription = "Hero",
                                            tint = Color.White,
                                            modifier = Modifier.size((cellSizeDp * 0.6f).dp)
                                        )
                                        cell?.type == TileType.CAMP -> Icon(
                                            Icons.Default.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size((cellSizeDp * 0.5f).dp)
                                        )
                                        cell?.type == TileType.TRAP -> Icon(
                                            Icons.Default.Warning,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size((cellSizeDp * 0.5f).dp)
                                        )
                                        cell?.type == TileType.LOCKED -> Icon(
                                            Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size((cellSizeDp * 0.5f).dp)
                                        )
                                        cell?.type == TileType.LAIR -> Text(
                                            text = "B",
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = (cellSizeDp * 0.38f).sp
                                        )
                                    }

                                    if (!cell?.note.isNullOrBlank()) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(2.dp)
                                                .size(6.dp)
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

    noteTarget?.let { (row, col) ->
        val existingNote = map.cells[DungeonMapState.key(row, col)]?.note.orEmpty()
        var text by remember(row, col) { mutableStateOf(existingNote) }

        AlertDialog(
            onDismissRequest = { noteTarget = null },
            title = { Text(stringResource(R.string.map_note_title, row, col)) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text(stringResource(R.string.map_note_placeholder)) },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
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