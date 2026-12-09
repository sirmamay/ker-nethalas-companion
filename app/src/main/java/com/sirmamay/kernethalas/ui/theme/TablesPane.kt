package com.sirmamay.kernethalas.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sirmamay.kernethalas.R
import com.sirmamay.kernethalas.model.LookupTable
import com.sirmamay.kernethalas.model.ReferenceDatabase
import com.sirmamay.kernethalas.model.TableEntry
import com.sirmamay.kernethalas.ui.theme.*
import kotlin.random.Random

private const val TRAITS_MODE_ID = "__traits__"

private data class TableGroup(
    val title: String,
    val tableIds: List<String>
)

private val TABLE_GROUPS = listOf(
    TableGroup(
        title = "Exploración",
        tableIds = listOf(
            "corridor_description",
            "room_description",
            "events",
            "traps",
            "scavenging"
        )
    ),
    TableGroup(
        title = "Combate",
        tableIds = listOf(
            "combat_encounters_a",
            "combat_encounters_b",
            "fumbles"
        )
    ),
    TableGroup(
        title = "Botín y Equipo",
        tableIds = listOf(
            "spoils",
            "precious_items",
            "potions",
            "resources",
            "potion_aging"
        )
    ),
    TableGroup(
        title = "Campamento y Tensión",
        tableIds = listOf(
            "growing_darkness",
            "camp_check"
        )
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TablesPane(
    db: ReferenceDatabase,
    selectedTableId: String,
    onSelectTableId: (String) -> Unit,
    vm: KerNethalasViewModel
) {
    var rollInput by remember(selectedTableId) { mutableStateOf("") }
    var traitQuery by remember { mutableStateOf("") }
    var appliedActionTag by remember(selectedTableId, rollInput) { mutableStateOf<String?>(null) }
    var showTablePicker by remember { mutableStateOf(false) }

    val activeTable: LookupTable? = db.tables.firstOrNull { it.id == selectedTableId }
        ?: db.tables.firstOrNull()
    val isTraitsMode = selectedTableId == TRAITS_MODE_ID

    val groupedTables = remember(db.tables) {
        val byId = db.tables.associateBy { it.id }
        val assignedIds = mutableSetOf<String>()
        val result = mutableListOf<Pair<String, List<LookupTable>>>()

        TABLE_GROUPS.forEach { group ->
            val itemsInGroup = group.tableIds.mapNotNull { id ->
                byId[id]?.also { assignedIds.add(id) }
            }
            if (itemsInGroup.isNotEmpty()) {
                result.add(group.title to itemsInGroup)
            }
        }

        val leftovers = db.tables.filterNot { it.id in assignedIds }
        if (leftovers.isNotEmpty()) {
            result.add("Otras tablas" to leftovers)
        }
        result
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Barra superior fija: selector de tabla (abre hoja agrupada) + chip de Rasgos
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                onClick = { showTablePicker = true },
                shape = MaterialTheme.shapes.small,
                color = if (!isTraitsMode) CryptVariant else CryptSurface,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (!isTraitsMode) AmberToughness else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isTraitsMode) {
                                "Elegir tabla de referencia"
                            } else {
                                activeTable?.name ?: "Seleccionar tabla"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!isTraitsMode && activeTable != null) {
                            val pagePart = if (activeTable.pageRef.isNotBlank()) " · ${activeTable.pageRef}" else ""
                            Text(
                                text = "${activeTable.dieType}$pagePart",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = "Cambiar tabla"
                    )
                }
            }

            FilterChip(
                selected = isTraitsMode,
                onClick = {
                    if (isTraitsMode) {
                        onSelectTableId(activeTable?.id ?: db.tables.firstOrNull()?.id ?: TRAITS_MODE_ID)
                    } else {
                        onSelectTableId(TRAITS_MODE_ID)
                    }
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.MenuBook,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                label = { Text(stringResource(R.string.tables_traits_chip)) }
            )
        }

        if (isTraitsMode) {
            OutlinedTextField(
                value = traitQuery,
                onValueChange = { traitQuery = it },
                placeholder = { Text(stringResource(R.string.traits_search_hint)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (traitQuery.isNotEmpty()) {
                        IconButton(onClick = { traitQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = null)
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            val filteredTraits = remember(db.creatureTraits, traitQuery) {
                val q = traitQuery.trim()
                if (q.isEmpty()) db.creatureTraits
                else db.creatureTraits.filter {
                    it.name.contains(q, ignoreCase = true) || it.description.contains(q, ignoreCase = true)
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(filteredTraits, key = { it.name }) { trait ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = trait.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = AmberToughness
                            )
                            Text(text = trait.description, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        } else if (activeTable != null) {
            val parsedRoll = rollInput.toIntOrNull()
            val matchedEntry: TableEntry? = parsedRoll?.let { r ->
                activeTable.entries.firstOrNull { it.matches(r) }
            }

            // Campo de entrada para el dado físico + botón opcional de dado digital
            Card(colors = CardDefaults.cardColors(containerColor = CryptVariant)) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = activeTable.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        if (activeTable.pageRef.isNotBlank()) {
                            Text(
                                text = activeTable.pageRef,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = rollInput,
                            onValueChange = { raw ->
                                val digits = raw.filter { it.isDigit() }.take(3)
                                rollInput = digits
                            },
                            label = {
                                Text(
                                    stringResource(
                                        R.string.tables_roll_label,
                                        activeTable.dieType,
                                        activeTable.maxRoll
                                    )
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            trailingIcon = {
                                if (rollInput.isNotEmpty()) {
                                    IconButton(onClick = { rollInput = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = null)
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalIconButton(
                            onClick = {
                                val safeMax = activeTable.maxRoll.coerceAtLeast(2)
                                rollInput = Random.nextInt(1, safeMax + 1).toString()
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Casino,
                                contentDescription = "Tirar ${activeTable.dieType} digital"
                            )
                        }
                    }
                }
            }

            // Resultado exacto destacado
            if (matchedEntry != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CrimsonAccent.copy(alpha = 0.18f)),
                    border = BorderStroke(1.5.dp, CrimsonAccent)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(color = CrimsonAccent, shape = MaterialTheme.shapes.small) {
                                Text(
                                    text = matchedEntry.rangeLabel,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            if (matchedEntry.title.isNotBlank()) {
                                Text(
                                    text = matchedEntry.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(text = matchedEntry.effect, style = MaterialTheme.typography.bodyMedium)

                        matchedEntry.quickAction?.let { action ->
                            val wasApplied = appliedActionTag == action
                            val actionLabel = when (action) {
                                "XP_10" -> "+10 XP"
                                "XP_20" -> "+20 XP"
                                "THICK_DARKNESS" -> "Oscuridad Densa (-2 Luz/Sala)"
                                "ADD_POISONED" -> "+ Envenenado (Poisoned)"
                                else -> stringResource(R.string.tables_apply_effect)
                            }
                            Spacer(Modifier.height(2.dp))
                            Button(
                                onClick = {
                                    vm.applyQuickAction(action)
                                    appliedActionTag = action
                                },
                                enabled = !wasApplied
                            ) {
                                Icon(
                                    imageVector = if (wasApplied) Icons.Default.Check else Icons.Default.Bolt,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (wasApplied) stringResource(R.string.tables_applied)
                                    else "${stringResource(R.string.tables_apply_effect)}: $actionLabel"
                                )
                            }
                        }
                    }
                }
            }

            // Lista completa de referencia de la tabla activa
            Text(
                text = stringResource(R.string.tables_all_entries),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(activeTable.entries) { entry ->
                    val isMatched = matchedEntry == entry
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isMatched) CryptVariant else CryptSurface
                        ),
                        border = if (isMatched) BorderStroke(1.dp, AmberToughness) else null
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = entry.rangeLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = AmberToughness,
                                modifier = Modifier.width(52.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                if (entry.title.isNotBlank()) {
                                    Text(
                                        text = entry.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(text = entry.effect, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTablePicker) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showTablePicker = false },
            sheetState = sheetState
        ) {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item {
                    Text(
                        text = "Tablas de Referencia",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }

                groupedTables.forEach { (groupTitle, tablesInGroup) ->
                    item(key = "header_$groupTitle") {
                        Text(
                            text = groupTitle,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = AmberToughness,
                            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
                        )
                    }
                    items(tablesInGroup, key = { it.id }) { table ->
                        val isSelected = !isTraitsMode && activeTable?.id == table.id
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                CryptSurface
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectTableId(table.id)
                                    showTablePicker = false
                                }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = table.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                    val sub = buildString {
                                        append(table.dieType)
                                        if (table.pageRef.isNotBlank()) {
                                            append(" · ")
                                            append(table.pageRef)
                                        }
                                    }
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Seleccionada",
                                        tint = MaterialTheme.colorScheme.primary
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