package com.sirmamay.kernethalas.ui.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sirmamay.kernethalas.model.CharacterState
import com.sirmamay.kernethalas.ui.KerNethalasViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MasteriesPane(
    state: CharacterState,
    vm: KerNethalasViewModel
) {
    var showCatalogSheet by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Aether: ${state.aether} / ${state.effectiveMaxAether}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = VioletAether
                        )
                        Text(
                            text = "Sostenido: ${state.sustainedAether}  ·  Catálogo: ${vm.masteriesCatalog.size} Maestrías",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(onClick = { showCatalogSheet = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Mastery")
                    }
                }
            }
        }

        if (state.masteries.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No tienes Maestrías asignadas todavía. Toca '+ Mastería' para elegir una de las 20.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        } else {
            items(state.masteries, key = { it.masteryId }) { mState ->
                val catalogEntry = vm.masteriesCatalog.firstOrNull { it.id == mState.masteryId }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mState.masteryName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                catalogEntry?.pageRef?.let { ref ->
                                    Text(
                                        text = ref,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(onClick = { vm.removeMastery(mState.masteryId) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Quitar Mastería")
                            }
                        }

                        catalogEntry?.summary?.takeIf { it.isNotBlank() }?.let { summary ->
                            Text(
                                text = summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        val abilities = catalogEntry?.abilities.orEmpty()
                        abilities.forEach { ability ->
                            val unlocked = ability.rank in mState.unlockedRanks
                            val sustainedActive = ability.sustained && (ability.rank in mState.activeSustainedRanks)
                            HorizontalDivider()
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = unlocked,
                                            onCheckedChange = { vm.toggleAbilityUnlocked(mState.masteryId, ability.rank) }
                                        )
                                        Column {
                                            Text(
                                                text = "Rango ${ability.rank} - ${ability.name}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            val costLabel = when {
                                                ability.sustained -> "Costo: ${ability.aetherCost} Aether (sostenido)"
                                                ability.aetherCost > 0 -> "Costo: ${ability.aetherCost} Aether"
                                                else -> "Pasiva / Acción"
                                            }
                                            Text(
                                                text = costLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = VioletAether
                                            )
                                        }
                                    }

                                    if (unlocked && ability.aetherCost > 0) {
                                        if (ability.sustained) {
                                            FilterChip(
                                                selected = sustainedActive,
                                                onClick = { vm.useOrToggleAbility(mState.masteryId, ability) },
                                                label = { Text(if (sustainedActive) "Activa" else "Sostener") }
                                            )
                                        } else {
                                            OutlinedButton(
                                                onClick = { vm.useOrToggleAbility(mState.masteryId, ability) },
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                                            ) {
                                                Text("Usar (-${ability.aetherCost})")
                                            }
                                        }
                                    }
                                }

                                if (ability.description.isNotBlank()) {
                                    Text(
                                        text = ability.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(start = 12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCatalogSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(onDismissRequest = { showCatalogSheet = false }, sheetState = sheetState) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Catálogo de Maestrías (${vm.masteriesCatalog.size})",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                LazyColumn(
                    modifier = Modifier.height(440.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(vm.masteriesCatalog, key = { it.id }) { entry ->
                        val alreadyAdded = state.masteries.any { it.masteryId == entry.id }
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.name, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = "${entry.abilities.size} habilidades · ${entry.pageRef}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Button(
                                    enabled = !alreadyAdded,
                                    onClick = {
                                        vm.assignMastery(entry)
                                        showCatalogSheet = false
                                    }
                                ) {
                                    Text(if (alreadyAdded) "Asignada" else "Añadir")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}