package com.sirmamay.kernethalas.ui.theme

import androidx.compose.foundation.BorderStroke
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
                        text = "${if (state.lairFound) "Salida" else "Guarida"}: ${state.domainDie.label}",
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
 * Diálogo de referencia rápida de Condiciones comunes.
 */
@Composable
fun GuidedConditionsDialog(
    onDismiss: () -> Unit
) {
    val conditions = remember {
        listOf(
            "Sangrado (Bleeding X)" to "Recibes X daño cada ronda. Fuera de combate: -1 Salud por sala. Se quita con 1 Venda + Medicina.",
            "Cegado (Blinded)" to "Desventaja en pruebas (salvo Razón). Solo ataques cuerpo a cuerpo básicos; sin apuntar zonas ni Maestrías.",
            "Ardiendo (Burning)" to "Recibes 1 daño de Fuego por ronda. Quitarlo cuesta 1 Acción Estándar en combate (+2 Agotamiento fuera).",
            "Aturdido (Dazed X)" to "No puedes iniciar ataques durante X rondas.",
            "Asustado (Frightened XX)" to "Reduce ataques físicos contra la fuente en XX; baja 10 al final de cada turno.",
            "Envenenado (Poisoned X)" to "Recibes X daño cada ronda (chequeo de Resistencia/Cuerpo). Fuera de combate: -1 Salud por sala.",
            "Derribado (Prone)" to "Levantarte es Acción Gratuita; ataques contra ti tienen Ventaja y tus ataques tienen Desventaja.",
            "Inmovilizado (Restrained)" to "No puedes moverte; -20 a Acrobacias, armas, Esquivar y Atletismo. Se quita con Atletismo.",
            "Conmocionado (Stunned X)" to "No puedes actuar ni defenderte activamente durante X turnos.",
            "Paralizado (Paralyzed)" to "Incapacitado por completo; todos los ataques contra ti impactan automáticamente."
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Info, contentDescription = null, tint = CyanSanity) },
        title = { Text("Condiciones rápidas", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                conditions.forEach { (name, desc) ->
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = CryptVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(
                                text = name,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = AmberToughness
                            )
                            Text(text = desc, style = MaterialTheme.typography.bodySmall)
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
 * Flujo rápido de Backtracking (volver a una sala o pasillo ya explorado).
 */
@Composable
fun GuidedBacktrackDialog(
    state: CharacterState,
    onApplyLightCost: () -> Unit,
    onStepDownTension: () -> Unit,
    onDismiss: () -> Unit
) {
    var lightApplied by remember { mutableStateOf(false) }
    val lightCost = if (state.thickDarknessActive) 2 else 1

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Undo, contentDescription = null, tint = AmberToughness) },
        title = { Text("Regresar a sala explorada", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Al volver por una sala o pasillo ya despejado NO tiras forma, descripción, evento ni encuentro; solo gastas Luz y tiras el Dado de Tensión.",
                    style = MaterialTheme.typography.bodySmall
                )
                Button(
                    enabled = !lightApplied,
                    onClick = {
                        onApplyLightCost()
                        lightApplied = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (lightApplied) "Luz descontada (-$lightCost) y Éter restaurado ✓"
                        else "1) Descontar -$lightCost Luz (entrar)"
                    )
                }
                GuidedUsageDieCard(
                    title = "2) Dado de Tensión",
                    die = state.tensionDie,
                    description = "Tíralo al retroceder. Con 1–2 baja un nivel (al agotarse en D4 dispara Oscuridad Creciente).",
                    onStepDown = onStepDownTension
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Listo") }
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
 * Paso 1 real de Puerta (PDF original):
 * - Cerradura: D20 >= 12
 * - Trampa en cerradura: D10 >= 7 (Percepción -> Desactivar / Activar -30 + Tensión / Ignorar)
 * - Abrir: Ganzúas (fallo rompe ganzúa) o Derribar (Atletismo + Tensión; fallo da +20 en el siguiente intento).
 */
@Composable
fun GuidedDoorCheckCard(
    state: CharacterState,
    roomNumber: Int,
    onAddXp: (Int) -> Unit,
    onGoToTrap: () -> Unit,
    onStepDownTension: () -> Unit = {}
) {
    var lockD20 by remember(roomNumber) { mutableStateOf("") }
    var trapD10 by remember(roomNumber) { mutableStateOf("") }
    var trapAction by remember(roomNumber) { mutableStateOf("PERC") }
    var unlockMethod by remember(roomNumber) { mutableStateOf("THIEVERY") }
    var bruteRetryBonus by remember(roomNumber) { mutableStateOf(false) }
    var xpLockAwarded by remember(roomNumber) { mutableStateOf(false) }
    var xpTrapAwarded by remember(roomNumber) { mutableStateOf(false) }

    val d20 = lockD20.toIntOrNull()?.coerceIn(1, 20)
    val d10 = trapD10.toIntOrNull()?.coerceIn(1, 10)
    val isLocked = d20 != null && d20 >= 12
    val isTrapped = d10 != null && d10 >= 7
    val bothChecked = d20 != null && d10 != null

    val perc = guidedSkillValue(state, "perception")
    val thiev = guidedSkillValue(state, "thievery")
    val dodge = guidedSkillValue(state, "dodge")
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
                    text = "Revisar puerta antes de abrir",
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
                text = "• Cerradura (1D20): 12+ está cerrada (usa Dificultad Aleatoria).\n• Trampa en cerradura (1D10): 7+ está trampeada.",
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
                    color = CrimsonAccent.copy(alpha = 0.2f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "⚠ ¡TRAMPA EN CERRADURA! (D10 = $d10 ≥ 7)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = CrimsonAccent
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FilterChip(
                                selected = trapAction == "PERC",
                                onClick = { trapAction = "PERC" },
                                label = { Text("1. Perc", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = trapAction == "DISARM",
                                onClick = { trapAction = "DISARM" },
                                label = { Text("2. Desact", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = trapAction == "TRIGGER",
                                onClick = { trapAction = "TRIGGER" },
                                label = { Text("2. Activar", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        when (trapAction) {
                            "PERC" -> {
                                Text(
                                    text = "Si fallas Percepción, la trampa se activa y tiras Evasión.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                GuidedSkillCheckBox(title = "Detectar (Percepción)", targetPercent = perc, resetKey = roomNumber)
                            }
                            "DISARM" -> {
                                Text(
                                    text = "Latrocinio + Herramientas (fallo activa trampa; éxito +10 XP).",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                GuidedSkillCheckBox(title = "Desactivar (Latrocinio)", targetPercent = thiev, resetKey = roomNumber)
                                FilledTonalButton(
                                    enabled = !xpTrapAwarded,
                                    onClick = {
                                        onAddXp(10)
                                        xpTrapAwarded = true
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(if (xpTrapAwarded) "Trampa desactivada (+10 XP ✓)" else "Desactivada → +10 XP")
                                }
                            }
                            else -> {
                                Text(
                                    text = "Activar deliberadamente: -30 a Esquivar + tirar Dado de Tensión.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                GuidedSkillCheckBox(
                                    title = "Esquivar trampa (-30)",
                                    targetPercent = (dodge - 30).coerceAtLeast(1),
                                    modifierNote = "-30 por activar",
                                    resetKey = roomNumber
                                )
                                OutlinedButton(
                                    onClick = onStepDownTension,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Bajar Tensión si salió 1–2 (${state.tensionDie.label})")
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = onGoToTrap,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Se activó → Ir a tabla D10 de Trampas")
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
                            text = "🔒 PUERTA CERRADA (D20 = $d20 ≥ 12)",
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
                                label = { Text("Derribar ($athl%)") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (unlockMethod == "THIEVERY") {
                            Text(
                                text = "Latrocinio: si fallas se consume la ganzúa. Éxito: +10 XP.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            GuidedSkillCheckBox(title = "Forzar cerradura (Latrocinio)", targetPercent = thiev, resetKey = roomNumber)
                        } else {
                            val targetAthl = if (bruteRetryBonus) athl + 20 else athl
                            Text(
                                text = "Atletismo + Dado de Tensión (si hay trampa se activa). Si fallas, el siguiente intento gana +20.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            GuidedSkillCheckBox(
                                title = "Derribar puerta (Atletismo)",
                                targetPercent = targetAthl,
                                modifierNote = if (bruteRetryBonus) "+20 por intento previo" else "",
                                resetKey = "$roomNumber-$bruteRetryBonus"
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { bruteRetryBonus = !bruteRetryBonus },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (bruteRetryBonus) "Quitar +20" else "Fallé (+20)", style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = onStepDownTension,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Tensión (${state.tensionDie.label})", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                        FilledTonalButton(
                            enabled = !xpLockAwarded,
                            onClick = {
                                onAddXp(10)
                                xpLockAwarded = true
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (xpLockAwarded) "Puerta abierta (+10 XP sumados ✓)" else "La abrí → Sumar +10 XP")
                        }
                    }
                }
            }
        }
    }
}

/**
 * Guía paso a paso compacta para Contenedores / Cofres (cerrado con D20 >= 10, trampa con D10 >= 7).
 */
@Composable
fun GuidedDoorChestCard(
    state: CharacterState,
    defaultTitle: String = "¿Encontraste un Cofre / Contenedor?",
    onGoToLoot: () -> Unit,
    onGoToTrap: () -> Unit,
    onAddXp: (Int) -> Unit = {},
    onStepDownTension: () -> Unit = {}
) {
    var expanded by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf("CHECK") }
    var lockD20 by remember { mutableStateOf("") }
    var trapD10 by remember { mutableStateOf("") }
    var xpAwarded by remember { mutableStateOf(false) }

    val perc = guidedSkillValue(state, "perception")
    val thiev = guidedSkillValue(state, "thievery")
    val athl = guidedSkillValue(state, "athletics")
    val d20 = lockD20.toIntOrNull()?.coerceIn(1, 20)
    val d10 = trapD10.toIntOrNull()?.coerceIn(1, 10)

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
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = tab == "CHECK",
                        onClick = { tab = "CHECK" },
                        label = { Text("1. Verif", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = tab == "PERC",
                        onClick = { tab = "PERC" },
                        label = { Text("2. Trampa", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = tab == "OPEN",
                        onClick = { tab = "OPEN" },
                        label = { Text("3. Abrir", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.weight(1f)
                    )
                }

                when (tab) {
                    "CHECK" -> {
                        Text(
                            text = "Contenedor cerrado: 10+ en 1D20. Trampa en cerradura: 7+ en 1D10.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        FilledTonalButton(
                            onClick = {
                                lockD20 = Random.nextInt(1, 21).toString()
                                trapD10 = Random.nextInt(1, 11).toString()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Verificar Contenedor (D20 + D10)")
                        }
                        if (d20 != null && d10 != null) {
                            val lockedTxt = if (d20 >= 10) "🔒 Cerrado (D20=$d20)" else "✓ Abierto (D20=$d20)"
                            val trapTxt = if (d10 >= 7) "⚠ Con trampa (D10=$d10)" else "✓ Sin trampa (D10=$d10)"
                            Text(
                                text = "$lockedTxt · $trapTxt",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (d10 >= 7) CrimsonAccent else AmberToughness
                            )
                        }
                    }
                    "PERC" -> {
                        GuidedSkillCheckBox(title = "Detectar trampa (Percepción)", targetPercent = perc)
                    }
                    else -> {
                        GuidedSkillCheckBox(title = "Ganzúas (Latrocinio) — fallo rompe ganzúa", targetPercent = thiev)
                        GuidedSkillCheckBox(title = "Derribar (Atletismo + Tensión)", targetPercent = athl)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(onClick = onStepDownTension, modifier = Modifier.weight(1f)) {
                                Text("Tensión (${state.tensionDie.label})", style = MaterialTheme.typography.labelSmall)
                            }
                            FilledTonalButton(
                                enabled = !xpAwarded,
                                onClick = {
                                    onAddXp(10)
                                    xpAwarded = true
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (xpAwarded) "+10 XP ✓" else "+10 XP", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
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
 * Stepper compacto de 1 paso a la vez para Trampas (fiel al PDF original).
 */
@Composable
fun GuidedTrapStepper(
    state: CharacterState,
    onAddXp: (Int) -> Unit,
    onStepDownTension: () -> Unit = {}
) {
    var step by remember { mutableStateOf("DETECT") }
    var disarmedXp by remember { mutableStateOf(false) }

    val perc = guidedSkillValue(state, "perception")
    val thiev = guidedSkillValue(state, "thievery")
    val dodge = guidedSkillValue(state, "dodge")
    val acro = guidedSkillValue(state, "acrobatics")

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FilterChip(
                selected = step == "DETECT",
                onClick = { step = "DETECT" },
                label = { Text("1. Perc", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = step == "DISARM",
                onClick = { step = "DISARM" },
                label = { Text("2. Desact", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = step == "AVOID",
                onClick = { step = "AVOID" },
                label = { Text("2. Evitar", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = step == "TRIGGER",
                onClick = { step = "TRIGGER" },
                label = { Text("2. Activar", style = MaterialTheme.typography.labelSmall) },
                modifier = Modifier.weight(1f)
            )
        }
        when (step) {
            "DETECT" -> {
                Text(
                    text = "Si fallas Percepción, la trampa se activa y debes tirar Evasión.",
                    style = MaterialTheme.typography.bodySmall
                )
                GuidedSkillCheckBox(title = "Detectar trampa (Percepción)", targetPercent = perc)
            }
            "DISARM" -> {
                Text(
                    text = "Latrocinio + Herramientas. Fallo: se activa. Éxito: +10 XP.",
                    style = MaterialTheme.typography.bodySmall
                )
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
            "AVOID" -> {
                Text(
                    text = "Evitar: si aciertas sales sin Rebuscar y ganas +10 al próximo intento de Evasión.",
                    style = MaterialTheme.typography.bodySmall
                )
                GuidedSkillCheckBox(title = "Evitar / Evasión (Acrobacias)", targetPercent = acro)
            }
            else -> {
                Text(
                    text = "Activar deliberadamente: -30 a Esquivar + Dado de Tensión.",
                    style = MaterialTheme.typography.bodySmall
                )
                GuidedSkillCheckBox(
                    title = "Activar y esquivar (-30)",
                    targetPercent = (dodge - 30).coerceAtLeast(1),
                    modifierNote = "-30"
                )
                OutlinedButton(
                    onClick = onStepDownTension,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Bajar Tensión si salió 1–2 (${state.tensionDie.label})")
                }
            }
        }
    }
}

/**
 * Bloque de Mejora de Habilidades en Campamento (solo habilidades marcadas con dobles).
 */
@Composable
fun GuidedCampSkillImprovementCard(
    state: CharacterState,
    onOpenSkillsTab: () -> Unit
) {
    val marked = remember(state.skills) { state.skills.filter { it.markedForImprovement } }
    var lastResult by remember { mutableStateOf("") }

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
                text = "Mejorar habilidades marcadas (solo en Campamento)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = AmberToughness
            )
            if (marked.isEmpty()) {
                Text(
                    text = "No tienes habilidades marcadas con dobles todavía.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            } else {
                Text(
                    text = "Tira 1D100 por encima de tu valor actual: si superas el valor subes +1D4; si no, subes +1 (tope natural 80).",
                    style = MaterialTheme.typography.bodySmall
                )
                marked.forEach { sk ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${sk.name} (${sk.value}%)",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalButton(
                            onClick = {
                                val d100 = Random.nextInt(1, 101)
                                if (d100 > sk.value) {
                                    val gain = Random.nextInt(1, 5)
                                    val nextVal = (sk.value + gain).coerceAtMost(80)
                                    lastResult = "${sk.name}: D100=$d100 (> ${sk.value}) → +$gain (D4) → $nextVal%"
                                } else {
                                    val nextVal = (sk.value + 1).coerceAtMost(80)
                                    lastResult = "${sk.name}: D100=$d100 (≤ ${sk.value}) → +1 → $nextVal%"
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("Tirar", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                if (lastResult.isNotBlank()) {
                    Text(
                        text = "✓ $lastResult",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = CyanSanity
                    )
                }
                OutlinedButton(
                    onClick = onOpenSkillsTab,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Abrir Habilidades para anotar subidas")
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
    val baseSkill = weapon?.let { w ->
        state.skills.firstOrNull { it.name.equals(w.skillName, ignoreCase = true) }?.value
    } ?: 35
    val speed = weapon?.speed ?: 0
    val attackTarget = (baseSkill + 10 + speed).coerceIn(1, 95)
    val speedNote = when {
        speed > 0 -> "+10 ataque, +$speed Vel"
        speed < 0 -> "+10 ataque, $speed Vel"
        else -> "+10 ataque"
    }
    val damageExpr = weapon?.damageDie?.takeIf { it.isNotBlank() } ?: "1D6"
    val dmgType = weapon?.damageType.orEmpty()
    val typeBonusHint = when {
        dmgType.equals("Bludgeoning", ignoreCase = true) -> "Contundente: ignora 1 Armadura."
        dmgType.equals("Piercing", ignoreCase = true) -> "Perforante: +1 daño si actúas antes que tu objetivo."
        dmgType.equals("Slashing", ignoreCase = true) -> "Cortante: +1 daño en zonas sin armadura."
        else -> ""
    }
    var isCritical by remember(round) { mutableStateOf(false) }
    var lastDamageText by remember(round) { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        GuidedSkillCheckBox(
            title = "Tirada de Ataque (${weapon?.name ?: "Arma base"})",
            targetPercent = attackTarget,
            modifierNote = speedNote,
            resetKey = round
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = isCritical,
                onClick = { isCritical = !isCritical },
                label = { Text(if (isCritical) "Crítico x2 ✓" else "Crítico x2", style = MaterialTheme.typography.labelSmall) }
            )
            FilledTonalButton(
                onClick = {
                    val (_, detail) = CombatDice.rollDamageTable(damageExpr, isCritical = isCritical)
                    lastDamageText = detail
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Daño ($damageExpr)", maxLines = 1)
            }
        }
        if (lastDamageText.isNotBlank()) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = CryptVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "$lastDamageText ${if (dmgType.isNotBlank()) "($dmgType)" else ""}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = AmberToughness
                    )
                    Text(
                        text = "Tabla p. 70 (1=0 · 2–4=1 · 5–7=2 · 8–9=3 · 10+=4). ${typeBonusHint}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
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
        Text(
            text = "Nota: cada Reacción extra en la misma ronda lleva -20 acumulativo. Si atacante y defensor fallan, el defensor recibe 1 de daño inevitable.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary
        )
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
        var defMoveText by remember(round) { mutableStateOf("") }
        OutlinedButton(
            onClick = {
                val (r, txt) = CombatDice.rollDefensiveMove()
                defMoveText = "D10 = $r → $txt"
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("¡Gané defensa! → Movimiento Defensivo (D10)")
        }
        if (defMoveText.isNotBlank()) {
            Surface(
                shape = MaterialTheme.shapes.small,
                color = CryptVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = defMoveText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = CyanSanity,
                    modifier = Modifier.padding(8.dp)
                )
            }
        }
    }
}

/**
 * Tirador real de Dados de Uso (Tensión / Guarida): tira el dado actual y avisa si sale 1-2.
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