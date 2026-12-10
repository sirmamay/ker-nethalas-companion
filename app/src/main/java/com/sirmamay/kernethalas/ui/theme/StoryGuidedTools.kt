package com.sirmamay.kernethalas.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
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
import com.sirmamay.kernethalas.model.CombatDice
import com.sirmamay.kernethalas.model.UsageDie
import kotlin.random.Random

internal fun guidedSkillValue(state: CharacterState, skillId: String): Int {
    return state.skills.firstOrNull { it.id.equals(skillId, ignoreCase = true) }?.value ?: 0
}

/**
 * Barra compacta y colapsable de stats para el Modo Guía (1 línea por defecto).
 */
@Composable
fun GuidedCollapsibleHud(
    state: CharacterState,
    expanded: Boolean,
    onToggle: () -> Unit,
    onAdjustHealth: (Int) -> Unit,
    onAdjustToughness: (Int) -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CryptVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "❤ ${state.health}/${state.maxHealth}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = CrimsonAccent
                    )
                    Text(
                        text = "🛡 ${state.toughness}/${state.maxToughness}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = AmberToughness
                    )
                    Text(
                        text = "🔥 ${state.lightsource}/${state.maxLightsource}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = CyanSanity
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (expanded) "Ocultar" else "Ver más",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) "Ocultar stats" else "Mostrar stats",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            if (expanded) {
                Spacer(Modifier.height(6.dp))
                HorizontalDivider()
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Éter: ${state.aether}/${state.effectiveMaxAether}",
                        style = MaterialTheme.typography.labelSmall,
                        color = VioletAether,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Tensión: ${state.tensionDie.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = VioletAether,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Dominio: ${state.domainDie.label}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onAdjustToughness(-1) },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        modifier = Modifier.weight(1f).height(30.dp)
                    ) { Text("-1 Ag", style = MaterialTheme.typography.labelSmall) }
                    OutlinedButton(
                        onClick = { onAdjustToughness(1) },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        modifier = Modifier.weight(1f).height(30.dp)
                    ) { Text("+1 Ag", style = MaterialTheme.typography.labelSmall) }
                    OutlinedButton(
                        onClick = { onAdjustHealth(-1) },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        modifier = Modifier.weight(1f).height(30.dp)
                    ) { Text("-1 HP", style = MaterialTheme.typography.labelSmall) }
                    OutlinedButton(
                        onClick = { onAdjustHealth(1) },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        modifier = Modifier.weight(1f).height(30.dp)
                    ) { Text("+1 HP", style = MaterialTheme.typography.labelSmall) }
                }
            }
        }
    }
}

/**
 * Diálogo compacto de Dados Rápidos (se abre desde el ícono 🎲 superior).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GuidedQuickDiceDialog(
    onDismiss: () -> Unit
) {
    var lastResult by remember { mutableStateOf("Toca un dado para tirar") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Casino, contentDescription = null, tint = AmberToughness) },
        title = { Text("Dados rápidos", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = CryptVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = lastResult,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = AmberToughness,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(4, 6, 8, 10, 12, 20, 100).forEach { sides ->
                        FilledTonalButton(
                            onClick = {
                                val r = Random.nextInt(1, sides + 1)
                                lastResult = "D$sides → $r"
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("D$sides")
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

/**
 * Comprobador D100 reutilizable (permite anotar dado físico o tirar en la app).
 */
@Composable
fun GuidedSkillCheckBox(
    title: String,
    targetPercent: Int,
    modifierNote: String = "",
    resetKey: Any = Unit
) {
    var rollText by remember(resetKey, title) { mutableStateOf("") }
    val safeTarget = targetPercent.coerceIn(1, 95)
    val rollNum = rollText.toIntOrNull()?.coerceIn(1, 100)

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
                text = "$title · Objetivo ≤ $safeTarget%${if (modifierNote.isNotBlank()) " ($modifierNote)" else ""}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = AmberToughness
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = rollText,
                    onValueChange = { rollText = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text("D100 físico o digital (1–100)", maxLines = 1) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    trailingIcon = {
                        if (rollText.isNotEmpty()) {
                            IconButton(onClick = { rollText = "" }) {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                FilledTonalButton(
                    onClick = { rollText = Random.nextInt(1, 101).toString() },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Tirar")
                }
            }
            if (rollNum != null) {
                val isDoubles = rollNum in listOf(11, 22, 33, 44, 55, 66, 77, 88, 99)
                val isFumble = rollNum >= 96
                val success = rollNum <= safeTarget && !isFumble
                val msg = when {
                    isFumble -> "✗ PIFIA ($rollNum): fallo automático."
                    success && isDoubles -> "✓ ¡CRÍTICO con dobles ($rollNum)! Marca esta habilidad para mejorarla."
                    success -> "✓ ¡ÉXITO ($rollNum ≤ $safeTarget%)!"
                    isDoubles -> "✗ Fallo ($rollNum > $safeTarget%), pero sacaste dobles."
                    else -> "✗ Fallo ($rollNum > $safeTarget%)."
                }
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (success) CyanSanity else CrimsonAccent
                )
            }
        }
    }
}

/**
 * Paso 1 real de Puerta: determina si está cerrada (D20 >= 12) y si tiene trampa (D10 >= 7).
 */
@Composable
fun GuidedDoorCheckCard(
    state: CharacterState,
    roomNumber: Int,
    onAddXp: (Int) -> Unit,
    onGoToTrap: () -> Unit
) {
    var lockD20 by remember(roomNumber) { mutableStateOf("") }
    var trapD10 by remember(roomNumber) { mutableStateOf("") }
    var unlockMethod by remember(roomNumber) { mutableStateOf("THIEVERY") }
    var xpAwarded by remember(roomNumber) { mutableStateOf(false) }

    val d20 = lockD20.toIntOrNull()?.coerceIn(1, 20)
    val d10 = trapD10.toIntOrNull()?.coerceIn(1, 10)
    val isLocked = d20 != null && d20 >= 12
    val isTrapped = d10 != null && d10 >= 7
    val bothChecked = d20 != null && d10 != null

    val thiev = guidedSkillValue(state, "thievery")
    val athl = guidedSkillValue(state, "athletics")

    Surface(
        shape = MaterialTheme.shapes.small,
        color = CryptVariant,
        border = BorderStroke(
            1.dp,
            when {
                isTrapped -> CrimsonAccent
                isLocked -> AmberToughness
                bothChecked -> CyanSanity
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Revisar la puerta antes de abrir",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = AmberToughness
                )
                FilledTonalButton(
                    onClick = {
                        lockD20 = Random.nextInt(1, 21).toString()
                        trapD10 = Random.nextInt(1, 11).toString()
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Verificar", style = MaterialTheme.typography.labelMedium)
                }
            }

            Text(
                text = "• Cerradura (1D20): 12+ está cerrada.\n• Trampa (1D10): 7+ tiene trampa.",
                style = MaterialTheme.typography.bodySmall
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = lockD20,
                    onValueChange = { lockD20 = it.filter { c -> c.isDigit() }.take(2) },
                    label = { Text("Cerradura D20", maxLines = 1) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = trapD10,
                    onValueChange = { trapD10 = it.filter { c -> c.isDigit() }.take(2) },
                    label = { Text("Trampa D10", maxLines = 1) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            if (bothChecked && !isLocked && !isTrapped) {
                Text(
                    text = "✓ Puerta libre y sin trampa (D20=$d20, D10=$d10). Puedes cruzarla directo.",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = CyanSanity
                )
            }

            if (isTrapped) {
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
                            text = "⚠ ¡TRAMPA EN LA PUERTA! (D10 = $d10 ≥ 7). Resuélvela antes de entrar.",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = CrimsonAccent
                        )
                        Button(
                            onClick = onGoToTrap,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Resolver Trampa paso a paso →")
                        }
                    }
                }
            }

            if (isLocked) {
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = CryptSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "🔒 PUERTA CERRADA (D20 = $d20 ≥ 12). Elige cómo abrirla:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = AmberToughness
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = unlockMethod == "THIEVERY",
                                onClick = { unlockMethod = "THIEVERY" },
                                label = { Text("Ganzúas ($thiev%)") },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = unlockMethod == "ATHLETICS",
                                onClick = { unlockMethod = "ATHLETICS" },
                                label = { Text("Forzar ($athl%)") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (unlockMethod == "THIEVERY") {
                            GuidedSkillCheckBox(title = "Abrir cerradura (Latrocinio)", targetPercent = thiev, resetKey = roomNumber)
                        } else {
                            GuidedSkillCheckBox(title = "Forzar puerta (Atletismo)", targetPercent = athl, resetKey = roomNumber)
                        }
                        FilledTonalButton(
                            enabled = !xpAwarded,
                            onClick = {
                                onAddXp(10)
                                xpAwarded = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (xpAwarded) "Puerta abierta (+10 XP sumados ✓)" else "La abrí → Sumar +10 XP")
                        }
                    }
                }
            }
        }
    }
}

/**
 * Guía paso a paso compacta para Cofres cerrados.
 */
@Composable
fun GuidedDoorChestCard(
    state: CharacterState,
    defaultTitle: String = "¿Encontraste un Cofre cerrado?",
    onGoToLoot: () -> Unit,
    onGoToTrap: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf("PERC") }

    val perc = guidedSkillValue(state, "perception")
    val thiev = guidedSkillValue(state, "thievery")
    val athl = guidedSkillValue(state, "athletics")

    Surface(
        shape = MaterialTheme.shapes.small,
        color = CryptSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = AmberToughness, modifier = Modifier.size(16.dp))
                    Text(defaultTitle, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
                TextButton(
                    onClick = { expanded = !expanded },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                ) {
                    Text(if (expanded) "Ocultar" else "Guiarme")
                }
            }

            if (expanded) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = tab == "PERC",
                        onClick = { tab = "PERC" },
                        label = { Text("1. Trampa") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = tab == "THIEV",
                        onClick = { tab = "THIEV" },
                        label = { Text("2. Ganzúa") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = tab == "ATHL",
                        onClick = { tab = "ATHL" },
                        label = { Text("2. Forzar") },
                        modifier = Modifier.weight(1f)
                    )
                }
                when (tab) {
                    "PERC" -> GuidedSkillCheckBox(title = "Buscar trampa (Percepción)", targetPercent = perc)
                    "THIEV" -> GuidedSkillCheckBox(title = "Abrir cerradura (Latrocinio)", targetPercent = thiev)
                    else -> GuidedSkillCheckBox(title = "Forzar (Atletismo)", targetPercent = athl)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(onClick = onGoToTrap, modifier = Modifier.weight(1f)) {
                        Text("¡Trampa!", style = MaterialTheme.typography.labelMedium)
                    }
                    Button(onClick = onGoToLoot, modifier = Modifier.weight(1f)) {
                        Text("Botín →", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

/**
 * Stepper compacto de 1 paso a la vez para Trampas (sin apilar 3 cajas).
 */
@Composable
fun GuidedTrapStepper(
    state: CharacterState,
    onAddXp: (Int) -> Unit
) {
    var step by remember { mutableStateOf("DETECT") }
    var disarmedXp by remember { mutableStateOf(false) }

    val perc = guidedSkillValue(state, "perception")
    val thiev = guidedSkillValue(state, "thievery")
    val acro = guidedSkillValue(state, "acrobatics")

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = step == "DETECT",
                onClick = { step = "DETECT" },
                label = { Text("1. Detectar") },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = step == "DISARM",
                onClick = { step = "DISARM" },
                label = { Text("2. Desactivar") },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = step == "DODGE",
                onClick = { step = "DODGE" },
                label = { Text("2. Esquivar") },
                modifier = Modifier.weight(1f)
            )
        }
        when (step) {
            "DETECT" -> GuidedSkillCheckBox(title = "Detectar trampa (Percepción)", targetPercent = perc)
            "DISARM" -> {
                GuidedSkillCheckBox(title = "Desactivar trampa (Latrocinio)", targetPercent = thiev)
                FilledTonalButton(
                    enabled = !disarmedXp,
                    onClick = {
                        onAddXp(10)
                        disarmedXp = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (disarmedXp) "Trampa desactivada (+10 XP ✓)" else "Desactivada → Sumar +10 XP")
                }
            }
            else -> GuidedSkillCheckBox(title = "Esquivar trampa (Acrobacias)", targetPercent = acro)
        }
    }
}

/**
 * Tiradores de Combate integrados para el Modo Guía (Ataque D100, Daño de Arma y Defensa D100).
 */
@Composable
fun GuidedCombatAttackHelper(
    state: CharacterState,
    round: Int
) {
    val weapon = state.gear.mainHand
    val weaponSkill = weapon?.let { w ->
        state.skills.firstOrNull { it.name.equals(w.skillName, ignoreCase = true) }?.value
    } ?: 35
    val damageExpr = weapon?.damageDie?.takeIf { it.isNotBlank() } ?: "1D6"
    var lastDamageText by remember(round) { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        GuidedSkillCheckBox(
            title = "Tirada de Ataque (${weapon?.name ?: "Arma base"})",
            targetPercent = weaponSkill,
            resetKey = round
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalButton(
                onClick = {
                    val (_, detail) = CombatDice.rollNumberExpression(damageExpr)
                    lastDamageText = "Daño ($damageExpr ${weapon?.damageType.orEmpty()}): $detail"
                }
            ) {
                Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Tirar daño ($damageExpr)")
            }
            if (lastDamageText.isNotBlank()) {
                Text(
                    text = lastDamageText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = AmberToughness,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun GuidedCombatDefenseHelper(
    state: CharacterState,
    round: Int
) {
    var mode by remember { mutableStateOf("DODGE") }
    val dodgeVal = guidedSkillValue(state, "dodge")
    val weapon = state.gear.mainHand
    val weaponSkill = weapon?.let { w ->
        state.skills.firstOrNull { it.name.equals(w.skillName, ignoreCase = true) }?.value
    } ?: 35
    val parryBonus = state.gear.offHandShieldParry
    val parryTarget = (weaponSkill + parryBonus).coerceIn(1, 95)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = mode == "DODGE",
                onClick = { mode = "DODGE" },
                label = { Text("Esquivar ($dodgeVal%)") },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = mode == "PARRY",
                onClick = { mode = "PARRY" },
                label = { Text("Parar ($parryTarget%)") },
                modifier = Modifier.weight(1f)
            )
        }
        if (mode == "DODGE") {
            GuidedSkillCheckBox(
                title = "Reacción: Esquivar (Dodge)",
                targetPercent = dodgeVal,
                resetKey = round
            )
        } else {
            val shieldNote = state.gear.offHandShieldName?.let { "+$parryBonus% por $it" }.orEmpty()
            GuidedSkillCheckBox(
                title = "Reacción: Parar (Parry)",
                targetPercent = parryTarget,
                modifierNote = shieldNote,
                resetKey = round
            )
        }
    }
}

/**
 * Tirador real de Dados de Uso (Tensión / Dominio): tira el dado actual y avisa si sale 1-2.
 */
@Composable
fun GuidedUsageDieCard(
    title: String,
    die: UsageDie,
    description: String,
    onStepDown: () -> Unit
) {
    val sides = Regex("""(\d+)""").find(die.label)?.groupValues?.getOrNull(1)?.toIntOrNull()
    var lastRoll by remember(die) { mutableStateOf<Int?>(null) }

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
                    text = "$title (${die.label})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = AmberToughness
                )
                if (sides != null) {
                    FilledTonalButton(
                        onClick = { lastRoll = Random.nextInt(1, sides + 1) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Tirar ${die.label}")
                    }
                }
            }
            Text(text = description, style = MaterialTheme.typography.bodySmall)

            lastRoll?.let { r ->
                val degrades = r <= 2
                Text(
                    text = if (degrades) {
                        "⚠ Salió $r (1–2): ¡El dado baja un nivel!"
                    } else {
                        "✓ Salió $r (3+): Se mantiene en ${die.label}."
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (degrades) CrimsonAccent else CyanSanity
                )
                if (degrades) {
                    Button(
                        onClick = {
                            onStepDown()
                            lastRoll = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Aplicar bajada de $title")
                    }
                }
            }
            TextButton(
                onClick = onStepDown,
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("Bajar manualmente (si tiraste físico 1–2)", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}