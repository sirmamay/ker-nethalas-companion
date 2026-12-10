package com.sirmamay.kernethalas.ui.theme

import androidx.compose.foundation.BorderStroke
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
 * Guía paso a paso para Puertas Cerradas y Cofres.
 */
@Composable
fun GuidedDoorChestCard(
    state: CharacterState,
    defaultTitle: String = "¿Puerta cerrada o Cofre?",
    onGoToLoot: () -> Unit,
    onGoToTrap: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var method by remember { mutableStateOf("THIEVERY") }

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
                Text(
                    text = "Paso 1: Revisa si tiene trampa antes de tocarla.",
                    style = MaterialTheme.typography.bodySmall
                )
                GuidedSkillCheckBox(title = "1) Buscar trampa (Percepción)", targetPercent = perc)

                Text(
                    text = "Paso 2: Elige cómo abrirlo (Latrocinio con ganzúas o Atletismo a la fuerza; forzar suele hacer ruido).",
                    style = MaterialTheme.typography.bodySmall
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = method == "THIEVERY",
                        onClick = { method = "THIEVERY" },
                        label = { Text("Ganzúas ($thiev%)") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = method == "ATHLETICS",
                        onClick = { method = "ATHLETICS" },
                        label = { Text("Forzar ($athl%)") },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (method == "THIEVERY") {
                    GuidedSkillCheckBox(title = "2) Abrir cerradura (Latrocinio)", targetPercent = thiev)
                } else {
                    GuidedSkillCheckBox(title = "2) Forzar (Atletismo)", targetPercent = athl)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onGoToTrap,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("¡Tenía trampa!", style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = onGoToLoot,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Abrir botín →", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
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

/**
 * Barra compacta de dados rápidos (D4..D100) disponible en toda la guía.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GuidedQuickDiceBar() {
    var expanded by remember { mutableStateOf(false) }
    var lastResult by remember { mutableStateOf("") }

    Surface(
        shape = MaterialTheme.shapes.small,
        color = CryptVariant,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Casino, contentDescription = null, tint = AmberToughness, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (lastResult.isNotBlank()) "Dados rápidos · $lastResult" else "Dados rápidos (en la app)",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                TextButton(
                    onClick = { expanded = !expanded },
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                ) {
                    Text(if (expanded) "Cerrar" else "Abrir")
                }
            }
            if (expanded) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(4, 6, 8, 10, 12, 20, 100).forEach { sides ->
                        AssistChip(
                            onClick = {
                                val r = Random.nextInt(1, sides + 1)
                                lastResult = "D$sides = $r"
                            },
                            label = { Text("D$sides") }
                        )
                    }
                }
            }
        }
    }
}