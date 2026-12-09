package com.sirmamay.kernethalas.ui.theme

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private data class GuideStep(
    val title: String,
    val summary: String,
    val appActionHint: String,
    val actionLabel: String,
    val targetKey: String
)

private val setupSteps = listOf(
    GuideStep(
        title = "1. Perfil y estadísticas base",
        summary = "Define el nombre de tu personaje y sus valores máximos (Health, Toughness, Aether, Sanity, MR y ER).",
        appActionHint = "Toca el botón de abajo para abrir el editor de personaje.",
        actionLabel = "Editar personaje",
        targetKey = "EDIT_CHAR"
    ),
    GuideStep(
        title = "2. Ajustar Habilidades (Skills)",
        summary = "Configura los porcentajes iniciales de tus habilidades de combate y exploración.",
        appActionHint = "Usa -5 y +5 en cada skill. Cuando saques dobles al jugar, marca la casilla para mejorarla después.",
        actionLabel = "Ir a Skills",
        targetKey = "SKILLS"
    ),
    GuideStep(
        title = "3. Equipar arma, escudo y armadura",
        summary = "Selecciona tu arma principal, escudo, piezas de armadura, mochila, cinturón y oro inicial.",
        appActionHint = "La app calculará automáticamente tus penalizaciones de armadura y capacidad de carga.",
        actionLabel = "Ir a Equipo",
        targetKey = "GEAR"
    ),
    GuideStep(
        title = "4. Elegir Maestrías (Masteries)",
        summary = "Asigna las maestrías iniciales de tu personaje y marca sus habilidades de rango 1.",
        appActionHint = "Al activar habilidades sostenidas, tu Aether disponible se ajustará solo.",
        actionLabel = "Ir a Masteries",
        targetKey = "MASTERIES"
    ),
    GuideStep(
        title = "5. Revisar Luz, Dados y Suministros",
        summary = "Verifica tu fuente de luz, los dados de Tensión y Dominio en Estado, y anota tus raciones/vendas en Camp.",
        appActionHint = "Cuando todo esté listo, cambia arriba a 'Turno paso a paso' para empezar a explorar.",
        actionLabel = "Ir a Camp",
        targetKey = "CAMP"
    )
)

private val turnSteps = listOf(
    GuideStep(
        title = "Paso 1: Entrar a una nueva sala",
        summary = "Cada vez que cruzas una puerta hacia una zona nueva, consumes luz y recuperas tu Aether disponible.",
        appActionHint = "En Estado, presiona el botón 'Nueva Sala' (marca Oscuridad Densa si aplica).",
        actionLabel = "Ir a Estado",
        targetKey = "STATUS"
    ),
    GuideStep(
        title = "Paso 2: Generar la sala y mapearla",
        summary = "Determina la forma de la sala, puertas y eventos usando las tablas de referencia del dominio.",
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
        summary = "Al derrotar enemigos, recuperas D4 de Toughness, tiras en la tabla de botín (Spoils) y sumas experiencia.",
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

@Composable
fun GuidedPlayDialog(
    onNavigate: (String) -> Unit,
    onOpenManualAi: () -> Unit,
    onDismiss: () -> Unit
) {
    var mode by remember { mutableIntStateOf(0) } // 0 = Primera partida, 1 = Turno paso a paso
    var checkedSetup by remember { mutableStateOf(setOf<Int>()) }
    var currentTurnStep by remember { mutableIntStateOf(0) }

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
                        onClick = { mode = 0 },
                        label = { Text("1. Primera partida") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = mode == 1,
                        onClick = { mode = 1 },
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
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (mode == 0) {
                    Text(
                        text = "Sigue estos 5 pasos en orden para dejar listo tu primer personaje:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    setupSteps.forEachIndexed { index, step ->
                        val done = index in checkedSetup
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (done) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(
                                        checked = done,
                                        onCheckedChange = { isChecked ->
                                            checkedSetup = if (isChecked) checkedSetup + index else checkedSetup - index
                                        }
                                    )
                                    Text(
                                        text = step.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Text(step.summary, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = step.appActionHint,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                                FilledTonalButton(
                                    onClick = {
                                        checkedSetup = checkedSetup + index
                                        onNavigate(step.targetKey)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(step.actionLabel)
                                }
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
                            onClick = { currentTurnStep-- }
                        ) {
                            Icon(Icons.Default.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Anterior")
                        }
                        Button(
                            onClick = {
                                currentTurnStep = if (currentTurnStep < turnSteps.lastIndex) currentTurnStep + 1 else 0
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