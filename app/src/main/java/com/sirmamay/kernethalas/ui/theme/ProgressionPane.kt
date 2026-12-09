package com.sirmamay.kernethalas.ui.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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

private data class LevelBenefitOption(
    val key: String,
    val label: String,
    val needsSkill: Boolean = false
)

private val LEVEL_BENEFITS = listOf(
    LevelBenefitOption("health_d4", "+D4 Salud (Health)"),
    LevelBenefitOption("toughness_d6", "+D6 Aguante (Toughness)"),
    LevelBenefitOption("sanity_d4", "+D4 Cordura (Sanity)"),
    LevelBenefitOption("aether_d6", "+D6 Éter (Aether)"),
    LevelBenefitOption("exhaustion_res", "+1 Res. al Agotamiento"),
    LevelBenefitOption("psychic_d4", "+D4 Daño Psíquico"),
    LevelBenefitOption("skill_plus_5", "+5 a una Habilidad (máx. 80)", needsSkill = true),
    LevelBenefitOption("magic_res_10", "+10 Resistencia Mágica")
)

private val AVAILABLE_PERKS = listOf(
    "Living Shadow",
    "Lucky Find",
    "Precision Striker",
    "Scavenger",
    "Scholar",
    "Trap Buster"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProgressionPane(
    state: CharacterState,
    vm: KerNethalasViewModel
) {
    var selectedBenefitKey by remember { mutableStateOf(LEVEL_BENEFITS.first().key) }
    var selectedSkillName by remember { mutableStateOf(state.skills.firstOrNull()?.name.orEmpty()) }
    var skillMenuExpanded by remember { mutableStateOf(false) }
    var lastImprovementLog by remember { mutableStateOf<String?>(null) }

    val canLevelUp = state.xp >= 1000
    val markedSkills = state.skills.filter { it.markedForImprovement }
    val activeBenefit = LEVEL_BENEFITS.firstOrNull { it.key == selectedBenefitKey } ?: LEVEL_BENEFITS.first()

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
                            text = "XP: ${state.xp} / 1000",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Puntos de Habilidad: ${state.abilityPoints}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = VioletAether
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(onClick = { vm.addXp(10) }) { Text("+10 XP (Puerta/Trampa)") }
                        OutlinedButton(onClick = { vm.addXp(50) }) { Text("+50 XP (Encuentro/Dominio)") }
                        OutlinedButton(onClick = { vm.addXp(200) }) { Text("+200 XP (Jefe / Overseer)") }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Subir de Nivel (1,000 XP → +1 Punto de Habilidad + 1 Beneficio)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LEVEL_BENEFITS.forEach { opt ->
                            FilterChip(
                                selected = selectedBenefitKey == opt.key,
                                onClick = { selectedBenefitKey = opt.key },
                                label = { Text(opt.label) }
                            )
                        }
                    }

                    if (activeBenefit.needsSkill && state.skills.isNotEmpty()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Habilidad (+5):", style = MaterialTheme.typography.bodySmall)
                            OutlinedButton(onClick = { skillMenuExpanded = true }) {
                                Text(selectedSkillName.ifBlank { state.skills.first().name })
                            }
                            DropdownMenu(
                                expanded = skillMenuExpanded,
                                onDismissRequest = { skillMenuExpanded = false }
                            ) {
                                state.skills.forEach { sk ->
                                    DropdownMenuItem(
                                        text = { Text("${sk.name} (${sk.value})") },
                                        onClick = {
                                            selectedSkillName = sk.name
                                            skillMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        enabled = canLevelUp,
                        onClick = {
                            vm.applyLevelUpBenefit(
                                benefitKey = selectedBenefitKey,
                                selectedSkillName = if (activeBenefit.needsSkill) selectedSkillName else null
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (canLevelUp) "Aplicar Subida de Nivel (-1,000 XP)" else "Faltan ${1000 - state.xp} XP")
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Mejora de Habilidad (Dobles Marcadas · Máx. 80)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )

                    if (markedSkills.isEmpty()) {
                        Text(
                            text = "No hay habilidades marcadas para mejora ahora.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        markedSkills.forEach { sk ->
                            HorizontalDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sk.name, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        text = "Actual: ${sk.value} · Tira D100 > ${sk.value} para +D4, si no +1",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                OutlinedButton(
                                    onClick = { lastImprovementLog = vm.rollSkillImprovement(sk.name) }
                                ) {
                                    Text("Tirar D100")
                                }
                            }
                        }
                    }

                    lastImprovementLog?.let { log ->
                        Text(
                            text = log,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = VioletAether
                        )
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Ventajas",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AVAILABLE_PERKS.forEach { perk ->
                            FilterChip(
                                selected = perk in state.perks,
                                onClick = { vm.togglePerk(perk) },
                                label = { Text(perk) }
                            )
                        }
                    }
                }
            }
        }
    }
}