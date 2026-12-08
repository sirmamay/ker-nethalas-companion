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
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.camp_supplies_title), fontWeight = FontWeight.Bold)
                    CampSupplyStepper("Rations", state.supplies.rations,
                        { vm.adjustSupplies(rations = -1) },
                        { vm.adjustSupplies(rations = 1) })
                    CampSupplyStepper("Crafting Supplies", state.supplies.craftingSupplies,
                        { vm.adjustSupplies(crafting = -1) },
                        { vm.adjustSupplies(crafting = 1) })
                    CampSupplyStepper("Cooking Ingredients", state.supplies.cookingIngredients,
                        { vm.adjustSupplies(cooking = -1) },
                        { vm.adjustSupplies(cooking = 1) })
                    CampSupplyStepper("Bandages", state.supplies.bandages,
                        { vm.adjustSupplies(bandages = -1) },
                        { vm.adjustSupplies(bandages = 1) })
                    CampSupplyStepper("Torches", state.supplies.torches,
                        { vm.adjustSupplies(torches = -1) },
                        { vm.adjustSupplies(torches = 1) })
                    CampSupplyStepper("Lamp Oil", state.supplies.lampOil,
                        { vm.adjustSupplies(lampOil = -1) },
                        { vm.adjustSupplies(lampOil = 1) })
                    CampSupplyStepper("Ritual Ingredients", state.supplies.ritualIngredients,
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
                        CampSupplyStepper("Barricade (+5 Check, +1 Exh, 1 Sup)", plan.barricadeCount,
                            { vm.updateCampPlan { it.copy(barricadeCount = (it.barricadeCount - 1).coerceAtLeast(0)) } },
                            { vm.updateCampPlan { it.copy(barricadeCount = it.barricadeCount + 1) } })
                        CampSupplyStepper("Cooking (-1 Check, +1 Exh)", plan.cookCount,
                            { vm.updateCampPlan { it.copy(cookCount = (it.cookCount - 1).coerceAtLeast(0)) } },
                            { vm.updateCampPlan { it.copy(cookCount = it.cookCount + 1) } })
                        CampSupplyStepper("Craft Bandages (-1 Check, +1 Exh)", plan.craftBandagesCount,
                            { vm.updateCampPlan { it.copy(craftBandagesCount = (it.craftBandagesCount - 1).coerceAtLeast(0)) } },
                            { vm.updateCampPlan { it.copy(craftBandagesCount = it.craftBandagesCount + 1) } })
                        CampSupplyStepper("Craft Lamp Oil (-2 Check, +1 Exh, 2 Sup)", plan.craftLampOilCount,
                            { vm.updateCampPlan { it.copy(craftLampOilCount = (it.craftLampOilCount - 1).coerceAtLeast(0)) } },
                            { vm.updateCampPlan { it.copy(craftLampOilCount = it.craftLampOilCount + 1) } })
                        CampSupplyStepper("Craft Torches (-2 Check, +1 Exh)", plan.craftTorchesCount,
                            { vm.updateCampPlan { it.copy(craftTorchesCount = (it.craftTorchesCount - 1).coerceAtLeast(0)) } },
                            { vm.updateCampPlan { it.copy(craftTorchesCount = it.craftTorchesCount + 1) } })
                        CampSupplyStepper("Craft Ritual (-2 Check, +1 Exh, 5 Sup)", plan.craftRitualCount,
                            { vm.updateCampPlan { it.copy(craftRitualCount = (it.craftRitualCount - 1).coerceAtLeast(0)) } },
                            { vm.updateCampPlan { it.copy(craftRitualCount = it.craftRitualCount + 1) } })
                        CampSupplyStepper("Repair Gear (-2 Check, +2 Exh, 2 Sup)", plan.repairCount,
                            { vm.updateCampPlan { it.copy(repairCount = (it.repairCount - 1).coerceAtLeast(0)) } },
                            { vm.updateCampPlan { it.copy(repairCount = it.repairCount + 1) } })
                        CampSupplyStepper("Heal Condition (+1 Exh, 1 Bandage)", plan.healConditionsCount,
                            { vm.updateCampPlan { it.copy(healConditionsCount = (it.healConditionsCount - 1).coerceAtLeast(0)) } },
                            { vm.updateCampPlan { it.copy(healConditionsCount = it.healConditionsCount + 1) } })
                        CampSupplyStepper("Attune (+1 Exh)", plan.attuneCount,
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