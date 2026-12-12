package com.sirmamay.kernethalas.ui.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sirmamay.kernethalas.R
import com.sirmamay.kernethalas.model.CampPlan
import com.sirmamay.kernethalas.model.CharacterState
import com.sirmamay.kernethalas.ui.KerNethalasViewModel

@Composable
fun CampPane(
    state: CharacterState,
    plan: CampPlan,
    vm: KerNethalasViewModel
) {
    var sanityRoll by remember { mutableIntStateOf(2) }
    val modText = if (plan.checkModifier >= 0) "+${plan.checkModifier}" else "${plan.checkModifier}"
    val exhText = if (plan.exhaustionDelta >= 0) "+${plan.exhaustionDelta}" else "${plan.exhaustionDelta}"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 8.dp, horizontal = 4.dp)
    ) {
        if (state.rotStage in 1..7) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CrimsonAccent.copy(alpha = 0.2f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "⚠ La Podredumbre activa (Etapa ${state.rotStage}/8)",
                            fontWeight = FontWeight.Bold,
                            color = AmberToughness
                        )
                        Text(
                            text = "Al descansar en Campamento debes superar una prueba de Endurance o La Podredumbre avanza +1 etapa.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { vm.setRotStage(state.rotStage + 1) },
                                modifier = Modifier.weight(1f)
                            ) { Text("Fallé Endurance (+1 Etapa)") }
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.camp_supplies_title), fontWeight = FontWeight.Bold)
                    CampSupplyStepper("Raciones", state.supplies.rations,
                        { vm.adjustSupplies(rations = -1) },
                        { vm.adjustSupplies(rations = 1) })
                    CampSupplyStepper("Suministros de Crafteo", state.supplies.craftingSupplies,
                        { vm.adjustSupplies(crafting = -1) },
                        { vm.adjustSupplies(crafting = 1) })
                    CampSupplyStepper("Ingredientes de Cocina", state.supplies.cookingIngredients,
                        { vm.adjustSupplies(cooking = -1) },
                        { vm.adjustSupplies(cooking = 1) })
                    CampSupplyStepper("Vendas", state.supplies.bandages,
                        { vm.adjustSupplies(bandages = -1) },
                        { vm.adjustSupplies(bandages = 1) })
                    CampSupplyStepper("Antorchas", state.supplies.torches,
                        { vm.adjustSupplies(torches = -1) },
                        { vm.adjustSupplies(torches = 1) })
                    CampSupplyStepper("Aceite de Lámpara", state.supplies.lampOil,
                        { vm.adjustSupplies(lampOil = -1) },
                        { vm.adjustSupplies(lampOil = 1) })
                    CampSupplyStepper("Ingredientes de Ritual", state.supplies.ritualIngredients,
                        { vm.adjustSupplies(ritual = -1) },
                        { vm.adjustSupplies(ritual = 1) })
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = plan.spendRation,
                            onCheckedChange = { v -> vm.updateCampPlan { it.copy(spendRation = v) } }
                        )
                        Text(stringResource(R.string.camp_has_ration), style = MaterialTheme.typography.bodySmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = plan.restOnly,
                            onCheckedChange = { v -> vm.updateCampPlan { it.copy(restOnly = v) } }
                        )
                        Text(stringResource(R.string.camp_rest_only), style = MaterialTheme.typography.bodySmall)
                    }

                    if (!plan.restOnly) {
                        HorizontalDivider()
                        CampSupplyStepper("Barricada (+5 Tirada, +1 Agot, 1 Sum)", plan.barricadeCount,
                            { vm.updateCampPlan { it.copy(barricadeCount = (it.barricadeCount - 1).coerceAtLeast(0)) } },
                            { vm.updateCampPlan { it.copy(barricadeCount = it.barricadeCount + 1) } })
                        CampSupplyStepper("Cocinar (-1 Tirada, +1 Agot)", plan.cookCount,
                            { vm.updateCampPlan { it.copy(cookCount = (it.cookCount - 1).coerceAtLeast(0)) } },
                            { vm.updateCampPlan { it.copy(cookCount = it.cookCount + 1) } })
                        CampSupplyStepper("Crear Vendas (-1 Tirada, +1 Agot)", plan.craftBandagesCount,
                            { vm.updateCampPlan { it.copy(craftBandagesCount = (it.craftBandagesCount - 1).coerceAtLeast(0)) } },
                            { vm.updateCampPlan { it.copy(craftBandagesCount = it.craftBandagesCount + 1) } })
                        CampSupplyStepper("Crear Aceite (-2 Tirada, +1 Agot, 2 Sum)", plan.craftLampOilCount,
                            { vm.updateCampPlan { it.copy(craftLampOilCount = (it.craftLampOilCount - 1).coerceAtLeast(0)) } },
                            { vm.updateCampPlan { it.copy(craftLampOilCount = it.craftLampOilCount + 1) } })
                        CampSupplyStepper("Crear Antorchas (-2 Tirada, +1 Agot)", plan.craftTorchesCount,
                            { vm.updateCampPlan { it.copy(craftTorchesCount = (it.craftTorchesCount - 1).coerceAtLeast(0)) } },
                            { vm.updateCampPlan { it.copy(craftTorchesCount = it.craftTorchesCount + 1) } })
                        CampSupplyStepper("Crear Ritual (-2 Tirada, +1 Agot, 5 Sum)", plan.craftRitualCount,
                            { vm.updateCampPlan { it.copy(craftRitualCount = (it.craftRitualCount - 1).coerceAtLeast(0)) } },
                            { vm.updateCampPlan { it.copy(craftRitualCount = it.craftRitualCount + 1) } })
                        CampSupplyStepper("Reparar Equipo (-2 Tirada, +2 Agot, 2 Sum)", plan.repairCount,
                            { vm.updateCampPlan { it.copy(repairCount = (it.repairCount - 1).coerceAtLeast(0)) } },
                            { vm.updateCampPlan { it.copy(repairCount = it.repairCount + 1) } })
                        CampSupplyStepper("Curar Condición (+1 Agot, 1 Venda)", plan.healConditionsCount,
                            { vm.updateCampPlan { it.copy(healConditionsCount = (it.healConditionsCount - 1).coerceAtLeast(0)) } },
                            { vm.updateCampPlan { it.copy(healConditionsCount = it.healConditionsCount + 1) } })
                        CampSupplyStepper("Sintonizar (+1 Agot)", plan.attuneCount,
                            { vm.updateCampPlan { it.copy(attuneCount = (it.attuneCount - 1).coerceAtLeast(0)) } },
                            { vm.updateCampPlan { it.copy(attuneCount = it.attuneCount + 1) } })
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = CryptVariant)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.camp_check_summary, modText), fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.camp_exhaustion_preview, exhText), style = MaterialTheme.typography.bodySmall)
                    CampSupplyStepper(
                        label = stringResource(R.string.camp_sanity_roll),
                        value = sanityRoll,
                        onMinus = { sanityRoll = (sanityRoll - 1).coerceAtLeast(1) },
                        onPlus = { sanityRoll = (sanityRoll + 1).coerceAtMost(4) }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { vm.resolveCamp(checkPassed = true, d4SanityPhysicalRoll = sanityRoll) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.camp_success))
                        }
                        OutlinedButton(
                            onClick = { vm.resolveCamp(checkPassed = false, d4SanityPhysicalRoll = sanityRoll) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.camp_fail))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CampSupplyStepper(
    label: String,
    value: Int,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
        IconButton(onClick = onMinus, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Default.Remove, contentDescription = null)
        }
        Text("$value", fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp))
        IconButton(onClick = onPlus, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Default.Add, contentDescription = null)
        }
    }
}