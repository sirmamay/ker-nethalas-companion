package com.sirmamay.kernethalas.ui.theme

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.sirmamay.kernethalas.model.CharacterState
import com.sirmamay.kernethalas.model.ReferenceDatabase
import kotlin.random.Random

private val weaponSkillIds = setOf("bladed", "bludgeoning", "shafted", "unarmed")

private val skillNamesEs = mapOf(
    "acrobatics" to "Acrobacias (Acrobatics)",
    "athletics" to "Atletismo (Athletics)",
    "bladed" to "Armas de Filo (Bladed)",
    "bludgeoning" to "Armas Contundentes",
    "dodge" to "Esquivar (Dodge)",
    "endurance" to "Aguante (Endurance)",
    "medicine" to "Medicina (Medicine)",
    "perception" to "Percepción (Perception)",
    "reason" to "Razón (Reason)",
    "resolve" to "Voluntad (Resolve)",
    "scavenging" to "Rebuscar (Scavenging)",
    "shafted" to "Armas de Asta (Shafted)",
    "stealth" to "Sigilo (Stealth)",
    "thievery" to "Latrocinio (Thievery)",
    "unarmed" to "Sin Armas / Puños"
)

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
    "resolve" to "Fuerza mental para resistir miedo, horror y pérdida de Cordura.",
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

private fun tablePageLabel(db: ReferenceDatabase, tableId: String): String {
    val ref = db.tables.firstOrNull { it.id == tableId }?.pageRef.orEmpty().trim()
    return if (ref.isNotBlank()) "Manual $ref" else ""
}

private fun lookupTableResult(db: ReferenceDatabase, tableId: String, roll: Int?): String? {
    if (roll == null) return null
    val table = db.tables.firstOrNull { it.id == tableId } ?: return null
    val entry = table.entries.firstOrNull { roll in it.min..it.max } ?: return null
    return if (entry.title.isNotBlank()) "${entry.title}: ${entry.effect}" else entry.effect
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GuidedPlayDialog(
    state: CharacterState,
    referenceDb: ReferenceDatabase,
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
    onEnterNewRoom: () -> Unit,
    onStepDownTension: () -> Unit,
    onStepDownDomain: () -> Unit,
    onOpenEndFight: () -> Unit,
    onOpenBreather: () -> Unit,
    onNavigate: (String) -> Unit,
    onOpenManualAi: () -> Unit,
    onDismiss: () -> Unit
) {
    // --- Estado del creador de PJ ---
    var charName by remember { mutableStateOf(state.name) }
    var createNewSlot by remember { mutableStateOf(false) }
    var resetGearForIntro by remember { mutableStateOf(false) }

    var hpRoll by remember { mutableIntStateOf(state.maxHealth.coerceIn(9, 20)) }
    var toughRoll by remember { mutableIntStateOf(state.maxToughness.coerceIn(12, 24)) }
    var aetherRoll by remember { mutableIntStateOf(state.maxAether.coerceIn(9, 16)) }
    var sanityRoll by remember { mutableIntStateOf(state.maxSanity.coerceIn(9, 16)) }

    val emptySkillBonuses: Map<String, Int> = emptyMap()
    var skillBonuses by remember { mutableStateOf(emptySkillBonuses) }
    var selectedBonus by remember { mutableIntStateOf(60) }
    val baseSkills = remember { CharacterState.defaultSkills() }

    // --- Estado interactivo del Asistente de Nueva Sala ---
    var roomEnteredApplied by remember { mutableStateOf(false) }
    var shapeRollText by remember { mutableStateOf("") }
    var descRollText by remember { mutableStateOf("") }
    var contentRollText by remember { mutableStateOf("") }
    var contentType by remember { mutableStateOf("") } // "EMPTY", "EVENT", "TRAP", "COMBAT"
    var detailRollText by remember { mutableStateOf("") }
    var combatTableId by remember { mutableStateOf("combat_encounters_a") }
    var combatTablePickNote by remember { mutableStateOf("") }
    var showCombatHowTo by remember { mutableStateOf(true) }

    val safeTurnStep = currentTurnStep.coerceIn(0, 3)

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
            skillBonuses.size >= 12 -> "¡Listo! Ya repartiste las 12 mejoras. Toca 'Guardar atributos y habilidades' abajo."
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
                    .heightIn(max = 460.dp)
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
                            1 -> "Paso 2 de 4: Repartir 12 mejoras en Habilidades (${skillBonuses.size}/12)"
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
                                    text = "Crear en un nuevo espacio (conservar personaje actual)",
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
                                text = "Usa - / + para anotar tus dados físicos, o toca el dado para tirar digital:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )

                            AttributeRollRow(
                                label = "Salud (Health)",
                                formula = "1D6 + 8 · Si llega a 0 mueres",
                                value = hpRoll,
                                onRoll = { hpRoll = Random.nextInt(1, 7) + 8; onCreationSavedChange(false) },
                                onMinus = { hpRoll = (hpRoll - 1).coerceAtLeast(1); onCreationSavedChange(false) },
                                onPlus = { hpRoll = (hpRoll + 1).coerceAtMost(30); onCreationSavedChange(false) }
                            )
                            AttributeRollRow(
                                label = "Aguante (Toughness)",
                                formula = "2D6 + 10 · Recibe daño antes que Salud",
                                value = toughRoll,
                                onRoll = { toughRoll = Random.nextInt(1, 7) + Random.nextInt(1, 7) + 10; onCreationSavedChange(false) },
                                onMinus = { toughRoll = (toughRoll - 1).coerceAtLeast(1); onCreationSavedChange(false) },
                                onPlus = { toughRoll = (toughRoll + 1).coerceAtMost(40); onCreationSavedChange(false) }
                            )
                            AttributeRollRow(
                                label = "Éter (Aether)",
                                formula = "1D6 + 8 · Se gasta en habilidades de Maestrías",
                                value = aetherRoll,
                                onRoll = { aetherRoll = Random.nextInt(1, 7) + 8; onCreationSavedChange(false) },
                                onMinus = { aetherRoll = (aetherRoll - 1).coerceAtLeast(0); onCreationSavedChange(false) },
                                onPlus = { aetherRoll = (aetherRoll + 1).coerceAtMost(30); onCreationSavedChange(false) }
                            )
                            AttributeRollRow(
                                label = "Cordura (Sanity)",
                                formula = "1D6 + 8 · Estabilidad mental ante el horror",
                                value = sanityRoll,
                                onRoll = { sanityRoll = Random.nextInt(1, 7) + 8; onCreationSavedChange(false) },
                                onMinus = { sanityRoll = (sanityRoll - 1).coerceAtLeast(1); onCreationSavedChange(false) },
                                onPlus = { sanityRoll = (sanityRoll + 1).coerceAtMost(30); onCreationSavedChange(false) }
                            )

                            Text(
                                text = "Valores fijos a Nivel 1: Res. Mágica = 20 · Res. Agotamiento = 0",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }

                        1 -> {
                            Text(
                                text = "Regla de Habilidades: el manual da exactamente 12 bonos para repartir en 12 habilidades distintas (sin acumular en la misma): 1 de +60 (Arma), 1 de +40 (Arma), 3 de +30, 3 de +20 y 4 de +10.",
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
                                        skillBonuses = emptySkillBonuses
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
                                    val displayName = skillNamesEs[skill.id] ?: skill.name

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
                                                    text = if (isWeapon) "$displayName [Arma]" else displayName,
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
                                    if (skillBonuses.size == 12) "Guardar atributos y habilidades"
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
                                            text = "✓ Atributos y habilidades ya guardados en tu hoja.",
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
                                        Text("Ir a Maestrías para elegirlas")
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
                                        text = "¿Cómo obtienes tu equipo y cómo empiezas?",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "• Opción A — Dominio Introductorio (Stepping Into Darkness · Recomendado si es tu primera vez): Es el escenario tutorial del manual. Empiezas completamente sin equipo y vas encontrando tu primera arma, fuente de luz y armadura básica en las primeras salas. No necesitas configurar Equipo ni Campamento todavía.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = "• Opción B — Dominio Estándar (Partida normal): Empiezas en una mazmorra generada al azar con equipo básico de Nivel 1 antes de abrir la primera puerta:",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = "  1) En Equipo: elige 1 Arma (de tu habilidad +60) y opcionalmente escudo, equipa armadura ligera (Tela Gruesa o Cuero Blando) y activa Mochila (+20) y Cinturón.\n" +
                                            "  2) En Campamento: anota tus suministros iniciales (Raciones, Vendas, Antorchas/Aceite y Suministros de Crafteo).",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = "Durante la partida conseguirás más equipo derrotando enemigos (Botín / Spoils, p. 196), Rebuscando en salas vacías (p. 103) o en eventos.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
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
                                            Text("Campamento")
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            onModeChange(1)
                                            onTurnStepChange(0)
                                        },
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
                    // =====================================================
                    // MODO 2: ASISTENTE INTERACTIVO DE NUEVA SALA (4 PASOS)
                    // =====================================================
                    LinearProgressIndicator(
                        progress = { (safeTurnStep + 1) / 4f },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = when (safeTurnStep) {
                            0 -> "Paso 1 de 4: Cruzar una puerta (Luz y Éter)"
                            1 -> "Paso 2 de 4: Forma de sala y Mapa (D100)"
                            2 -> "Paso 3 de 4: ¿Qué hay en la sala? (Enemigos / Evento)"
                            else -> "Paso 4 de 4: Cierre de sala y Tensión"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    when (safeTurnStep) {
                        0 -> {
                            val lightCost = if (state.thickDarknessActive) 2 else 1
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
                                        text = "Entrar a una nueva sala",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Cada vez que abres una puerta hacia una zona nueva pierdes $lightCost de Luz${if (state.thickDarknessActive) " (Oscuridad densa activa)" else ""} y recuperas tu Éter disponible (${state.effectiveMaxAether}).",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = "Actual → Luz: ${state.lightsource}/${state.maxLightsource} · Éter: ${state.aether}/${state.effectiveMaxAether}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Button(
                                        onClick = {
                                            onEnterNewRoom()
                                            roomEnteredApplied = true
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            if (roomEnteredApplied) "Aplicado ✓ (tocar de nuevo si abres otra)"
                                            else "Aplicar Nueva Sala (-$lightCost Luz, +Éter)"
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onNavigate("STATUS") },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Ir a Estado (ver Oscuridad densa)")
                                    }
                                }
                            }
                        }

                        1 -> {
                            val shapeRoll = shapeRollText.toIntOrNull()?.coerceIn(1, 100)
                            val isCorridor = shapeRoll != null && shapeRoll <= 25
                            val descMax = if (isCorridor) 20 else 100
                            val descTableId = if (isCorridor) "corridor_description" else "room_description"
                            val descRoll = descRollText.toIntOrNull()?.coerceIn(1, descMax)
                            val descResult = lookupTableResult(referenceDb, descTableId, descRoll)
                            val descPage = tablePageLabel(referenceDb, descTableId)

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
                                        text = "1) Forma de la zona (Tira tu D100 físico)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "1–25 = Pasillo · 26–100 = Sala. Ese número es la Loseta que colocas en el Mapa.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    DiceInputRow(
                                        label = "D100 Forma (1–100)",
                                        value = shapeRollText,
                                        max = 100,
                                        onValueChange = {
                                            shapeRollText = it
                                            descRollText = ""
                                        }
                                    )

                                    if (shapeRoll != null) {
                                        Surface(
                                            shape = MaterialTheme.shapes.small,
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = if (isCorridor) {
                                                        "Resultado: PASILLO · Loseta #$shapeRoll"
                                                    } else {
                                                        "Resultado: SALA · Loseta #$shapeRoll"
                                                    },
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                                Text(
                                                    text = if (isCorridor) {
                                                        "En Mapa elige la Loseta #$shapeRoll (Pasillos 1–25), rótala si hace falta y mueve a tu Héroe."
                                                    } else {
                                                        "En Mapa elige la Loseta #$shapeRoll (Cuartos 26–100), rótala si hace falta y mueve a tu Héroe."
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                                )
                                            }
                                        }

                                        HorizontalDivider()

                                        Text(
                                            text = if (isCorridor) {
                                                "2) Descripción de Pasillo (opcional, D20 · $descPage)"
                                            } else {
                                                "2) Descripción de Sala (opcional, D100 · $descPage)"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        DiceInputRow(
                                            label = if (isCorridor) "D20 Pasillo (1–20)" else "D100 Sala (1–100)",
                                            value = descRollText,
                                            max = descMax,
                                            onValueChange = { descRollText = it }
                                        )
                                        if (descResult != null) {
                                            ResultCard(
                                                title = "Descripción ($descPage)",
                                                body = descResult
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = { onNavigate("MAP") },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            if (shapeRoll != null) "Ir al Mapa (colocar Loseta #$shapeRoll)"
                                            else "Ir al Mapa"
                                        )
                                    }
                                }
                            }
                        }

                        2 -> {
                            val shapeRoll = shapeRollText.toIntOrNull()
                            val isCorridor = shapeRoll != null && shapeRoll in 1..25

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
                                        text = "¿Cómo saber si hay enemigos?",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (isCorridor) {
                                        Text(
                                            text = "Sacaste Pasillo (#$shapeRoll). Normalmente los pasillos no generan contenido extra salvo que un evento indique lo contrario, pero igual puedes tirar abajo si lo necesitas.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    } else {
                                        Text(
                                            text = "Tira tu D10 físico de Contenido de Sala (o elige abajo qué salió): 1–2 Vacía · 3–5 Evento · 6–7 Trampa · 8–10 Enemigos.",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }

                                    DiceInputRow(
                                        label = "D10 Contenido (1–10)",
                                        value = contentRollText,
                                        max = 10,
                                        onValueChange = { raw ->
                                            contentRollText = raw
                                            val n = raw.toIntOrNull()
                                            if (n != null && n in 1..10) {
                                                contentType = when (n) {
                                                    in 1..2 -> "EMPTY"
                                                    in 3..5 -> "EVENT"
                                                    in 6..7 -> "TRAP"
                                                    else -> "COMBAT"
                                                }
                                                detailRollText = ""
                                            }
                                        }
                                    )

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        FilterChip(
                                            selected = contentType == "EMPTY",
                                            onClick = { contentType = "EMPTY"; detailRollText = "" },
                                            label = { Text("Vacía") }
                                        )
                                        FilterChip(
                                            selected = contentType == "EVENT",
                                            onClick = { contentType = "EVENT"; detailRollText = "" },
                                            label = { Text("Evento") }
                                        )
                                        FilterChip(
                                            selected = contentType == "TRAP",
                                            onClick = { contentType = "TRAP"; detailRollText = "" },
                                            label = { Text("Trampa") }
                                        )
                                        FilterChip(
                                            selected = contentType == "COMBAT",
                                            onClick = { contentType = "COMBAT"; detailRollText = "" },
                                            label = { Text("¡Enemigos!") }
                                        )
                                    }

                                    when (contentType) {
                                        "EMPTY" -> {
                                            val pRef = tablePageLabel(referenceDb, "scavenging")
                                            HorizontalDivider()
                                            Text(
                                                text = "Sala vacía: puedes intentar Rebuscar (Scavenging, $pRef) tirando tu D20 físico.",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            DiceInputRow(
                                                label = "D20 Rebuscar (1–20)",
                                                value = detailRollText,
                                                max = 20,
                                                onValueChange = { detailRollText = it }
                                            )
                                            lookupTableResult(
                                                referenceDb,
                                                "scavenging",
                                                detailRollText.toIntOrNull()?.coerceIn(1, 20)
                                            )?.let { res ->
                                                ResultCard(title = "Rebuscar (D20 = $detailRollText · $pRef)", body = res)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    contentType = "COMBAT"
                                                    detailRollText = ""
                                                    combatTablePickNote = "Encuentro inesperado: elige Tabla A/B y tira D20."
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text("¿Algo atrajo enemigos? Resolver Encuentro →")
                                            }
                                        }

                                        "EVENT" -> {
                                            val pRef = tablePageLabel(referenceDb, "events")
                                            HorizontalDivider()
                                            Text(
                                                text = "Evento en la sala: tira tu D100 físico en Eventos ($pRef).",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            DiceInputRow(
                                                label = "D100 Eventos (1–100)",
                                                value = detailRollText,
                                                max = 100,
                                                onValueChange = { detailRollText = it }
                                            )
                                            lookupTableResult(
                                                referenceDb,
                                                "events",
                                                detailRollText.toIntOrNull()?.coerceIn(1, 100)
                                            )?.let { res ->
                                                ResultCard(title = "Evento (D100 = $detailRollText · $pRef)", body = res)
                                            }
                                            FilledTonalButton(
                                                onClick = {
                                                    contentType = "COMBAT"
                                                    detailRollText = ""
                                                    combatTablePickNote = "Activado por un Evento: elige Tabla A/B y tira D20."
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("¿El evento atrajo enemigos? Resolver Encuentro →")
                                            }
                                        }

                                        "TRAP" -> {
                                            val pRef = tablePageLabel(referenceDb, "traps")
                                            HorizontalDivider()
                                            Text(
                                                text = "¡Trampa! Tira tu D10 físico en Trampas ($pRef).",
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            DiceInputRow(
                                                label = "D10 Trampas (1–10)",
                                                value = detailRollText,
                                                max = 10,
                                                onValueChange = { detailRollText = it }
                                            )
                                            lookupTableResult(
                                                referenceDb,
                                                "traps",
                                                detailRollText.toIntOrNull()?.coerceIn(1, 10)
                                            )?.let { res ->
                                                ResultCard(title = "Trampa (D10 = $detailRollText · $pRef)", body = res)
                                            }
                                            FilledTonalButton(
                                                onClick = {
                                                    contentType = "COMBAT"
                                                    detailRollText = ""
                                                    combatTablePickNote = "Activado por una Trampa: elige Tabla A/B y tira D20."
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("¿La trampa atrajo enemigos? Resolver Encuentro →")
                                            }
                                        }

                                        "COMBAT" -> {
                                            val pRef = tablePageLabel(referenceDb, combatTableId)
                                            HorizontalDivider()
                                            Text(
                                                text = "¿Por qué hay Tabla A y Tabla B?",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                text = "El manual tiene 40 enemigos comunes repartidos en 2 tablas de D20: Tabla A (p. 120) y Tabla B (p. 121). Para elegir cuál usar, tira 1D6 físico (1–3 = Tabla A, 4–6 = Tabla B) o usa el botón al azar:",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                FilterChip(
                                                    selected = combatTableId == "combat_encounters_a",
                                                    onClick = { combatTableId = "combat_encounters_a"; combatTablePickNote = "" },
                                                    label = { Text("Tabla A (p. 120)") }
                                                )
                                                FilterChip(
                                                    selected = combatTableId == "combat_encounters_b",
                                                    onClick = { combatTableId = "combat_encounters_b"; combatTablePickNote = "" },
                                                    label = { Text("Tabla B (p. 121)") }
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    val d6 = Random.nextInt(1, 7)
                                                    combatTableId = if (d6 <= 3) "combat_encounters_a" else "combat_encounters_b"
                                                    combatTablePickNote = "D6 = $d6 → Elegida ${if (d6 <= 3) "Tabla A (p. 120)" else "Tabla B (p. 121)"}"
                                                },
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Elegir Tabla A o B al azar (1D6)")
                                            }
                                            if (combatTablePickNote.isNotBlank()) {
                                                Text(
                                                    text = combatTablePickNote,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }

                                            DiceInputRow(
                                                label = "D20 Encuentro (1–20)",
                                                value = detailRollText,
                                                max = 20,
                                                onValueChange = { detailRollText = it }
                                            )
                                            lookupTableResult(
                                                referenceDb,
                                                combatTableId,
                                                detailRollText.toIntOrNull()?.coerceIn(1, 20)
                                            )?.let { res ->
                                                ResultCard(title = "Enemigo aparecido (D20 = $detailRollText · $pRef)", body = res)
                                            }

                                            // Guía paso a paso de cómo se juega el combate
                                            Surface(
                                                shape = MaterialTheme.shapes.small,
                                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clickable { showCombatHowTo = !showCombatHowTo },
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.SpaceBetween
                                                    ) {
                                                        Text(
                                                            text = "¿Cómo se juega el Combate? (Guía rápida)",
                                                            style = MaterialTheme.typography.labelLarge,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                                        )
                                                        Icon(
                                                            imageVector = if (showCombatHowTo) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.onTertiaryContainer
                                                        )
                                                    }
                                                    if (showCombatHowTo) {
                                                        Text(
                                                            text = "1. Quién empieza (Sorpresa): Comprueba si sorprendes o te sorprenden comparando tu Percepción/Sigilo (D100) con la Awareness del enemigo. En combate normal actúas tú primero, salvo que te sorprendan o el enemigo tenga Swift.\n" +
                                                                    "2. Tu turno (2 Acciones): Para atacar, tira 1D100 físico y saca igual o menor a tu Habilidad de arma (si sacas dobles 11, 22, 33… márcala en Habilidades). Si aciertas, usa Zona D20 (si cae en su Punto Débil es Crítico), tira el daño de tu arma (usualmente D6), resta su Armadura y baja su HP.\n" +
                                                                    "3. Turno del enemigo: Toca 'Acción D6' (o tira tu D6) para ver qué hace. Si te ataca, puedes usar una Reacción tirando 1D100 de Esquivar (Dodge) o Parar (Parry). El daño entra primero a tu Aguante (Toughness); cuando llegue a 0 pasa a Salud (Health). Si golpea tu armadura o escudo, baja -1 de Integridad.\n" +
                                                                    "4. Al ganar: Toca 'Fin de Pelea (D4)' para recuperar Aguante, suma tu XP y tira en Botín (Spoils).",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                                        )
                                                    }
                                                }
                                            }

                                            Button(
                                                onClick = { onNavigate("COMBAT") },
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Ir a Combate (añadir enemigo del Bestiario)")
                                            }
                                        }
                                    }

                                    OutlinedButton(
                                        onClick = { onNavigate("TABLES") },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Abrir pestaña Tablas completa")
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
                                        text = "Cierre de sala, Botín y Tensión",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Tras despejar la sala: recupera +D4 de Aguante si peleaste, tira Botín (Spoils, p. 196) y baja el Dado de Tensión o Dominio cuando corresponda.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = "Dado de Tensión: ${state.tensionDie.label} · Dado de Guarida / Salida: ${state.domainDie.label}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = onStepDownTension,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Bajar Tensión", maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = onStepDownDomain,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Bajar Guarida", maxLines = 1)
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        FilledTonalButton(
                                            onClick = onOpenEndFight,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Fin Combate", maxLines = 1)
                                        }
                                        FilledTonalButton(
                                            onClick = onOpenBreather,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Respiro", maxLines = 1)
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { onNavigate("GEAR") },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Equipo", maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = { onNavigate("CAMP") },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("Campamento", maxLines = 1)
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            roomEnteredApplied = false
                                            shapeRollText = ""
                                            descRollText = ""
                                            contentRollText = ""
                                            contentType = ""
                                            detailRollText = ""
                                            combatTablePickNote = ""
                                            onTurnStepChange(0)
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Siguiente sala (reiniciar al Paso 1)")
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
                            enabled = safeTurnStep > 0,
                            onClick = { onTurnStepChange(safeTurnStep - 1) }
                        ) {
                            Icon(Icons.Default.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Anterior")
                        }
                        if (safeTurnStep < 3) {
                            Button(onClick = { onTurnStepChange(safeTurnStep + 1) }) {
                                Text("Siguiente")
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Default.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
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
private fun DiceInputRow(
    label: String,
    value: String,
    max: Int,
    onValueChange: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = { input ->
                val digits = input.filter { it.isDigit() }.take(3)
                onValueChange(digits)
            },
            label = { Text(label, maxLines = 1) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        FilledTonalIconButton(
            onClick = { onValueChange(Random.nextInt(1, max + 1).toString()) }
        ) {
            Icon(Icons.Default.Casino, contentDescription = "Tirar digital")
        }
    }
}

@Composable
private fun ResultCard(title: String, body: String) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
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