package com.sirmamay.kernethalasv2.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sirmamay.kernethalasv2.engine.RuleSearchResult
import com.sirmamay.kernethalasv2.model.LookupTable

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RuleSearchBottomSheet(
    query: String,
    results: List<RuleSearchResult>,
    selectedDetail: RuleSearchResult?,
    contextualChips: List<RuleSearchResult>,
    onQueryChange: (String) -> Unit,
    onSelectDetail: (RuleSearchResult?) -> Unit,
    findTable: (String) -> LookupTable?,
    getManualPageText: (Int) -> String,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (selectedDetail != null) "Detalle de regla (Offline)" else "Buscador del Manual (Offline)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Cerrar")
                }
            }

            if (selectedDetail != null) {
                RuleDetailPane(
                    item = selectedDetail,
                    table = selectedDetail.tableId?.let(findTable),
                    getManualPageText = getManualPageText,
                    onBack = { onSelectDetail(null) }
                )
            } else {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("Ej: sangrado, unstable, armadura, pifia, botín...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Limpiar")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                val listToShow = if (query.length >= 2) results else contextualChips
                Text(
                    text = if (query.length >= 2) "${results.size} resultados instantáneos" else "Reglas relevantes en este paso",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(listToShow, key = { it.id }) { item ->
                        ElevatedCard(
                            onClick = { onSelectDetail(item) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(item.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Text(item.body, style = MaterialTheme.typography.bodySmall, maxLines = 4)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RuleDetailPane(
    item: RuleSearchResult,
    table: LookupTable?,
    getManualPageText: (Int) -> String,
    onBack: () -> Unit
) {
    var expandedPage by remember(item.id) { mutableStateOf<Int?>(null) }
    var rollFilter by remember(item.id) { mutableStateOf("") }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            TextButton(onClick = onBack, contentPadding = PaddingValues(0.dp)) {
                Text("← Volver a búsqueda")
            }
            Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(item.subtitle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(item.body, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
            }
        }

        if (item.pages.isNotEmpty()) {
            item {
                Text("Texto literal del manual:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item.pages.take(5).forEach { p ->
                        FilterChip(
                            selected = expandedPage == p,
                            onClick = { expandedPage = if (expandedPage == p) null else p },
                            label = { Text("p. $p") }
                        )
                    }
                }
            }
            expandedPage?.let { p ->
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = getManualPageText(p).ifBlank { "Sin texto en p. $p" },
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        if (table != null) {
            item {
                HorizontalDivider()
                Text(
                    "${table.name} (${table.dieType}, ${table.pageRef})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                QuickNumberDieField(
                    label = "Buscar tirada (${table.dieType})",
                    maxVal = table.maxRoll,
                    value = rollFilter,
                    onValueChange = { rollFilter = it }
                )
            }
            val rollInt = rollFilter.toIntOrNull()
            val visibleEntries = if (rollInt != null) table.entries.filter { it.matches(rollInt) } else table.entries
            items(visibleEntries) { entry ->
                Surface(
                    color = if (rollInt != null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${entry.rangeLabel}${if (entry.title.isNotBlank()) " · ${entry.title}" else ""}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(entry.effect, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}