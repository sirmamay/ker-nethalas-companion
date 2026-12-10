package com.sirmamay.kernethalas.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.sirmamay.kernethalas.model.CharacterState
import com.sirmamay.kernethalas.model.ReferenceDatabase
import com.sirmamay.kernethalas.model.TableEntry
import com.sirmamay.kernethalas.ui.KerNethalasViewModel
import kotlin.random.Random

private data class DetectedSkillCheck(
    val label: String,
    val baseValue: Int,
    val modifier: Int
) {
    val target: Int get() = (baseValue + modifier).coerceIn(1, 95)
}

private fun detectSkillCheck(text: String, state: CharacterState): DetectedSkillCheck? {
    val skillPatterns = listOf(
        Triple("scavenging", "Rebuscar (Scavenging)", listOf("scaveng", "rebuscar")),
        Triple("perception", "Percepción (Perception)", listOf("perception", "percepción", "percepcion")),
        Triple("acrobatics", "Acrobacias (Acrobatics)", listOf("acrobatics", "acrobacias")),
        Triple("athletics", "Atletismo (Athletics)", listOf("athletics", "atletismo")),
        Triple("thievery", "Latrocinio (Thievery)", listOf("thievery", "latrocinio", "forzar")),
        Triple("stealth", "Sigilo (Stealth)", listOf("stealth", "sigilo")),
        Triple("resolve", "Determinación (Resolve)", listOf("resolve", "determinación", "determinacion")),
        Triple("medicine", "Medicina (Medicine)", listOf("medicine", "medicina")),
        Triple("occult", "Ocultismo (Occult)", listOf("occult", "ocultismo")),
        Triple("survival", "Supervivencia (Survival)", listOf("survival", "supervivencia"))
    )

    val lower = text.lowercase()
    for ((skillId, label, keywords) in skillPatterns) {
        val hit = keywords.firstOrNull { lower.contains(it) } ?: continue
        val baseVal = state.skills.firstOrNull {
            it.id.equals(skillId, ignoreCase = true) ||
                    it.name.contains(hit, ignoreCase = true)
        }?.value ?: continue

        val modRegex = Regex("""${Regex.escape(hit)}[^.\n]{0,20}?([+-]\s*\d+)""", RegexOption.IGNORE_CASE)
        val mod = modRegex.find(text)?.groupValues?.getOrNull(1)?.replace(" ", "")?.toIntOrNull() ?: 0
        return DetectedSkillCheck(label = label, baseValue = baseVal, modifier = mod)
    }
    return null
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StoryResolutionAssistant(
    entry: TableEntry,
    state: CharacterState,
    db: ReferenceDatabase,
    vm: KerNethalasViewModel,
    onNavigateStage: (StoryStage, String) -> Unit,
    onOpenManualAi: () -> Unit
) {
    val fullText = "${entry.title} ${entry.effect}".trim()
    val lower = fullText.lowercase()

    val mentionsScavenge = lower.contains("scaveng") || lower.contains("rebuscar")
    val scavengeTimes = Regex("""(\d+)\s*veces""", RegexOption.IGNORE_CASE)
        .find(fullText)?.groupValues?.getOrNull(1)?.toIntOrNull()

    val mentionsTrap = lower.contains("trampa") || lower.contains("traps")
    val mentionsSpoils = lower.contains("botín") || lower.contains("botin") || lower.contains("spoils")
    val mentionsTrader = lower.contains("comerciante") || lower.contains("trader")
    val mentionsAltar = lower.contains("altar") || lower.contains("sacrifica")
    val mentionsCombat = lower.contains("encuentro") || lower.contains("enemigo") ||
            lower.contains("combate") || lower.contains("emboscada") || lower.contains("ataca")
    val mentionsHealth = lower.contains("health") || lower.contains("salud")
    val mentionsToughness = lower.contains("toughness") || lower.contains("aguante")
    val mentionsTension = lower.contains("tensión") || lower.contains("tension")
    val mentionsDomain = lower.contains("dominio") || lower.contains("domain")

    val detectedCheck = remember(fullText, state.skills) { detectSkillCheck(fullText, state) }

    val steps = remember(fullText, detectedCheck) {
        buildList {
            if (mentionsScavenge) {
                val repeatNote = if (scavengeTimes != null) " (puedes repetir hasta $scavengeTimes veces aquí)" else ""
                add("1) Tira 1D100 físico ≤ tu habilidad de Rebuscar${detectedCheck?.let { " (${it.target}%)" } ?: ""}.")
                add("2) Si aciertas, tira 1D20 en la tabla de Rebuscar (Scavenging)$repeatNote.")
            }
            if (mentionsTrap) {
                add("Resuelve una Trampa: pasa al paso de Trampas y tira 1D10 físico para ver cuál es.")
            }
            if (mentionsSpoils) {
                add("¡Botín gratis! Tira 1D6 físico en la tabla de Botín (Spoils) abajo mismo.")
            }
            if (mentionsTrader) {
                add("Comerciante (Manual p. 221): puedes vender objetos de tu mochila o comprar equipo/suministros sin gastar turnos de sala.")
            }
            if (mentionsAltar) {
                add("Decide si aceptas el trato del altar. Si lo aceptas, aplica el costo abajo (ej. -1 Salud) y anota el beneficio temporal.")
            }
            if (mentionsCombat) {
                add("Este resultado puede detonar un combate: entra a Encuentro para tirar en Tabla A/B o elegir al enemigo del bestiario.")
            }
            if (detectedCheck != null && !mentionsScavenge) {
                val modTxt = if (detectedCheck.modifier != 0) " (${if (detectedCheck.modifier > 0) "+" else ""}${detectedCheck.modifier})" else ""
                add("Chequeo de ${detectedCheck.label}: tira 1D100 físico y saca ≤ ${detectedCheck.target}%$modTxt.")
            }
        }
    }

    var checkRoll by remember(entry) { mutableStateOf("") }
    var inlineSpoilsRoll by remember(entry) { mutableStateOf("") }

    Surface(
        shape = MaterialTheme.shapes.small,
        color = CryptVariant,
        border = BorderStroke(1.dp, AmberToughness.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Assistant,
                    contentDescription = null,
                    tint = AmberToughness,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "¿Qué hago ahora?",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = AmberToughness
                )
            }

            if (steps.isEmpty()) {
                Text(
                    text = "Aplica el efecto descrito arriba en tu hoja y, cuando termines, continúa al Cierre de sala.",
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                steps.forEach { step ->
                    Text(
                        text = "• $step",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            // Comprobador rápido de D100 si se detectó un chequeo de habilidad
            if (detectedCheck != null) {
                val rollNum = checkRoll.toIntOrNull()?.coerceIn(1, 100)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = checkRoll,
                        onValueChange = { checkRoll = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text("Tu D100 (≤ ${detectedCheck.target}%)", maxLines = 1) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalIconButton(
                        onClick = { checkRoll = Random.nextInt(1, 101).toString() }
                    ) {
                        Icon(Icons.Default.Casino, contentDescription = "Tirar D100")
                    }
                }
                if (rollNum != null) {
                    val isDoubles = rollNum in listOf(11, 22, 33, 44, 55, 66, 77, 88, 99)
                    val isFumble = rollNum >= 96
                    val success = rollNum <= detectedCheck.target && !isFumble
                    val verdict = when {
                        isFumble -> "✗ Pifia ($rollNum): fallo automático."
                        success && isDoubles -> "✓ ¡ÉXITO CRÍTICO con dobles ($rollNum)! Marca ${detectedCheck.label} en Habilidades."
                        success -> "✓ ¡Éxito ($rollNum ≤ ${detectedCheck.target}%)!"
                        isDoubles -> "✗ Fallo ($rollNum > ${detectedCheck.target}%), pero sacaste dobles."
                        else -> "✗ Fallo ($rollNum > ${detectedCheck.target}%)."
                    }
                    Text(
                        text = verdict,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (success) CyanSanity else CrimsonAccent
                    )
                }
            }

            // Tirada rápida de Botín (Spoils D6) inline si el evento da botín
            if (mentionsSpoils) {
                val spoilsNum = inlineSpoilsRoll.toIntOrNull()?.coerceIn(1, 6)
                val spoilsTable = db.tables.firstOrNull { it.id == "spoils" }
                val spoilsHit = if (spoilsNum != null) {
                    spoilsTable?.entries?.firstOrNull { it.matches(spoilsNum) }
                } else null

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = inlineSpoilsRoll,
                        onValueChange = { inlineSpoilsRoll = it.filter { c -> c.isDigit() }.take(1) },
                        label = { Text("Botín rápido D6 (1–6)", maxLines = 1) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalIconButton(
                        onClick = { inlineSpoilsRoll = Random.nextInt(1, 7).toString() }
                    ) {
                        Icon(Icons.Default.Casino, contentDescription = "Tirar D6 Botín")
                    }
                }
                if (spoilsHit != null) {
                    Surface(
                        shape = MaterialTheme.shapes.extraSmall,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Botín [${spoilsHit.rangeLabel}]: ${spoilsHit.title.ifBlank { "" }} ${spoilsHit.effect}".trim(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }
            }

            // Botones de acción rápida para cambiar de fase o ajustar stats
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (mentionsScavenge) {
                    Button(
                        onClick = {
                            val note = if (scavengeTimes != null) {
                                "Evento: puedes rebuscar hasta $scavengeTimes veces en esta sala."
                            } else {
                                "Rebuscar desde evento de sala."
                            }
                            onNavigateStage(StoryStage.EMPTY_ROOM, note)
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (scavengeTimes != null) "Ir a Rebuscar (x$scavengeTimes) →" else "Ir a Rebuscar (D20) →",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                if (mentionsTrap) {
                    Button(
                        onClick = { onNavigateStage(StoryStage.TRAP, "Trampa detonada por evento.") },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Ir a Trampa (D10) →", style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (mentionsCombat) {
                    Button(
                        onClick = { onNavigateStage(StoryStage.ENCOUNTER_ROLL, "Encuentro detonado por evento.") },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Ir a Encuentro →", style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (mentionsHealth) {
                    AssistChip(onClick = { vm.adjustHealth(-1) }, label = { Text("-1 Salud") })
                    AssistChip(onClick = { vm.adjustHealth(1) }, label = { Text("+1 Salud") })
                }
                if (mentionsToughness) {
                    AssistChip(onClick = { vm.adjustToughness(-1) }, label = { Text("-1 Aguante") })
                    AssistChip(onClick = { vm.adjustToughness(5) }, label = { Text("+5 Aguante") })
                }
                if (mentionsTension) {
                    AssistChip(
                        onClick = { vm.stepDownTensionDie() },
                        label = { Text("Bajar Tensión (${state.tensionDie.label})") }
                    )
                }
                if (mentionsDomain) {
                    AssistChip(
                        onClick = { vm.stepDownDomainDie() },
                        label = { Text("Bajar Dominio (${state.domainDie.label})") }
                    )
                }
            }

            TextButton(
                onClick = onOpenManualAi,
                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                modifier = Modifier.align(Alignment.End)
            ) {
                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text("¿No quedó claro? Preguntar al Manual (IA)", style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}