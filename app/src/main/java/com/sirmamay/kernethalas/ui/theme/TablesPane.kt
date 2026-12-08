package com.sirmamay.kernethalas.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.unit.dp
import com.sirmamay.kernethalas.R
import com.sirmamay.kernethalas.model.LookupTable
import com.sirmamay.kernethalas.model.ReferenceDatabase
import com.sirmamay.kernethalas.model.TableEntry
import com.sirmamay.kernethalas.ui.theme.*

private const val TRAITS_MODE_ID = "__traits__"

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

    val activeTable: LookupTable? = db.tables.firstOrNull { it.id == selectedTableId }
        ?: db.tables.firstOrNull()
    val isTraitsMode = selectedTableId == TRAITS_MODE_ID

    Column(
        modifier = Modifier.fillMaxSize().padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Selector horizontal de tablas + glosario de Traits
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            db.tables.forEach { table ->
                FilterChip(
                    selected = !isTraitsMode && activeTable?.id == table.id,
                    onClick = { onSelectTableId(table.id) },
                    label = { Text("${table.name} (${table.dieType})") }
                )
            }
            FilterChip(
                selected = isTraitsMode,
                onClick = { onSelectTableId(TRAITS_MODE_ID) },
                leadingIcon = { Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp)) },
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
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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

            // Campo de entrada para el dado físico
            Card(colors = CardDefaults.cardColors(containerColor = CryptVariant)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(activeTable.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (activeTable.pageRef.isNotBlank()) {
                            Text(
                                text = activeTable.pageRef,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }

                    OutlinedTextField(
                        value = rollInput,
                        onValueChange = { raw ->
                            val digits = raw.filter { it.isDigit() }.take(3)
                            rollInput = digits
                        },
                        label = { Text(stringResource(R.string.tables_roll_label, activeTable.dieType, activeTable.maxRoll)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        trailingIcon = {
                            if (rollInput.isNotEmpty()) {
                                IconButton(onClick = { rollInput = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = null)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Resultado exacto destacado
            if (matchedEntry != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = CrimsonAccent.copy(alpha = 0.18f)),
                    border = BorderStroke(1.5.dp, CrimsonAccent)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                "THICK_DARKNESS" -> "Thick Darkness (-2 Light/Room)"
                                "ADD_POISONED" -> "+ Poisoned"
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
                                Text(if (wasApplied) stringResource(R.string.tables_applied) else "${stringResource(R.string.tables_apply_effect)}: $actionLabel")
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
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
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
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                if (entry.title.isNotBlank()) {
                                    Text(entry.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                }
                                Text(entry.effect, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}