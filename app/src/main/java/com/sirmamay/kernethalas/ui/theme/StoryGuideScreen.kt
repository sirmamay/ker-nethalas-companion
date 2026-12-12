package com.sirmamay.kernethalas.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sirmamay.kernethalas.model.ActiveEnemy
import com.sirmamay.kernethalas.model.CharacterState
import com.sirmamay.kernethalas.model.CreatureData
import com.sirmamay.kernethalas.model.ReferenceDatabase
import com.sirmamay.kernethalas.model.TableEntry
import com.sirmamay.kernethalas.ui.KerNethalasViewModel
import kotlinx.serialization.Serializable
import kotlin.random.Random

@Serializable
enum class StoryStage(val title: String) {
    START("Inicio de partida"),
    DOOR_ENTRY("1. Cruzar puerta"),
    SHAPE("2. Forma y Mapa"),
    CONTENT("3. Contenido"),
    EMPTY_ROOM("Sala vacía"),
    EVENT("Evento"),
    TRAP("Trampa"),
    ENCOUNTER_ROLL("Encuentro"),
    COMBAT_FLOW("Combate"),
    POST_COMBAT("Botín y XP"),
    END_ROOM("4. Cierre de sala"),
    CAMP_GUIDE("Campamento")
}

@Serializable
data class StoryGuideSession(
    val stage: StoryStage = StoryStage.START,
    val roomNumber: Int = 1,
    val entryApplied: Boolean = false,
    val shapeRoll: String = "",
    val descRoll: String = "",
    val contentRoll: String = "",
    val detailRoll: String = "",
    val combatTableId: String = "combat_encounters_a",
    val combatTableNote: String = "",
    val enemySummary: String = "",
    val combatRound: Int = 1,
    val hitLocRoll: String = "",
    val fumbleRoll: String = "",
    val endFightD4: String = "",
    val endFightApplied: Boolean = false,
    val spoilsRoll: String = "",
    val extraLootTableId: String = "precious_items",
    val extraLootRoll: String = "",
    val growingDarknessRoll: String = "",
    val campRoll: String = ""
)

private fun findEntry(db: ReferenceDatabase, tableId: String, roll: Int?): TableEntry? {
    if (roll == null) return null
    val table = db.tables.firstOrNull { it.id == tableId } ?: return null
    return table.entries.firstOrNull { it.matches(roll) }
}

private fun pageRefFor(db: ReferenceDatabase, tableId: String, fallback: String): String {
    val ref = db.tables.firstOrNull { it.id == tableId }?.pageRef.orEmpty().trim()
    return if (ref.isNotBlank()) "Manual $ref" else fallback
}

private fun skillValueOf(state: CharacterState, skillId: String): Int {
    return state.skills.firstOrNull { it.id == skillId }?.value ?: 0
}

private fun matchCreatureFromEntry(catalog: List<CreatureData>, entry: TableEntry?): CreatureData? {
    if (entry == null || catalog.isEmpty()) return null
    val haystack = "${entry.title} ${entry.effect}".lowercase()
    return catalog
        .sortedByDescending { it.name.length }
        .firstOrNull { c ->
            val name = c.name.trim().lowercase()
            name.length >= 3 && haystack.contains(name)
        }
}

private fun analyzeEnemyTraitHints(enemies: List<ActiveEnemy>): List<String> {
    val allTraits = enemies.flatMap { it.creature.traits }.map { it.trim() }.distinct()
    val hints = mutableListOf<String>()
    fun hasTrait(vararg keys: String) = allTraits.any { t -> keys.any { k -> t.contains(k, ignoreCase = true) } }

    if (hasTrait("Swift")) {
        hints.add("⚡ SWIFT: El enemigo actúa PRIMERO en la ronda (antes que tú). Resuelve primero su ataque.")
    }
    if (hasTrait("Flying", "Flight")) {
        hints.add("🪽 FLYING: Puede dificultar ataques cuerpo a cuerpo o cambiar alcance; revisa su ficha.")
    }
    if (hasTrait("Undead")) {
        hints.add("💀 UNDEAD: No-muerto (revisa inmunidades a veneno/miedo o debilidad a daño sagrado/fuego).")
    }
    if (hasTrait("Poison", "Venom", "Toxic")) {
        hints.add("☠ VENENO: Si el daño llega a tu Salud, comprueba si te aplica condición Poisoned.")
    }
    if (hasTrait("Ethereal", "Incorporeal")) {
        hints.add("👻 ETHEREAL: Armas mundanas pueden ver su daño reducido; magia y plata ayudan.")
    }
    if (hasTrait("Terror", "Fear", "Horrifying")) {
        hints.add("👁 TERROR: Puede exigir chequeo de Resolve/Cordura al iniciar la pelea.")
    }
    if (hasTrait("Pack", "Swarm", "Horde")) {
        hints.add("🐺 MANADA/ENJAMBRE: Varios enemigos juntos pueden ganar bonos de combate.")
    }
    return hints
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StoryGuideScreen(
    state: CharacterState,
    db: ReferenceDatabase,
    vm: KerNethalasViewModel,
    session: StoryGuideSession,
    onSessionChange: (StoryGuideSession) -> Unit,
    onJumpToTab: (String) -> Unit,
    onOpenBreather: () -> Unit,
    onOpenCreateWizard: () -> Unit,
    onOpenManualAi: () -> Unit,
    onExitGuideMode: () -> Unit,
    combatViewModel: CombatViewModel = viewModel()
) {
    val scrollState = rememberScrollState()
    var hudExpanded by remember { mutableStateOf(false) }
    var showQuickDiceDialog by remember { mutableStateOf(false) }

    var showConditionsDialog by remember { mutableStateOf(false) }
    var showBacktrackDialog by remember { mutableStateOf(false) }

    if (showQuickDiceDialog) {
        GuidedQuickDiceDialog(onDismiss = { showQuickDiceDialog = false })
    }
    if (showConditionsDialog) {
        GuidedConditionsDialog(onDismiss = { showConditionsDialog = false })
    }
    if (showBacktrackDialog) {
        GuidedBacktrackDialog(
            state = state,
            onApplyLightCost = { vm.enterNewRoom() },
            onStepDownTension = { vm.stepDownTensionDie() },
            onDismiss = { showBacktrackDialog = false }
        )
    }
    val combatState by combatViewModel.uiState.collectAsState()

    LaunchedEffect(state.level) {
        combatViewModel.setHeroLevel(state.level)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Barra superior del Modo Guía
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Modo Guía · Sala #${session.roomNumber}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = AmberToughness
                )
                Text(
                    text = session.stage.title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = { showConditionsDialog = true },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Condiciones rápidas",
                        tint = CrimsonAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = { showQuickDiceDialog = true },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Casino,
                        contentDescription = "Dados rápidos",
                        tint = AmberToughness,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onOpenManualAi,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Preguntar al Manual (IA)",
                        tint = CyanSanity,
                        modifier = Modifier.size(20.dp)
                    )
                }
                OutlinedButton(
                    onClick = onExitGuideMode,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("Completo", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        GuidedCollapsibleHud(
            state = state,
            expanded = hudExpanded,
            onToggle = { hudExpanded = !hudExpanded },
            onAdjustHealth = { vm.adjustHealth(it) },
            onAdjustToughness = { vm.adjustToughness(it) }
        )

        // Alerta de Oscuridad Creciente si se disparó
        if (state.growingDarknessAlert) {
            Card(
                colors = CardDefaults.cardColors(containerColor = CrimsonAccent.copy(alpha = 0.25f)),
                border = BorderStroke(1.dp, CrimsonAccent),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "⚠ ¡Oscuridad Creciente! (${pageRefFor(db, "growing_darkness", "p. 106-108")})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = { vm.dismissGrowingDarknessAlert() },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Descartar", modifier = Modifier.size(16.dp))
                        }
                    }
                    StoryDiceInput(
                        label = "Tira D100 físico (1–100)",
                        value = session.growingDarknessRoll,
                        max = 100,
                        onValueChange = { onSessionChange(session.copy(growingDarknessRoll = it)) }
                    )
                    val gdEntry = findEntry(db, "growing_darkness", session.growingDarknessRoll.toIntOrNull())
                    if (gdEntry != null) {
                        StoryTableResultBox(
                            entry = gdEntry,
                            onApplyAction = { vm.applyQuickAction(it) }
                        )
                        StoryResolutionAssistant(
                            entry = gdEntry,
                            state = state,
                            db = db,
                            vm = vm,
                            onNavigateStage = { nextStage, note ->
                                onSessionChange(
                                    session.copy(
                                        detailRoll = "",
                                        combatTableNote = note,
                                        stage = nextStage
                                    )
                                )
                            },
                            onOpenManualAi = onOpenManualAi
                        )
                    }
                }
            }
        }

        // Contenido principal
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (session.stage) {
                StoryStage.START -> {
                    StoryCard(
                        badge = "GUÍA PASO A PASO",
                        title = "¿Listo para explorar Ker Nethalas?",
                        pageHint = "Pensado para dados físicos"
                    ) {
                        Text(
                            text = "Este modo te lleva de la mano sala por sala: tiras tus dados físicos, anotas el número aquí y la app te dice exactamente qué ocurre y cómo jugar cada combate.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Button(
                            onClick = {
                                onSessionChange(
                                    session.copy(
                                        stage = StoryStage.DOOR_ENTRY,
                                        entryApplied = false,
                                        shapeRoll = "",
                                        descRoll = "",
                                        contentRoll = "",
                                        detailRoll = "",
                                        enemySummary = "",
                                        combatRound = 1,
                                        hitLocRoll = "",
                                        fumbleRoll = "",
                                        endFightD4 = "",
                                        endFightApplied = false,
                                        spoilsRoll = "",
                                        extraLootRoll = ""
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Explore, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Abrir una puerta (Nueva Sala)")
                        }
                        OutlinedButton(
                            onClick = { showBacktrackDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Regresar a sala explorada (Backtracking)")
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { onSessionChange(session.copy(stage = StoryStage.CAMP_GUIDE)) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Acampar")
                            }
                            FilledTonalButton(
                                onClick = onOpenBreather,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.SelfImprovement, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Respiro")
                            }
                        }
                        HorizontalDivider()
                        Text(
                            text = "¿Es tu primera vez y aún no creas personaje?",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        OutlinedButton(
                            onClick = onOpenCreateWizard,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Abrir Asistente de Creación de Personaje")
                        }
                    }
                }

                StoryStage.DOOR_ENTRY -> {
                    val lightCost = if (state.thickDarknessActive) 2 else 1
                    StoryCard(
                        badge = "PASO 1 DE 4",
                        title = "Cruzar una puerta nueva",
                        pageHint = "Regla de Luz y Éter"
                    ) {
                        Text(
                            text = "Cada vez que entras a una sala o pasillo nuevo consumes $lightCost punto(s) de Luz y recuperas todo tu Éter disponible (${state.effectiveMaxAether}).",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = state.thickDarknessActive,
                                onCheckedChange = { vm.toggleThickDarkness(it) }
                            )
                            Text(
                                text = "Oscuridad densa activa (-2 de Luz por sala)",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        GuidedDoorCheckCard(
                            state = state,
                            roomNumber = session.roomNumber,
                            onAddXp = { vm.addXp(it) },
                            onGoToTrap = { onSessionChange(session.copy(detailRoll = "", stage = StoryStage.TRAP)) },
                            onStepDownTension = { vm.stepDownTensionDie() }
                        )
                        Button(
                            onClick = {
                                if (!session.entryApplied) {
                                    vm.enterNewRoom()
                                }
                                onSessionChange(session.copy(entryApplied = true, stage = StoryStage.SHAPE))
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (session.entryApplied) "Continuar a Forma de Sala →"
                                else "Aplicar (-$lightCost Luz, +Éter) y seguir →"
                            )
                        }
                        TextButton(
                            onClick = { onSessionChange(session.copy(stage = StoryStage.SHAPE)) },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Saltar descuento (ya lo anoté)")
                        }
                    }
                }

                StoryStage.SHAPE -> {
                    val shapeNum = session.shapeRoll.toIntOrNull()?.coerceIn(1, 100)
                    val isCorridor = shapeNum != null && shapeNum <= 25
                    val descTableId = if (isCorridor) "corridor_description" else "room_description"
                    val descMax = if (isCorridor) 20 else 100
                    val descPage = pageRefFor(db, descTableId, if (isCorridor) "p. 87-88" else "p. 89-94")
                    val descEntry = findEntry(db, descTableId, session.descRoll.toIntOrNull()?.coerceIn(1, descMax))

                    StoryCard(
                        badge = "PASO 2 DE 4",
                        title = "¿Qué hay detrás de la puerta?",
                        pageHint = "Manual p. 87"
                    ) {
                        Text(
                            text = "Tira tu D100 físico para determinar la forma:\n• 1–25: Pasillo\n• 26–100: Sala\nEse número también es la Loseta que dibujas en el Mapa.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        StoryDiceInput(
                            label = "Resultado D100 físico (1–100)",
                            value = session.shapeRoll,
                            max = 100,
                            onValueChange = { onSessionChange(session.copy(shapeRoll = it, descRoll = "")) }
                        )

                        if (shapeNum != null) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = if (isCorridor) "PASILLO · Loseta #$shapeNum" else "SALA · Loseta #$shapeNum",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = if (isCorridor) {
                                            "Dibújalo en papel o abre el Mapa y coloca la Loseta #$shapeNum (Pasillos 1–25)."
                                        } else {
                                            "Dibújala en papel o abre el Mapa y coloca la Loseta #$shapeNum (Cuartos 26–100)."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = { onJumpToTab("MAP") },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Abrir Mapa (colocar Loseta #$shapeNum)")
                            }

                            if (!isCorridor || state.lairFound) {
                                HorizontalDivider()
                                state.domainEventAlert?.let { alertMsg ->
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = AmberToughness.copy(alpha = 0.22f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = alertMsg,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = AmberToughness
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                if (state.lairFound) {
                                                    FilledTonalButton(
                                                        onClick = {
                                                            vm.addXp(50)
                                                            vm.startNewDomain()
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                                    ) {
                                                        Text("Nuevo Dominio (+50 XP)", style = MaterialTheme.typography.labelSmall)
                                                    }
                                                }
                                                TextButton(onClick = { vm.dismissDomainEventAlert() }) {
                                                    Text("Entendido", style = MaterialTheme.typography.labelSmall)
                                                }
                                            }
                                        }
                                    }
                                }
                                GuidedUsageDieCard(
                                    title = if (state.lairFound) "Dado de Salida del Dominio" else "Dado de Guarida (Overseer)",
                                    die = state.domainDie,
                                    description = if (state.lairFound) {
                                        "Ya hallaste la Guarida. Tira este dado (empieza en D8) en cada sala o pasillo nuevo; al agotarse encuentras la Salida del Dominio."
                                    } else {
                                        "Se tira en cada sala nueva (empieza en D12). Al agotarse en D4 hallas la Guarida del Overseer y cambia al Dado de Salida (D8)."
                                    },
                                    onStepDown = { vm.stepDownDomainDie() }
                                )
                            }

                            var showFlavor by remember(session.roomNumber) { mutableStateOf(session.descRoll.isNotBlank()) }
                            TextButton(
                                onClick = { showFlavor = !showFlavor },
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                            ) {
                                Text(
                                    text = if (showFlavor) "Ocultar ambientación opcional" else "+ Ambientación opcional ($descPage)",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                            if (showFlavor) {
                                StoryDiceInput(
                                    label = if (isCorridor) "D20 Descripción de Pasillo" else "D100 Descripción de Sala",
                                    value = session.descRoll,
                                    max = descMax,
                                    onValueChange = { onSessionChange(session.copy(descRoll = it)) }
                                )
                                if (descEntry != null) {
                                    StoryTableResultBox(
                                        entry = descEntry,
                                        onApplyAction = { vm.applyQuickAction(it) }
                                    )
                                }
                            }

                            Button(
                                onClick = {
                                    val nextStage = if (isCorridor) StoryStage.END_ROOM else StoryStage.CONTENT
                                    onSessionChange(session.copy(stage = nextStage))
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    if (isCorridor) "Pasillo despejado → Ir al cierre"
                                    else "Siguiente: ¿Qué hay en la sala? →"
                                )
                            }
                            if (isCorridor) {
                                TextButton(
                                    onClick = { onSessionChange(session.copy(stage = StoryStage.CONTENT)) },
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text("Tirar contenido en este pasillo de todos modos")
                                }
                            }
                        }
                    }
                }

                StoryStage.CONTENT -> {
                    StoryCard(
                        badge = "PASO 3 DE 4",
                        title = "¿Qué hay dentro de la sala?",
                        pageHint = "Tirada D10 de Contenido"
                    ) {
                        Text(
                            text = "Primero revisa tu Dado de Guarida / Salida (${state.domainDie.label}): si ya se agotó, esta sala es la Guarida del Jefe (Overseer).\n\nSi aún no se agota, tira tu D10 físico:\n• 1–2: Sala vacía (puedes Rebuscar)\n• 3–5: Evento (p. 95)\n• 6–7: Trampa (p. 105)\n• 8–10: ¡Enemigos! (p. 120-121)",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        StoryDiceInput(
                            label = "Resultado D10 físico (1–10)",
                            value = session.contentRoll,
                            max = 10,
                            onValueChange = { raw ->
                                val n = raw.toIntOrNull()
                                val nextStage = when (n) {
                                    in 1..2 -> StoryStage.EMPTY_ROOM
                                    in 3..5 -> StoryStage.EVENT
                                    in 6..7 -> StoryStage.TRAP
                                    in 8..10 -> StoryStage.ENCOUNTER_ROLL
                                    else -> StoryStage.CONTENT
                                }
                                onSessionChange(
                                    session.copy(
                                        contentRoll = raw,
                                        detailRoll = "",
                                        stage = nextStage
                                    )
                                )
                            }
                        )
                        Text(
                            text = "O elige directamente el resultado:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { onSessionChange(session.copy(detailRoll = "", stage = StoryStage.EMPTY_ROOM)) },
                                modifier = Modifier.weight(1f)
                            ) { Text("Vacía") }
                            FilledTonalButton(
                                onClick = { onSessionChange(session.copy(detailRoll = "", stage = StoryStage.EVENT)) },
                                modifier = Modifier.weight(1f)
                            ) { Text("Evento") }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { onSessionChange(session.copy(detailRoll = "", stage = StoryStage.TRAP)) },
                                modifier = Modifier.weight(1f)
                            ) { Text("Trampa") }
                            Button(
                                onClick = { onSessionChange(session.copy(detailRoll = "", stage = StoryStage.ENCOUNTER_ROLL)) },
                                modifier = Modifier.weight(1f)
                            ) { Text("¡Enemigos!") }
                        }
                    }
                }

                StoryStage.EMPTY_ROOM -> {
                    val scavSkill = skillValueOf(state, "scavenging")
                    val scavEntry = findEntry(db, "scavenging", session.detailRoll.toIntOrNull()?.coerceIn(1, 20))
                    StoryCard(
                        badge = "SALA VACÍA",
                        title = "Rebuscar suministros (Scavenging)",
                        pageHint = pageRefFor(db, "scavenging", "Manual p. 103")
                    ) {
                        if (session.combatTableNote.isNotBlank()) {
                            Text(
                                text = session.combatTableNote,
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberToughness,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "Paso 1: Haz tu tirada de Rebuscar (Scavenging). Si aciertas, pasa al Paso 2 y tira 1D20.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        GuidedSkillCheckBox(
                            title = "1) Chequeo de Rebuscar (Scavenging)",
                            targetPercent = scavSkill,
                            resetKey = session.detailRoll
                        )
                        Text(
                            text = "Paso 2: Si acertaste el D100, tira 1D20 aquí:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        StoryDiceInput(
                            label = "Resultado D20 físico (1–20)",
                            value = session.detailRoll,
                            max = 20,
                            onValueChange = { onSessionChange(session.copy(detailRoll = it)) }
                        )
                        if (scavEntry != null) {
                            StoryTableResultBox(
                                entry = scavEntry,
                                onApplyAction = { vm.applyQuickAction(it) }
                            )
                        }
                        if (session.detailRoll.isNotBlank()) {
                            FilledTonalButton(
                                onClick = { onSessionChange(session.copy(detailRoll = "")) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Hacer otro intento de Rebuscar en esta sala")
                            }
                        }
                        GuidedDoorChestCard(
                            state = state,
                            defaultTitle = "¿Encontraste un Cofre cerrado?",
                            onGoToLoot = { onSessionChange(session.copy(stage = StoryStage.POST_COMBAT)) },
                            onGoToTrap = { onSessionChange(session.copy(detailRoll = "", stage = StoryStage.TRAP)) }
                        )
                        OutlinedButton(
                            onClick = {
                                onSessionChange(
                                    session.copy(
                                        detailRoll = "",
                                        combatTableNote = "Encuentro inesperado al rebuscar.",
                                        stage = StoryStage.ENCOUNTER_ROLL
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("¿El ruido atrajo enemigos? → Ir a Encuentro")
                        }
                        Button(
                            onClick = { onSessionChange(session.copy(stage = StoryStage.END_ROOM)) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Listo → Ir al Cierre de sala")
                        }
                    }
                }

                StoryStage.EVENT -> {
                    val eventEntry = findEntry(db, "events", session.detailRoll.toIntOrNull()?.coerceIn(1, 100))
                    StoryCard(
                        badge = "EVENTO",
                        title = "Resolver Evento de Sala",
                        pageHint = pageRefFor(db, "events", "Manual p. 95-102")
                    ) {
                        Text(
                            text = "Tira tu D100 físico en la tabla de Eventos y anota el resultado aquí:",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        StoryDiceInput(
                            label = "Resultado D100 físico (1–100)",
                            value = session.detailRoll,
                            max = 100,
                            onValueChange = { onSessionChange(session.copy(detailRoll = it)) }
                        )
                        if (eventEntry != null) {
                            StoryTableResultBox(
                                entry = eventEntry,
                                onApplyAction = { vm.applyQuickAction(it) }
                            )
                            StoryResolutionAssistant(
                                entry = eventEntry,
                                state = state,
                                db = db,
                                vm = vm,
                                onNavigateStage = { nextStage, note ->
                                    onSessionChange(
                                        session.copy(
                                            detailRoll = "",
                                            combatTableNote = note,
                                            stage = nextStage
                                        )
                                    )
                                },
                                onOpenManualAi = onOpenManualAi
                            )
                        }
                        FilledTonalButton(
                            onClick = {
                                onSessionChange(
                                    session.copy(
                                        detailRoll = "",
                                        combatTableNote = "Encuentro detonado por un Evento.",
                                        stage = StoryStage.ENCOUNTER_ROLL
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("¿El evento atrajo enemigos? → Resolver Encuentro")
                        }
                        Button(
                            onClick = { onSessionChange(session.copy(stage = StoryStage.END_ROOM)) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Evento resuelto → Cierre de sala")
                        }
                    }
                }

                StoryStage.TRAP -> {
                    val perc = skillValueOf(state, "perception")
                    val acro = skillValueOf(state, "acrobatics")
                    val thiev = skillValueOf(state, "thievery")
                    val trapEntry = findEntry(db, "traps", session.detailRoll.toIntOrNull()?.coerceIn(1, 10))
                    StoryCard(
                        badge = "¡TRAMPA!",
                        title = "Detectar o evitar la trampa",
                        pageHint = pageRefFor(db, "traps", "Manual p. 105")
                    ) {
                        GuidedTrapStepper(
                            state = state,
                            onAddXp = { vm.addXp(it) },
                            onStepDownTension = { vm.stepDownTensionDie() }
                        )
                        HorizontalDivider()
                        Text(
                            text = "Paso 3: Si se activó la trampa, tira 1D10 para saber qué efecto sufres:",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        StoryDiceInput(
                            label = "Resultado D10 físico (1–10)",
                            value = session.detailRoll,
                            max = 10,
                            onValueChange = { onSessionChange(session.copy(detailRoll = it)) }
                        )
                        if (trapEntry != null) {
                            StoryTableResultBox(
                                entry = trapEntry,
                                onApplyAction = { vm.applyQuickAction(it) }
                            )
                            StoryResolutionAssistant(
                                entry = trapEntry,
                                state = state,
                                db = db,
                                vm = vm,
                                onNavigateStage = { nextStage, note ->
                                    onSessionChange(
                                        session.copy(
                                            detailRoll = "",
                                            combatTableNote = note,
                                            stage = nextStage
                                        )
                                    )
                                },
                                onOpenManualAi = onOpenManualAi
                            )
                        }
                        FilledTonalButton(
                            onClick = {
                                onSessionChange(
                                    session.copy(
                                        detailRoll = "",
                                        combatTableNote = "Encuentro detonado por una Trampa.",
                                        stage = StoryStage.ENCOUNTER_ROLL
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("¿La trampa atrajo enemigos? → Resolver Encuentro")
                        }
                        Button(
                            onClick = { onSessionChange(session.copy(stage = StoryStage.END_ROOM)) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Trampa resuelta → Cierre de sala")
                        }
                    }
                }

                StoryStage.ENCOUNTER_ROLL -> {
                    val encounterEntry = findEntry(db, session.combatTableId, session.detailRoll.toIntOrNull()?.coerceIn(1, 20))
                    val autoMatchedCreature = remember(encounterEntry, combatState.catalog) {
                        matchCreatureFromEntry(combatState.catalog, encounterEntry)
                    }
                    var manualSearch by remember { mutableStateOf("") }
                    val manualMatches = remember(manualSearch, combatState.catalog) {
                        val q = manualSearch.trim()
                        if (q.length < 2) emptyList()
                        else combatState.catalog.filter {
                            it.name.contains(q, ignoreCase = true) ||
                                    it.traits.any { tr -> tr.contains(q, ignoreCase = true) }
                        }.take(5)
                    }

                    val pRef = pageRefFor(db, session.combatTableId, "Manual p. 120-121")
                    StoryCard(
                        badge = "¡ENCUENTRO!",
                        title = "¿Qué enemigo apareció?",
                        pageHint = pRef
                    ) {
                        if (session.combatTableNote.isNotBlank()) {
                            Text(
                                text = session.combatTableNote,
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberToughness,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "Elige Tabla A (p. 120) o Tabla B (p. 121) con 1D6 físico (1–3 = A, 4–6 = B) y anota tu D20. La app cargará automáticamente al monstruo del bestiario para guiarte en sus reglas.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = session.combatTableId == "combat_encounters_a",
                                onClick = { onSessionChange(session.copy(combatTableId = "combat_encounters_a")) },
                                label = { Text("Tabla A (p. 120)") },
                                modifier = Modifier.weight(1f)
                            )
                            FilterChip(
                                selected = session.combatTableId == "combat_encounters_b",
                                onClick = { onSessionChange(session.copy(combatTableId = "combat_encounters_b")) },
                                label = { Text("Tabla B (p. 121)") },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                val d6 = Random.nextInt(1, 7)
                                val chosen = if (d6 <= 3) "combat_encounters_a" else "combat_encounters_b"
                                onSessionChange(
                                    session.copy(
                                        combatTableId = chosen,
                                        combatTableNote = "D6 = $d6 → Elegida ${if (d6 <= 3) "Tabla A (p. 120)" else "Tabla B (p. 121)"}"
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Elegir Tabla A o B al azar (1D6)")
                        }

                        StoryDiceInput(
                            label = "Resultado D20 físico (1–20)",
                            value = session.detailRoll,
                            max = 20,
                            onValueChange = { onSessionChange(session.copy(detailRoll = it)) }
                        )

                        if (encounterEntry != null) {
                            StoryTableResultBox(
                                entry = encounterEntry,
                                onApplyAction = { vm.applyQuickAction(it) }
                            )
                            val enemyText = if (encounterEntry.title.isNotBlank()) {
                                "${encounterEntry.title} — ${encounterEntry.effect}"
                            } else {
                                encounterEntry.effect
                            }

                            if (autoMatchedCreature != null) {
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
                                            text = "Detectado en Bestiario: ${autoMatchedCreature.name}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Text(
                                            text = "Cant: ${autoMatchedCreature.number} · HP: ${autoMatchedCreature.scaledBaseHp(state.level)} · CS: ${autoMatchedCreature.combatSkill} · Armadura: ${autoMatchedCreature.armor}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        if (autoMatchedCreature.traits.isNotEmpty()) {
                                            Text(
                                                text = "Rasgos: ${autoMatchedCreature.traits.joinToString(", ")}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                                Button(
                                    onClick = {
                                        combatViewModel.clearEncounter()
                                        combatViewModel.addCreatureRollingNumber(autoMatchedCreature)
                                        onSessionChange(
                                            session.copy(
                                                enemySummary = autoMatchedCreature.name,
                                                combatRound = 1,
                                                hitLocRoll = "",
                                                fumbleRoll = "",
                                                stage = StoryStage.COMBAT_FLOW
                                            )
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Cargar ${autoMatchedCreature.name} y guiar batalla →")
                                }
                            } else {
                                Button(
                                    onClick = {
                                        onSessionChange(
                                            session.copy(
                                                enemySummary = enemyText,
                                                combatRound = 1,
                                                hitLocRoll = "",
                                                fumbleRoll = "",
                                                stage = StoryStage.COMBAT_FLOW
                                            )
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Empezar Combate paso a paso →")
                                }
                            }
                        }

                        HorizontalDivider()
                        Text(
                            text = "O busca cualquier enemigo del Bestiario (ej. Bladewings):",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        OutlinedTextField(
                            value = manualSearch,
                            onValueChange = { manualSearch = it },
                            label = { Text("Buscar enemigo por nombre o rasgo") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        manualMatches.forEach { creature ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = CryptVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(creature.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "Cant ${creature.number} · HP ${creature.scaledBaseHp(state.level)} · ${creature.traits.joinToString(", ").ifBlank { creature.type }}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = {
                                            combatViewModel.clearEncounter()
                                            combatViewModel.addCreatureRollingNumber(creature)
                                            onSessionChange(
                                                session.copy(
                                                    enemySummary = creature.name,
                                                    combatRound = 1,
                                                    hitLocRoll = "",
                                                    fumbleRoll = "",
                                                    stage = StoryStage.COMBAT_FLOW
                                                )
                                            )
                                        }
                                    ) {
                                        Text("Elegir")
                                    }
                                }
                            }
                        }

                        if (combatState.activeEnemies.isNotEmpty()) {
                            FilledTonalButton(
                                onClick = {
                                    onSessionChange(
                                        session.copy(
                                            combatRound = combatState.round,
                                            stage = StoryStage.COMBAT_FLOW
                                        )
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Continuar combate activo (${combatState.activeEnemies.count { it.isAlive }} vivos) →")
                            }
                        }

                        OutlinedButton(
                            onClick = { onJumpToTab("COMBAT") },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Abrir pestaña Combate (Bestiario completo)")
                        }
                    }
                }

                StoryStage.COMBAT_FLOW -> {
                    val weapon = state.gear.mainHand
                    val weaponSkillVal = weapon?.let { w ->
                        state.skills.firstOrNull { it.name.equals(w.skillName, ignoreCase = true) }?.value
                    }
                    val dodgeVal = skillValueOf(state, "dodge")
                    val percVal = skillValueOf(state, "perception")
                    val stealthVal = skillValueOf(state, "stealth")
                    val fumbleEntry = findEntry(db, "fumbles", session.fumbleRoll.toIntOrNull()?.coerceIn(1, 10))

                    val aliveEnemies = combatState.activeEnemies.filter { it.isAlive }
                    val hasSwiftEnemy = aliveEnemies.any { enemy ->
                        enemy.creature.traits.any { it.contains("Swift", ignoreCase = true) }
                    }
                    val traitHints = remember(aliveEnemies) { analyzeEnemyTraitHints(aliveEnemies) }
                    val activeRound = maxOf(session.combatRound, combatState.round)

                    StoryCard(
                        badge = "COMBATE · RONDA $activeRound",
                        title = if (hasSwiftEnemy) "Orden: ¡Enemigo primero (Swift)!" else "Orden: Tú vas primero",
                        pageHint = "Manual p. 66-76"
                    ) {
                        // Resumen de iniciativa y rasgos activos
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = if (hasSwiftEnemy) CrimsonAccent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (hasSwiftEnemy) {
                                        "⚡ INICIATIVA: Al menos un enemigo tiene SWIFT → actúa ANTES que tú cada ronda."
                                    } else {
                                        "🗡 INICIATIVA: Empiezas tú (salvo sorpresa en Ronda 1: compara Percepción $percVal% / Sigilo $stealthVal% vs Awareness enemiga)."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold
                                )
                                traitHints.forEach { hint ->
                                    Text(
                                        text = "• $hint",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }

                        // Bloque de turno del jugador
                        val playerTurnBlock: @Composable (String) -> Unit = { stepTitle ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = stepTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = AmberToughness
                                )
                                Text(
                                    text = "• Tienes 2 Acciones (atacar, moverte, usar habilidad/poción).\n• Arma: ${weapon?.let { "${it.name} (${it.damageDie} ${it.damageType}, Habilidad ${weaponSkillVal ?: "—"}%)" } ?: "Sin arma equipada (revisa Equipo)"}.\n• Tira 1D100 físico ≤ tu habilidad de arma. Si sacas dobles (11, 22, 33…), márcala para subirla.\n• Si impactas: usa el botón D20 Zona de Impacto del enemigo abajo, tira daño y resta su Armadura.",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                GuidedCombatAttackHelper(state = state, round = activeRound)
                                StoryDiceInput(
                                    label = "¿Pifia (96–100)? Tira D10 (p. 73)",
                                    value = session.fumbleRoll,
                                    max = 10,
                                    onValueChange = { onSessionChange(session.copy(fumbleRoll = it)) }
                                )
                                if (fumbleEntry != null) {
                                    StoryTableResultBox(
                                        entry = fumbleEntry,
                                        onApplyAction = { vm.applyQuickAction(it) }
                                    )
                                }
                            }
                        }

                        // Bloque de turno enemigo con tarjetas interactivas
                        val enemyTurnBlock: @Composable (String) -> Unit = { stepTitle ->
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = stepTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = CrimsonAccent
                                )
                                Text(
                                    text = "• Para cada enemigo vivo, tira 1D6 de acción abajo.\n• Cuando te ataque, puedes usar 1 Reacción tirando 1D100 de Esquivar ($dodgeVal%) o Parar${state.gear.offHandShieldName?.let { " (+${state.gear.offHandShieldParry}% con $it)" } ?: ""}.\n• El daño entra primero a Aguante y luego a Salud:",
                                    style = MaterialTheme.typography.bodySmall
                                )

                                if (combatState.activeEnemies.isEmpty()) {
                                    if (session.enemySummary.isNotBlank()) {
                                        Text(
                                            text = "Enemigo anotado: ${session.enemySummary}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onSessionChange(session.copy(stage = StoryStage.ENCOUNTER_ROLL)) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Elegir enemigo del Bestiario para controlar HP y D6 aquí")
                                    }
                                } else {
                                    combatState.activeEnemies.forEach { enemy ->
                                        GuidedEnemyCard(
                                            enemy = enemy,
                                            onAdjustHp = { delta -> combatViewModel.adjustEnemyHp(enemy.instanceId, delta) },
                                            onRollHitLoc = { combatViewModel.rollHitLocationForEnemy(enemy.instanceId) },
                                            onRollD6 = { combatViewModel.rollActionForEnemy(enemy.instanceId) }
                                        )
                                    }
                                }

                                GuidedCombatDefenseHelper(state = state, round = activeRound)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    QuickAdjustPill(
                                        label = "Aguante: ${state.toughness}",
                                        onMinus = { vm.adjustToughness(-1) },
                                        onPlus = { vm.adjustToughness(1) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    QuickAdjustPill(
                                        label = "Salud: ${state.health}",
                                        onMinus = { vm.adjustHealth(-1) },
                                        onPlus = { vm.adjustHealth(1) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        // Orden dinámico según Swift
                        if (hasSwiftEnemy) {
                            enemyTurnBlock("1) Turno Enemigo (Va primero por Swift)")
                            HorizontalDivider()
                            playerTurnBlock("2) Tu Turno (2 Acciones)")
                        } else {
                            playerTurnBlock("1) Tu Turno (2 Acciones)")
                            HorizontalDivider()
                            enemyTurnBlock("2) Turno Enemigo y tu Defensa")
                        }

                        OutlinedButton(
                            onClick = { onJumpToTab("COMBAT") },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Abrir pestaña Combate completa")
                        }

                        val allDefeated = combatState.activeEnemies.isNotEmpty() && aliveEnemies.isEmpty()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    combatViewModel.nextRound()
                                    onSessionChange(
                                        session.copy(
                                            combatRound = activeRound + 1,
                                            fumbleRoll = ""
                                        )
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Ronda ${activeRound + 1} →")
                            }
                            Button(
                                onClick = {
                                    onSessionChange(
                                        session.copy(
                                            endFightD4 = "",
                                            endFightApplied = false,
                                            spoilsRoll = "",
                                            stage = StoryStage.POST_COMBAT
                                        )
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (allDefeated) "¡Todos vencidos! →" else "¡Victoria! →")
                            }
                        }
                    }
                }

                StoryStage.POST_COMBAT -> {
                    val spoilsEntry = findEntry(db, "spoils", session.spoilsRoll.toIntOrNull()?.coerceIn(1, 6))
                    val extraMax = if (session.extraLootTableId == "resources") 10 else 20
                    val extraEntry = findEntry(db, session.extraLootTableId, session.extraLootRoll.toIntOrNull()?.coerceIn(1, extraMax))

                    StoryCard(
                        badge = "FIN DE COMBATE",
                        title = "Recuperar Aguante, XP y Botín",
                        pageHint = pageRefFor(db, "spoils", "Manual p. 196")
                    ) {
                        if (combatState.defeatedSpoils.isNotEmpty()) {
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
                                        text = "Botín propio de los enemigos derrotados:",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    combatState.defeatedSpoils.forEach { (name, spoils) ->
                                        Text("• $name: $spoils", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Nota: Si recibiste impactos durante el combate, recuerda revisar la Integridad de tu Armadura.",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberToughness
                        )
                        Text(
                            text = "1) Recupera 1D4 de Aguante (Toughness):",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        StoryDiceInput(
                            label = "Resultado D4 físico (1–4)",
                            value = session.endFightD4,
                            max = 4,
                            onValueChange = { onSessionChange(session.copy(endFightD4 = it)) }
                        )
                        val d4Val = session.endFightD4.toIntOrNull()?.coerceIn(1, 4)
                        Button(
                            enabled = d4Val != null && !session.endFightApplied,
                            onClick = {
                                if (d4Val != null) {
                                    vm.finishFight(d4Val)
                                    onSessionChange(session.copy(endFightApplied = true))
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (session.endFightApplied) "Aguante recuperado ✓"
                                else "Aplicar +${d4Val ?: "D4"} Aguante"
                            )
                        }

                        HorizontalDivider()

                        Text(
                            text = "2) Suma tu XP (Actual: ${state.xp} / 1000):",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AssistChip(onClick = { vm.addXp(10) }, label = { Text("+10 XP") })
                            AssistChip(onClick = { vm.addXp(50) }, label = { Text("+50 XP") })
                            AssistChip(onClick = { vm.addXp(200) }, label = { Text("+200 XP") })
                        }

                        HorizontalDivider()

                        Text(
                            text = "3) Botín (Spoils · ${pageRefFor(db, "spoils", "p. 196")}):",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        StoryDiceInput(
                            label = "Resultado D6 físico de Botín (1–6)",
                            value = session.spoilsRoll,
                            max = 6,
                            onValueChange = { onSessionChange(session.copy(spoilsRoll = it)) }
                        )
                        if (spoilsEntry != null) {
                            StoryTableResultBox(
                                entry = spoilsEntry,
                                onApplyAction = { vm.applyQuickAction(it) }
                            )
                        }

                        Text(
                            text = "Si el botín pide subtabla (Preciosos p. 196, Pociones p. 203, Recursos p. 204):",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = session.extraLootTableId == "precious_items",
                                onClick = { onSessionChange(session.copy(extraLootTableId = "precious_items", extraLootRoll = "")) },
                                label = { Text("Preciosos D20") }
                            )
                            FilterChip(
                                selected = session.extraLootTableId == "potions",
                                onClick = { onSessionChange(session.copy(extraLootTableId = "potions", extraLootRoll = "")) },
                                label = { Text("Pociones D20") }
                            )
                            FilterChip(
                                selected = session.extraLootTableId == "resources",
                                onClick = { onSessionChange(session.copy(extraLootTableId = "resources", extraLootRoll = "")) },
                                label = { Text("Recursos D10") }
                            )
                        }
                        StoryDiceInput(
                            label = "Tirada subtabla (1–$extraMax)",
                            value = session.extraLootRoll,
                            max = extraMax,
                            onValueChange = { onSessionChange(session.copy(extraLootRoll = it)) }
                        )
                        if (extraEntry != null) {
                            StoryTableResultBox(
                                entry = extraEntry,
                                onApplyAction = { vm.applyQuickAction(it) }
                            )
                        }

                        Button(
                            onClick = {
                                combatViewModel.clearEncounter()
                                onSessionChange(session.copy(stage = StoryStage.END_ROOM))
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Limpiar encuentro y cerrar sala →")
                        }
                    }
                }

                StoryStage.END_ROOM -> {
                    StoryCard(
                        badge = "PASO 4 DE 4",
                        title = "Cierre de sala y Dados de Tensión y Guarida",
                        pageHint = "Tensión y Dominio"
                    ) {
                        Text(
                            text = "El Dado de Tensión (empieza en D8) solo se tira cuando una regla o evento del manual te lo pida. El Dado de Guarida / Salida (D10) se tira al descubrir cada sala nueva (Paso 2).",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        GuidedUsageDieCard(
                            title = "Dado de Tensión",
                            die = state.tensionDie,
                            description = "Tíralo cuando una regla o evento lo indique. Con 1–2 baja de nivel; al agotarse dispara Oscuridad Creciente.",
                            onStepDown = { vm.stepDownTensionDie() }
                        )
                        GuidedUsageDieCard(
                            title = "Dado de Guarida / Salida",
                            die = state.domainDie,
                            description = "Tíralo al despejar salas clave. Con 1–2 baja de nivel hasta revelar la Guarida del Overseer.",
                            onStepDown = { vm.stepDownDomainDie() }
                        )

                        HorizontalDivider()

                        Button(
                            onClick = {
                                onSessionChange(
                                    StoryGuideSession(
                                        stage = StoryStage.DOOR_ENTRY,
                                        roomNumber = session.roomNumber + 1
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Abrir siguiente puerta (Sala #${session.roomNumber + 1})")
                        }

                        OutlinedButton(
                            onClick = { showBacktrackDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Regresar a sala explorada (Backtracking)")
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = onOpenBreather,
                                modifier = Modifier.weight(1f)
                            ) { Text("Tomar Respiro") }
                            FilledTonalButton(
                                onClick = { onSessionChange(session.copy(stage = StoryStage.CAMP_GUIDE)) },
                                modifier = Modifier.weight(1f)
                            ) { Text("Acampar (p. 109)") }
                        }
                    }
                }

                StoryStage.CAMP_GUIDE -> {
                    val campEntry = findEntry(db, "camp_check", session.campRoll.toIntOrNull()?.coerceIn(1, 20))
                    StoryCard(
                        badge = "CAMPAMENTO",
                        title = "Montar Campamento",
                        pageHint = pageRefFor(db, "camp_check", "Manual p. 109")
                    ) {
                        Text(
                            text = "1. Gasta 1 Ración (si no tienes, recuperas solo la mitad).\n2. Elige tus actividades (barricada, cocinar, curar, reparar o solo descansar).\n3. Tira 1D20 físico (éxito con 10+) para ver si descansas en paz o sufres un encuentro.\n4. Tira 1D4 físico para recuperar Cordura.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        StoryDiceInput(
                            label = "Tirada D20 de Campamento (1–20)",
                            value = session.campRoll,
                            max = 20,
                            onValueChange = { onSessionChange(session.copy(campRoll = it)) }
                        )
                        if (campEntry != null) {
                            StoryTableResultBox(
                                entry = campEntry,
                                onApplyAction = { vm.applyQuickAction(it) }
                            )
                            StoryResolutionAssistant(
                                entry = campEntry,
                                state = state,
                                db = db,
                                vm = vm,
                                onNavigateStage = { nextStage, note ->
                                    onSessionChange(
                                        session.copy(
                                            detailRoll = "",
                                            combatTableNote = note,
                                            stage = nextStage
                                        )
                                    )
                                },
                                onOpenManualAi = onOpenManualAi
                            )
                        }
                        GuidedCampSkillImprovementCard(
                            state = state,
                            onOpenSkillsTab = { onJumpToTab("SKILLS") }
                        )
                        Button(
                            onClick = { onJumpToTab("CAMP") },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Abrir pestaña Campamento (calcular automático)")
                        }
                        OutlinedButton(
                            onClick = { onSessionChange(session.copy(stage = StoryStage.START)) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Volver al inicio de la guía")
                        }
                    }
                }
            }


            Spacer(Modifier.height(8.dp))
        }

        if (session.stage != StoryStage.START) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(
                    onClick = {
                        val prev = when (session.stage) {
                            StoryStage.DOOR_ENTRY -> StoryStage.START
                            StoryStage.SHAPE -> StoryStage.DOOR_ENTRY
                            StoryStage.CONTENT -> StoryStage.SHAPE
                            StoryStage.EMPTY_ROOM, StoryStage.EVENT, StoryStage.TRAP, StoryStage.ENCOUNTER_ROLL -> StoryStage.CONTENT
                            StoryStage.COMBAT_FLOW -> StoryStage.ENCOUNTER_ROLL
                            StoryStage.POST_COMBAT -> StoryStage.COMBAT_FLOW
                            StoryStage.END_ROOM -> StoryStage.CONTENT
                            StoryStage.CAMP_GUIDE -> StoryStage.START
                            StoryStage.START -> StoryStage.START
                        }
                        onSessionChange(session.copy(stage = prev))
                    }
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Paso anterior")
                }
                TextButton(
                    onClick = { onSessionChange(session.copy(stage = StoryStage.START)) }
                ) {
                    Text("Menú de Guía")
                }
            }
        }
    }
}

@Composable
private fun GuidedEnemyCard(
    enemy: ActiveEnemy,
    onAdjustHp: (Int) -> Unit,
    onRollHitLoc: () -> Unit,
    onRollD6: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (enemy.isAlive) CryptVariant else CryptVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, if (enemy.isAlive) CrimsonAccent.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (enemy.isAlive) enemy.label else "${enemy.label} (Derrotado)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "CS ${enemy.creature.combatSkill} · Armadura ${enemy.creature.armor} · ${enemy.creature.hitLocation}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Text(
                    text = "${enemy.currentHp}/${enemy.maxHp} HP",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (enemy.isAlive) CrimsonAccent else MaterialTheme.colorScheme.secondary
                )
            }

            if (enemy.creature.traits.isNotEmpty()) {
                Text(
                    text = "Rasgos: ${enemy.creature.traits.joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberToughness
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = { onAdjustHp(-5) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("-5 HP") }
                OutlinedButton(
                    onClick = { onAdjustHp(-1) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("-1 HP") }
                OutlinedButton(
                    onClick = { onAdjustHp(1) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    modifier = Modifier.weight(1f)
                ) { Text("+1 HP") }
            }

            if (enemy.isAlive) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilledTonalButton(
                        onClick = onRollHitLoc,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text("Zona D20", style = MaterialTheme.typography.labelMedium) }
                    Button(
                        onClick = onRollD6,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f)
                    ) { Text("Acción D6", style = MaterialTheme.typography.labelMedium) }
                }
            }

            enemy.lastHitLocation?.let { hit ->
                val crit = if (hit.isWeakSpot) " · ¡CRÍTICO (Punto Débil)!" else ""
                Text(
                    text = "🎯 Impacto [D20=${hit.dieRoll}]: ${hit.bodyPart}$crit (resta Armadura ${enemy.creature.armor})",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanSanity,
                    fontWeight = FontWeight.SemiBold
                )
            }

            enemy.lastRoll?.let { rolled ->
                val act = rolled.action
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text(
                            text = if (act != null) {
                                "🎲 D6=${rolled.dieRoll} → ${act.name} (${act.kind.ifBlank { "Acción" }})"
                            } else {
                                "🎲 D6=${rolled.dieRoll} → Ataque base (CS ${enemy.creature.combatSkill})"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (act != null && act.description.isNotBlank()) {
                            Text(
                                text = act.description,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
        Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun StoryCard(
    badge: String,
    title: String,
    pageHint: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = CryptSurface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = CrimsonAccent.copy(alpha = 0.2f),
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = CrimsonAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = pageHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberToughness,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            content()
        }
    }
}

@Composable
private fun StoryDiceInput(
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
            onValueChange = { raw -> onValueChange(raw.filter { it.isDigit() }.take(3)) },
            label = { Text(label, maxLines = 1) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            trailingIcon = {
                if (value.isNotEmpty()) {
                    IconButton(onClick = { onValueChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            },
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
private fun StoryTableResultBox(
    entry: TableEntry,
    onApplyAction: (String) -> Unit
) {
    var applied by remember(entry) { mutableStateOf(false) }

    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(color = CrimsonAccent, shape = MaterialTheme.shapes.small) {
                    Text(
                        text = entry.rangeLabel,
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (entry.title.isNotBlank()) {
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
            Text(
                text = entry.effect,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            entry.quickAction?.let { action ->
                val label = when (action) {
                    "XP_10" -> "+10 XP"
                    "XP_20" -> "+20 XP"
                    "THICK_DARKNESS" -> "Oscuridad Densa (-2 Luz/Sala)"
                    "ADD_POISONED" -> "+ Envenenado"
                    else -> "Aplicar efecto"
                }
                Button(
                    enabled = !applied,
                    onClick = {
                        onApplyAction(action)
                        applied = true
                    }
                ) {
                    Icon(
                        imageVector = if (applied) Icons.Default.Check else Icons.Default.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(if (applied) "Aplicado ✓" else "Aplicar: $label")
                }
            }
        }
    }
}

@Composable
private fun QuickAdjustPill(
    label: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = CryptVariant,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onMinus, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
            }
            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            IconButton(onClick = onPlus, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            }
        }
    }
}