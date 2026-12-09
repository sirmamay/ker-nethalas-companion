package com.sirmamay.kernethalas.ui.theme

import androidx.compose.foundation.clickable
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
import com.sirmamay.kernethalas.model.CharacterState
import kotlin.random.Random

private data class GuideStep(
    val title: String,
    val summary: String,
    val appActionHint: String,
    val actionLabel: String,
    val targetKey: String
)

private val weaponSkillIds = setOf("bladed", "bludgeoning", "shafted", "unarmed")

private val skillDescriptionsEs = mapOf(
    "acrobatics" to "Equilibrio, saltos, esquivar trampas y moverse en terreno difícil.",
    "athletics" to "Fuerza física, trepar, forzar puertas y esfuerzos corporales.",
    "bladed" to "Atacar y parar con espadas, dagas, hachas y armas cortantes.",
    "bludgeoning" to "Atacar y parar con mazas, martillos, bastones y armas contundentes.",
    "dodge" to "Esquivar ataques enemigos usando tu reacción defensiva.",
    "endurance" to "Resistir venenos, enfermedades, fatiga y desgaste físico.",
    "medicine" to "Curar heridas, tratar condiciones negativas y usar vendas.",
    "perception" to "Detectar trampas, puertas secretas y peligros ocultos.",
    "reason" to "Descifrar runas, enigmas, mecanismos y conocimiento arcano.",
    "resolve" to "Fuerza mental para resistir miedo, horror y pérdida de Sanity.",
    "scavenging" to "Buscar suministros, materiales de crafteo y botín en salas.",
    "shafted" to "Atacar y parar con lanzas, alabardas y armas de asta.",
    "stealth" to "Moverte en silencio y evitar alertar a las criaturas.",
    "thievery" to "Forzar cerraduras, desactivar trampas y abrir cofres.",
    "unarmed" to "Combate cuerpo a cuerpo sin armas o con armas de puño."
)

private val bonusCaps = linkedMapOf(
    60 to 1,
    40 to 1,
    30 to 3,
    20 to 3,
    10 to 4
)

private val suggestedBonuses = mapOf(
    "bladed" to 60,
    "bludgeoning" to 40,
    "dodge" to 30,
    "perception" to 30,
    "endurance" to 30,
    "athletics" to 20,
    "resolve" to 20,
    "medicine" to 20,
    "scavenging" to 10,
    "stealth" to 10,
    "thievery" to 10,
    "reason" to 10
)

private val turnSteps = listOf(
    GuideStep(
        title = "Paso 1: Entrar a una nueva sala",
        summary = "Cada vez que cruzas una puerta hacia una zona nueva, consumes 1 punto de luz (2 en Oscuridad Densa) y recuperas tu Aether disponible.",
        appActionHint = "En Estado, presiona 'Nueva Sala' (marca Oscuridad Densa si aplica).",
        actionLabel = "Ir a Estado",
        targetKey = "STATUS"
    ),
    GuideStep(
        title = "Paso 2: Generar la sala y mapearla",
        summary = "Determina la forma de la sala, salidas y eventos usando las tablas de referencia del dominio.",
        appActionHint = "Consulta las tablas y luego dibuja la sala y mueve tu posición en el Mapa.",
        actionLabel = "Ir a Mapa",
        targetKey = "MAP"
    ),
    GuideStep(
        title = "Paso 3: Resolver encuentros y combate",
        summary = "Si hay enemigos en la sala, añade la criatura desde el bestiario y lleva su vida y rasgos turno por turno.",
        appActionHint = "Si recibes daño en armadura o escudo, usa los botones - y + en la tarjeta superior de Combate.",
        actionLabel = "Ir a Combate",
        targetKey = "COMBAT"
    ),
    GuideStep(
        title = "Paso 4: Fin de combate, botín y XP",
        summary = "Al derrotar enemigos, recuperas 1D4 de Toughness, tiras en la tabla de botín (Spoils) y sumas experiencia.",
        appActionHint = "Usa 'Fin de combate' en Estado/Combate y anota tu equipo nuevo en la pestaña Equipo.",
        actionLabel = "Abrir Tablas",
        targetKey = "TABLES"
    ),
    GuideStep(
        title = "Paso 5: Tensión y Dominio",
        summary = "Cuando el juego lo indique, degrada el Dado de Tensión (al agotarse activa Growing Darkness) o el Dado de Dominio para acercarte al Overseer.",
        appActionHint = "Usa 'Degradar dado' en las tarjetas inferiores de Estado.",
        actionLabel = "Ir a Estado",
        targetKey = "STATUS"
    ),
    GuideStep(
        title = "Paso 6: Tomar un respiro o acampar",
        summary = "Si estás herido o con mucho agotamiento, usa Take a Breather (gasta luz y tensión) o monta un Campamento completo.",
        appActionHint = "En Camp puedes planear raciones, curación y crafteo antes de resolver el descanso.",
        actionLabel = "Ir a Camp",
        targetKey = "CAMP"
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GuidedPlayDialog(
    state: CharacterState,
    mode: Int,
    onModeChange: (Int) -> Unit,
    wizardStep: Int,
    onWizardStepChange: (Int) -> Unit,
    currentTurnStep: Int,
    onTurnStepChange: (Int) -> Unit,
    creationSaved: Boolean,
    onCreationSavedChange: (Boolean) -> Unit,
    onApplyCreation: (
        name: String,
        health: Int,
        toughness: Int,
        aether: Int,
        sanity: Int,
        skillBonuses: Map<String, Int>,
        resetGearForIntro: Boolean,
        createNewSlot: Boolean
    ) -> Unit,
    onNavigate: (String) -> Unit,
    onOpenManualAi: () -> Unit,
    onDismiss: () -> Unit
) {
    var charName by remember { mutableStateOf(state.name) }
    var createNewSlot by remember { mutableStateOf(false) }
    var resetGearForIntro by remember { mutableStateOf(false) }

    var hpRoll by remember { mutableIntStateOf(state.maxHealth.coerceIn(9, 20)) }
    var toughRoll by remember { mutableIntStateOf(state.maxToughness.coerceIn(12, 24)) }
    var aetherRoll by remember { mutableIntStateOf(state.maxAether.coerceIn(9, 16)) }
    var sanityRoll by remember { mutableIntStateOf(state.maxSanity.coerceIn(9, 16)) }

    val initialBonuses: Map<String, Int> = emptyMap()
    var skillBonuses by remember { mutableStateOf(initialBonuses) }
    var selectedBonus by remember { mutableIntStateOf(60) }

    val baseSkills = remember { CharacterState.defaultSkills() }

    fun remainingFor(bonus: Int): Int {
        val cap = bonusCaps[bonus] ?: 0
        val used = skillBonuses.values.count { it == bonus }
        return (cap - used).coerceAtLeast(0)
    }

    fun nextAvailableBonus(currentMap: Map<String, Int>): Int {
        for ((bonus, cap) in bonusCaps) {
            if (currentMap.values.count { it == bonus } < cap) return bonus
        }
        return 10
    }

    val orderedSkills = remember(baseSkills, selectedBonus) {
        if (selectedBonus >= 40) {
            baseSkills.sortedByDescending { it.id in weaponSkillIds }
        } else {
            baseSkills
        }
    }

    val activeSkillInstruction = remember(skillBonuses, selectedBonus) {
        val remCurrent = remainingFor(selectedBonus)
        when {
            skillBonuses.size >= 12 -> "¡Listo! Ya repartiste las 12 mejoras. Toca 'Guardar atributos y skills' abajo."
            selectedBonus == 60 && remCurrent > 0 ->
                "Ahora toca 1 habilidad de [Arma] (las primeras 4 de la lista) para darle +60."
            selectedBonus == 40 && remCurrent > 0 ->
                "Ahora toca otra habilidad de [Arma] para darle +40 (será tu arma secundaria)."
            remCurrent > 0 ->
                "Ahora toca $remCurrent habilidad(es) libre(s) para darle(s) +$selectedBonus."
            else -> {
                val next = nextAvailableBonus(skillBonuses)
                "Ya completaste los bonos de +$selectedBonus. Selecciona +$next arriba para seguir."
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Juego Guiado", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = mode == 0,
                        onClick = { onModeChange(0) },
                        label = { Text("1. Crear PJ") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = mode == 1,
                        onClick = { onModeChange(1) },
                        label = { Text("2. Turno a turno") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (mode == 0) {
                    LinearProgressIndicator(
                        progress = { (wizardStep + 1) / 4f },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = when (wizardStep) {
                            0 -> "Paso 1 de 4: Nombre y Atributos iniciales"
                            1 -> "Paso 2 de 4: Repartir 12 mejoras en Skills (${skillBonuses.size}/12)"
                            2 -> "Paso 3 de 4: Elegir 2 Maestrías iniciales"
                            else -> "Paso 4 de 4: Equipo inicial y arranque"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    when (wizardStep) {
                        0 -> {
                            OutlinedTextField(
                                value = charName,
                                onValueChange = { charName = it },
                                label = { Text("Nombre del sobreviviente") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = createNewSlot,
                                    onCheckedChange = { createNewSlot = it }
                                )
                                Text(
                                    text = "Crear en un nuevo slot (conservar personaje actual)",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }

                            Button(
                                onClick = {
                                    hpRoll = Random.nextInt(1, 7) + 8
                                    toughRoll = Random.nextInt(1, 7) + Random.nextInt(1, 7) + 10
                                    aetherRoll = Random.nextInt(1, 7) + 8
                                    sanityRoll = Random.nextInt(1, 7) + 8
                                    onCreationSavedChange(false)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Tirar todos los atributos")
                            }

                            Text(
                                text = "Toca el dado para tirar digital, o usa - / + para anotar tus dados físicos:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )

                            AttributeRollRow(
                                label = "Health (Vida)",
                                formula = "1D6 + 8 · Si llega a 0 mueres",
                                value = hpRoll,
                                onRoll = { hpRoll = Random.nextInt(1, 7) + 8; onCreationSavedChange(false) },
                                onMinus = { hpRoll = (hpRoll - 1).coerceAtLeast(1); onCreationSavedChange(false) },
                                onPlus = { hpRoll = (hpRoll + 1).coerceAtMost(30); onCreationSavedChange(false) }
                            )
                            AttributeRollRow(
                                label = "Toughness (Aguante)",
                                formula = "2D6 + 10 · Recibe daño antes que Health",
                                value = toughRoll,
                                onRoll = { toughRoll = Random.nextInt(1, 7) + Random.nextInt(1, 7) + 10; onCreationSavedChange(false) },
                                onMinus = { toughRoll = (toughRoll - 1).coerceAtLeast(1); onCreationSavedChange(false) },
                                onPlus = { toughRoll = (toughRoll + 1).coerceAtMost(40); onCreationSavedChange(false) }
                            )
                            AttributeRollRow(
                                label = "Aether (Magia)",
                                formula = "1D6 + 8 · Se gasta en habilidades de Maestrías",
                                value = aetherRoll,
                                onRoll = { aetherRoll = Random.nextInt(1, 7) + 8; onCreationSavedChange(false) },
                                onMinus = { aetherRoll = (aetherRoll - 1).coerceAtLeast(0); onCreationSavedChange(false) },
                                onPlus = { aetherRoll = (aetherRoll + 1).coerceAtMost(30); onCreationSavedChange(false) }
                            )
                            AttributeRollRow(
                                label = "Sanity (Cordura)",
                                formula = "1D6 + 8 · Estabilidad mental ante el horror",
                                value = sanityRoll,
                                onRoll = { sanityRoll = Random.nextInt(1, 7) + 8; onCreationSavedChange(false) },
                                onMinus = { sanityRoll = (sanityRoll - 1).coerceAtLeast(1); onCreationSavedChange(false) },
                                onPlus = { sanityRoll = (sanityRoll + 1).coerceAtMost(30); onCreationSavedChange(false) }
                            )

                            Text(
                                text = "Valores fijos a Nivel 1: Magic Resistance = 20 · Exhaustion Resistance = 0",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        1 -> {
                            Text(
                                text = "Regla de Skills: el manual te da exactamente 12 bonos para repartir en 12 habilidades distintas (no se pueden acumular en la misma): 1 de +60 (Arma), 1 de +40 (Arma), 3 de +30, 3 de +20 y 4 de +10.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )

                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = activeSkillInstruction,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = {
                                        skillBonuses = suggestedBonuses
                                        onCreationSavedChange(false)
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Usar reparto sugerido", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        skillBonuses = emptyMap()
                                        selectedBonus = 60
                                        onCreationSavedChange(false)
                                    }
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Reiniciar", modifier = Modifier.size(16.dp))
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                bonusCaps.keys.forEach { bonus ->
                                    val rem = remainingFor(bonus)
                                    val statusText = if (rem == 0) "✓" else "faltan $rem"
                                    val label = if (bonus >= 40) "+$bonus Arma ($statusText)" else "+$bonus ($statusText)"
                                    FilterChip(
                                        selected = selectedBonus == bonus,
                                        onClick = { selectedBonus = bonus },
                                        label = { Text(label, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }

                            Text(
                                text = "Toca una habilidad para asignar el bono elegido (o tócala de nuevo para quitarlo):",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                orderedSkills.forEach { skill ->
                                    val isWeapon = skill.id in weaponSkillIds
                                    val assigned = skillBonuses[skill.id]
                                    val needsWeapon = selectedBonus >= 40 && !isWeapon
                                    val canAssign = assigned == null &&
                                            remainingFor(selectedBonus) > 0 &&
                                            !needsWeapon

                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = when {
                                            assigned != null -> MaterialTheme.colorScheme.primaryContainer
                                            canAssign -> MaterialTheme.colorScheme.surfaceVariant
                                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                if (assigned != null) {
                                                    val next = skillBonuses - skill.id
                                                    skillBonuses = next
                                                    selectedBonus = assigned
                                                    onCreationSavedChange(false)
                                                } else if (canAssign) {
                                                    val next = skillBonuses + (skill.id to selectedBonus)
                                                    skillBonuses = next
                                                    if (next.values.count { it == selectedBonus } >= (bonusCaps[selectedBonus] ?: 0)) {
                                                        selectedBonus = nextAvailableBonus(next)
                                                    }
                                                    onCreationSavedChange(false)
                                                }
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = if (isWeapon) "${skill.name} [Arma]" else skill.name,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = if (assigned != null || (selectedBonus >= 40 && isWeapon)) FontWeight.Bold else FontWeight.Medium
                                                )
                                                skillDescriptionsEs[skill.id]?.let { desc ->
                                                    Text(
                                                        text = desc,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Text(
                                                    text = when {
                                                        assigned != null -> "Base ${skill.value} + $assigned = ${(skill.value + assigned).coerceAtMost(80)}%"
                                                        needsWeapon -> "Base ${skill.value}% · Disponible cuando elijas +30, +20 o +10"
                                                        else -> "Base ${skill.value}%"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.secondary
                                                )
                                            }
                                            if (assigned != null) {
                                                Text(
                                                    text = "+$assigned",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(start = 8.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    onApplyCreation(
                                        charName,
                                        hpRoll,
                                        toughRoll,
                                        aetherRoll,
                                        sanityRoll,
                                        skillBonuses,
                                        resetGearForIntro,
                                        createNewSlot
                                    )
                                    onCreationSavedChange(true)
                                    onWizardStepChange(2)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (skillBonuses.size == 12) "Guardar atributos y skills"
                                    else "Guardar ahora (${skillBonuses.size}/12 bonos)"
                                )
                            }
                        }

                        2 -> {
                            val masteryCount = state.masteries.size
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Maestrías elegidas: $masteryCount / 2",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Al empezar a Nivel 1 recibes 2 puntos que debes gastar en 2 Maestrías distintas (desbloqueando su habilidad de Rango 1).",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    if (creationSaved) {
                                        Text(
                                            text = "✓ Atributos y skills ya guardados en tu hoja.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Button(
                                        onClick = { onNavigate("MASTERIES") },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Ir a Masteries para elegirlas")
                                    }
                                }
                            }
                        }

                        else -> {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "¿Cómo quieres iniciar tu partida?",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "• Opción A (Recomendada si es tu primera vez): Juega el dominio introductorio (Stepping Into Darkness). Empiezas sin equipo y vas recogiendo arma, luz y armadura en las primeras salas.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = "• Opción B (Dominio estándar): Equipa tu arma, armadura, mochila y suministros iniciales en Equipo y Camp.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilledTonalButton(
                                            onClick = { onNavigate("GEAR") },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Ir a Equipo")
                                        }
                                        FilledTonalButton(
                                            onClick = { onNavigate("CAMP") },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Ir a Camp")
                                        }
                                    }
                                    Button(
                                        onClick = { onModeChange(1) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Listo: pasar a Turno a turno")
                                        Spacer(Modifier.width(4.dp))
                                        Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        OutlinedButton(
                            enabled = wizardStep > 0,
                            onClick = { onWizardStepChange(wizardStep - 1) }
                        ) {
                            Icon(Icons.Default.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Anterior")
                        }
                        if (wizardStep < 3) {
                            Button(onClick = { onWizardStepChange(wizardStep + 1) }) {
                                Text("Siguiente")
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                } else {
                    val step = turnSteps[currentTurnStep]
                    LinearProgressIndicator(
                        progress = { (currentTurnStep + 1).toFloat() / turnSteps.size.toFloat() },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Paso ${currentTurnStep + 1} de ${turnSteps.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = step.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(step.summary, style = MaterialTheme.typography.bodySmall)
                            HorizontalDivider()
                            Text(
                                text = "En la app: ${step.appActionHint}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Button(
                                onClick = { onNavigate(step.targetKey) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(step.actionLabel)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        OutlinedButton(
                            enabled = currentTurnStep > 0,
                            onClick = { onTurnStepChange(currentTurnStep - 1) }
                        ) {
                            Icon(Icons.Default.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Anterior")
                        }
                        Button(
                            onClick = {
                                val nextStep = if (currentTurnStep < turnSteps.lastIndex) currentTurnStep + 1 else 0
                                onTurnStepChange(nextStep)
                            }
                        ) {
                            Text(if (currentTurnStep < turnSteps.lastIndex) "Siguiente" else "Reiniciar bucle")
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                OutlinedButton(
                    onClick = onOpenManualAi,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Tengo una duda de reglas (Preguntar a la IA)")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    )
}

@Composable
private fun AttributeRollRow(
    label: String,
    formula: String,
    value: Int,
    onRoll: () -> Unit,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(formula, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
            }
            IconButton(onClick = onRoll, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Default.Casino, contentDescription = "Tirar $label", modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = onMinus, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
            }
            Text(
                text = "$value",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            IconButton(onClick = onPlus, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }
    }
}