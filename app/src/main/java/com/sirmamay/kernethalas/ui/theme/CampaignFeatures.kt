package com.sirmamay.kernethalas.ui.theme

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sirmamay.kernethalas.model.ActivePersonalGoal
import com.sirmamay.kernethalas.model.CharacterState
import com.sirmamay.kernethalas.ui.KerNethalasViewModel
import kotlin.random.Random

data class PersonalGoalTemplate(
    val id: String,
    val name: String,
    val objective: String,
    val target: Int,
    val reward: String
)

object KerCampaignTables {
    val overseers: List<Pair<Int, String>> = listOf(
        1 to "Infernal Tormentor",
        2 to "Zephyrous Shadow",
        3 to "Carnage Devourer",
        4 to "Venomcloud Siren",
        5 to "Glacial Burrower",
        6 to "Gorehoof",
        7 to "Veilshifter",
        8 to "Infernal Archon",
        9 to "Pyroclasmic Possessor",
        10 to "Dreadlord"
    )

    val overseerInfluences: List<Pair<Int, String>> = listOf(
        1 to "Tough: Inmune a golpes críticos.",
        2 to "Vital: +1D4 Salud por cada 5 niveles.",
        3 to "Frenzied: +2 de daño.",
        4 to "Skilled: +10 Habilidad de Combate (CS).",
        5 to "Magebane: +10 Resistencia Mágica (MR).",
        6 to "Resistant: Resistente a 1 tipo de daño al azar (p. 206).",
        7 to "Corrupting: Si inflige 3+ daño en un ataque, chequeo de Voluntad o -1 Cordura.",
        8 to "Unstable: Inflige 1D8 de daño Arcano al morir.",
        9 to "Alert: +20 Percepción (Awareness).",
        10 to "Piercing: Gana Penetrating (1) (acumulable)."
    )

    val madnessTable: List<Pair<Int, String>> = listOf(
        1 to "Tu mente se quiebra por completo. Tu personaje muere (perdido en la locura).",
        2 to "Tu mente queda hecha trizas: -1 a todas las futuras tiradas de Locura (acumulable).",
        3 to "Reacción física al trauma: reduce tu Aguante máximo en 1 (acumulable).",
        4 to "La oscuridad te acecha: cada vez que pierdas Cordura, pierdes 1 extra (acumulable).",
        5 to "Prisas por pánico: Rebuscar (Scavenging) es Exigente (-10) (acumulable).",
        6 to "Menor resistencia mental: Voluntad (Resolve) es Exigente (-10) (acumulable).",
        7 to "Bloqueo de recuerdos: ganas 10 XP menos cada vez que obtienes XP (acumulable).",
        8 to "Trauma profundo: reduce una habilidad a tu elección en 10 (acumulable).",
        9 to "Te abofeteas para volver en sí: sufres 2D6 daño Contundente, sin secuela permanente.",
        10 to "El trauma te enseña a sobrevivir: ganas +100 XP."
    )

    val rotStages: List<Pair<Int, String>> = listOf(
        0 to "Sano (no infectado).",
        1 to "Etapa 1: Inmune a daño Necrótico, pero Vulnerable a daño Sagrado (Holy).",
        2 to "Etapa 2: Tu Aguante máximo se reduce a la mitad.",
        3 to "Etapa 3: Tu piel se vuelve negra como carbón y puedes ver en la oscuridad sin luz.",
        4 to "Etapa 4: Siempre hambriento: requieres 2x Raciones para reducir 1 Agotamiento.",
        5 to "Etapa 5: Tu carne se regenera: recuperas 1D4 Salud cada vez que descansas en Campamento.",
        6 to "Etapa 6: Sistema nervioso deteriorado: Desventaja en todas las pruebas físicas.",
        7 to "Etapa 7: Eres Inmune a los efectos del Agotamiento.",
        8 to "Etapa 8: La Podredumbre consume tu mente. Te conviertes en una abominación (muerte)."
    )

    val personalGoals: List<PersonalGoalTemplate> = listOf(
        PersonalGoalTemplate("overseer_overthrown", "Overseer Overthrown (Recomendada)", "Derrota 1 Overseer", 1, "Obtienes un Amuleto (3ª Maestría)"),
        PersonalGoalTemplate("master_thief", "Master Thief", "Abre 100 puertas o contenedores con Latrocinio", 100, "Perk Lucky Find (+D20₵ por contenedor)"),
        PersonalGoalTemplate("trap_buster", "Trap Buster", "Desactiva 50 trampas con éxito", 50, "Perk Trap Buster (Ventaja al desactivar)"),
        PersonalGoalTemplate("scavenger", "Scavenger", "Rebusca con éxito 100 salas", 100, "Perk Scavenger (±1D4 en tabla Rebuscar)"),
        PersonalGoalTemplate("precision_striker", "Precision Striker", "Inflige 50 golpes críticos en combate", 50, "Perk Precision Striker (repetir daño crítico)"),
        PersonalGoalTemplate("living_shadow", "Living Shadow", "Sorprende a 50 enemigos", 50, "Perk Living Shadow (siempre sorprendes)"),
        PersonalGoalTemplate("scholar", "Scholar", "Resuelve 100 Eventos con Razón", 100, "Perk Scholar (Ventaja en Razón)"),
        PersonalGoalTemplate("thrill_seeker", "Thrill Seeker", "Dispara 20 eventos de Oscuridad Creciente", 20, "Tira 2 veces en Oscuridad Creciente y elige"),
        PersonalGoalTemplate("vaelorian_erudite", "Vaelorian Erudite", "Encuentra 10 Libros de Lore", 10, "+1D4 Éter máximo"),
        PersonalGoalTemplate("relic_hunter", "Relic Hunter", "Encuentra 1 Reliquia", 1, "+100 XP"),
        PersonalGoalTemplate("hoarder", "Hoarder", "Acumula 10,000 monedas en total", 10000, "Comerciantes compran hasta 5 ítems a precio completo"),
        PersonalGoalTemplate("decapitate_leadership", "Decapitate the Leadership", "Derrota 20 Overseers", 20, "Los Overseers empiezan Aturdidos en ronda 1"),
        PersonalGoalTemplate("bladed_master", "Bladed Weapon Master", "Derrota 50 enemigos con Armas de Filo", 50, "+1 daño con armas de filo"),
        PersonalGoalTemplate("bludgeoning_master", "Bludgeoning Weapon Master", "Derrota 50 enemigos con Contundentes", 50, "+1 daño con armas contundentes"),
        PersonalGoalTemplate("shafted_master", "Shafted Weapon Master", "Derrota 50 enemigos con Armas de Asta", 50, "+1 daño con armas de asta"),
        PersonalGoalTemplate("brawler_goal", "Brawler", "Derrota 50 enemigos sin armas / puño", 50, "+1 daño sin armas o con puño"),
        PersonalGoalTemplate("wraithstalker", "Wraithstalker", "Derrota 100 No-muertos (Undead)", 100, "Críticos x3 contra Undead"),
        PersonalGoalTemplate("demon_bane", "Demon Bane", "Derrota 100 Demonios", 100, "Críticos x3 contra Demonios")
    )

    fun rollOverseer(): Pair<Int, String> = overseers[Random.nextInt(overseers.size)]
    fun rollInfluence(): Pair<Int, String> = overseerInfluences[Random.nextInt(overseerInfluences.size)]
    fun rollMadness(): Pair<Int, String> = madnessTable[Random.nextInt(madnessTable.size)]
}

@Composable
fun CampaignTrackerDialog(
    state: CharacterState,
    vm: KerNethalasViewModel,
    initialTab: Int = 0,
    onDismiss: () -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var lastMadnessRoll by remember { mutableStateOf<Pair<Int, String>?>(null) }
    var showGoalPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Campaña y Dominio", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = { Text("Dominio", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        label = { Text("Locura/Rot", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        label = { Text("Metas (${state.personalGoals.count { !it.completed }}/2)", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 430.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (selectedTab) {
                    0 -> {
                        Text(
                            text = "Al entrar a un Dominio nuevo (p. 86), determina el Overseer (D10) y su Influencia (D10). Todas las criaturas del Dominio ganan esa influencia hasta que lo derrotes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Button(
                            onClick = {
                                val (oRoll, oName) = KerCampaignTables.rollOverseer()
                                val (iRoll, iDesc) = KerCampaignTables.rollInfluence()
                                vm.setDomainOverseer(
                                    overseerName = "$oName (D10=$oRoll)",
                                    influence = "D10=$iRoll · $iDesc",
                                    defeated = false
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Tirar Overseer e Influencia (2x D10)")
                        }

                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = CryptVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Overseer: ${state.domainOverseerName.ifBlank { "Sin asignar" }}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AmberToughness
                                )
                                Text(
                                    text = if (state.domainInfluence.isBlank()) {
                                        "Sin influencia activa."
                                    } else if (state.overseerDefeated) {
                                        "INACTIVA (Overseer derrotado): ${state.domainInfluence}"
                                    } else {
                                        "Activa en combate: ${state.domainInfluence}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (state.overseerDefeated) CyanSanity else BoneText
                                )
                                if (state.domainOverseerName.isNotBlank()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilledTonalButton(
                                            onClick = { vm.toggleOverseerDefeated() },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                if (state.overseerDefeated) "Reactivar" else "Derrotado ✓",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                vm.addXp(50)
                                                vm.startNewDomain()
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Nuevo Dominio", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        // Sección Locura (p. 79)
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = CryptVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Locura (Madness D10 · p. 79)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = CyanSanity
                                )
                                Text(
                                    text = "Cordura actual: ${state.sanity}/${state.maxSanity}. Cuando llega a 0, tiras 1D10 en la tabla de Locura y recuperas toda tu Cordura perdida (p. 80).",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Button(
                                    onClick = { lastMadnessRoll = KerCampaignTables.rollMadness() },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Tirar Locura (1D10)")
                                }
                                lastMadnessRoll?.let { (roll, effect) ->
                                    Surface(
                                        shape = MaterialTheme.shapes.extraSmall,
                                        color = CrimsonAccent.copy(alpha = 0.22f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "D10 = $roll · $effect",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            FilledTonalButton(
                                                onClick = {
                                                    vm.recordMadness(
                                                        entryText = "D10=$roll: $effect",
                                                        restoreSanity = roll != 1,
                                                        xpDelta = if (roll == 10) 100 else 0,
                                                        maxToughnessDelta = if (roll == 3) -1 else 0
                                                    )
                                                    lastMadnessRoll = null
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text("Registrar y restaurar Cordura")
                                            }
                                        }
                                    }
                                }
                                if (state.madnessHistory.isNotEmpty()) {
                                    HorizontalDivider()
                                    Text(
                                        text = "Secuelas registradas (${state.madnessHistory.size}):",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    state.madnessHistory.forEach { m ->
                                        Text("• $m", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }

                        // Sección La Podredumbre (The Rot, pp. 74-75)
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = CryptVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "La Podredumbre (The Rot)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = CrimsonAccent
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { vm.setRotStage(state.rotStage - 1) },
                                            modifier = Modifier.size(30.dp)
                                        ) { Icon(Icons.Default.Remove, null, modifier = Modifier.size(16.dp)) }
                                        Text(
                                            text = "${state.rotStage}/8",
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        IconButton(
                                            onClick = { vm.setRotStage(state.rotStage + 1) },
                                            modifier = Modifier.size(30.dp)
                                        ) { Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp)) }
                                    }
                                }
                                val currentRotDesc = KerCampaignTables.rotStages
                                    .firstOrNull { it.first == state.rotStage }?.second.orEmpty()
                                Text(
                                    text = currentRotDesc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (state.rotStage > 0) AmberToughness else MaterialTheme.colorScheme.secondary
                                )
                                if (state.rotStage in 1..7) {
                                    Text(
                                        text = "Recordatorio: cada vez que descanses en Campamento debes pasar una prueba de Endurance o La Podredumbre avanza +1 etapa.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        val activeCount = state.personalGoals.count { !it.completed }
                        Text(
                            text = "Puedes perseguir hasta 2 Metas Personales a la vez (pp. 112–115). Al completar una, puedes elegir otra.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )

                        if (activeCount < 2) {
                            FilledTonalButton(
                                onClick = { showGoalPicker = !showGoalPicker },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (showGoalPicker) "Ocultar catálogo" else "Elegir Meta Personal ($activeCount/2)")
                            }
                        }

                        if (showGoalPicker) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                KerCampaignTables.personalGoals
                                    .filter { tpl -> state.personalGoals.none { it.id == tpl.id } }
                                    .forEach { tpl ->
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = CryptSurface,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(tpl.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                                    Text("${tpl.objective} · Recompensa: ${tpl.reward}", style = MaterialTheme.typography.labelSmall)
                                                }
                                                Button(
                                                    onClick = {
                                                        vm.addPersonalGoal(
                                                            ActivePersonalGoal(
                                                                id = tpl.id,
                                                                name = tpl.name,
                                                                target = tpl.target,
                                                                current = 0,
                                                                reward = tpl.reward
                                                            )
                                                        )
                                                        showGoalPicker = false
                                                    },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                                ) { Text("Añadir", style = MaterialTheme.typography.labelSmall) }
                                            }
                                        }
                                    }
                            }
                        }

                        if (state.personalGoals.isEmpty()) {
                            Text(
                                text = "Aún no tienes Metas Personales registradas. Se recomienda empezar con 'Overseer Overthrown'.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        } else {
                            state.personalGoals.forEach { goal ->
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = if (goal.completed) CyanSanity.copy(alpha = 0.16f) else CryptVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (goal.completed) "✓ ${goal.name}" else goal.name,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (goal.completed) CyanSanity else AmberToughness,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = { vm.removePersonalGoal(goal.id) },
                                                modifier = Modifier.size(26.dp)
                                            ) { Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp)) }
                                        }
                                        Text(
                                            text = "Progreso: ${goal.current} / ${goal.target} · ${goal.reward}",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                        if (!goal.completed) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                OutlinedButton(
                                                    onClick = { vm.adjustPersonalGoalProgress(goal.id, -1) },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                                    modifier = Modifier.height(28.dp)
                                                ) { Text("-1", style = MaterialTheme.typography.labelSmall) }
                                                FilledTonalButton(
                                                    onClick = { vm.adjustPersonalGoalProgress(goal.id, 1) },
                                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                                    modifier = Modifier.height(28.dp)
                                                ) { Text("+1", style = MaterialTheme.typography.labelSmall) }
                                                if (goal.target >= 20) {
                                                    FilledTonalButton(
                                                        onClick = { vm.adjustPersonalGoalProgress(goal.id, 10) },
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                                        modifier = Modifier.height(28.dp)
                                                    ) { Text("+10", style = MaterialTheme.typography.labelSmall) }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}