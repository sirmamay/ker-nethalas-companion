package com.sirmamay.kernethalasv2.ui
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material3.Surface
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sirmamay.kernethalasv2.engine.CombatEngine
import com.sirmamay.kernethalasv2.engine.RuleSearchResult
import com.sirmamay.kernethalasv2.model.*
import com.sirmamay.kernethalasv2.data.ConditionCatalog

private val DarkTabletopColors = darkColorScheme(
    primary = Color(0xFFD9A441),
    onPrimary = Color(0xFF1A140A),
    primaryContainer = Color(0xFF473413),
    onPrimaryContainer = Color(0xFFFFE2AA),
    secondary = Color(0xFFB85D5D),
    background = Color(0xFF121316),
    surface = Color(0xFF1A1C20),
    surfaceVariant = Color(0xFF24272D)
)

@Composable
fun KerGuideTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DarkTabletopColors, content = content)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuidedCombatScreen(vm: GuidedCombatViewModel) {
    val ui by vm.uiState.collectAsState()

    var showSearchSheet by remember { mutableStateOf(false) }
    var showEncounterPicker by remember { mutableStateOf(false) }
    var showHouseRulesDialog by remember { mutableStateOf(false) }
    var showEditPlayerDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Ker Nethalas · Guía", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = ui.combat?.let { "Ronda ${it.round} · ${it.phase.name}" }
                                ?: "Exploración · Sala #${ui.exploration.roomNumber}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                actions = {
                    if (ui.combat?.canUndo == true) {
                        TextButton(
                            onClick = { vm.undo() },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Deshacer", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                    IconButton(onClick = {
                        vm.selectRuleDetail(null)
                        showSearchSheet = true
                    }) {
                        Icon(Icons.Default.Search, contentDescription = "Buscar regla")
                    }
                    IconButton(onClick = { showHouseRulesDialog = true }) {
                        Icon(Icons.Default.Settings, contentDescription = "Reglas de mesa")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (ui.isLoading) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        ui.loadError?.let { err ->
            Box(Modifier.fillMaxSize().padding(innerPadding).padding(16.dp), contentAlignment = Alignment.Center) {
                Text(err, color = MaterialTheme.colorScheme.error)
            }
            return@Scaffold
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            val isWide = maxWidth >= 600.dp

            val consolidadoBlock: @Composable () -> Unit = {
                ConsolidadoCard(
                    player = ui.player,
                    combat = ui.combat,
                    onEditClick = { showEditPlayerDialog = true },
                    onSpendReroll = { vm.spendZealotReroll() }
                )
            }

            val feedBlock: @Composable (Modifier) -> Unit = { mod ->
                CombatFeedList(
                    combat = ui.combat,
                    exploration = ui.exploration,
                    modifier = mod
                )
            }

            val actionBlock: @Composable (Modifier) -> Unit = { mod ->
                Column(
                    modifier = mod.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ContextualRuleChipsRow(
                        chips = ui.contextualChips,
                        onChipClick = { chip ->
                            vm.selectRuleDetail(chip)
                            showSearchSheet = true
                        }
                    )
                    if (ui.combat == null) {
                        ExplorationCard(
                            player = ui.player,
                            exploration = ui.exploration,
                            onRollTension = { roll -> vm.rollTensionDie(roll) },
                            onEnterRoom = { tileName, tileFile -> vm.enterExplorationRoom(tileName = tileName, tileFile = tileFile, lightCost = 1) },
                            onTriggerPending = { creatureId, count ->
                                vm.triggerCombatFromExploration(creatureId, count)
                            },
                            onOpenPicker = { showEncounterPicker = true }
                        )
                    } else {
                        ActiveStepActionCard(
                            combat = ui.combat!!,
                            vm = vm,
                            onNewEncounter = { showEncounterPicker = true }
                        )
                    }
                }
            }

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        consolidadoBlock()
                        feedBlock(Modifier.weight(1f).fillMaxWidth())
                    }
                    actionBlock(Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    consolidadoBlock()
                    feedBlock(Modifier.weight(1f).fillMaxWidth())
                    actionBlock(Modifier.heightIn(max = 380.dp).fillMaxWidth())
                }
            }
        }
    }

    if (showSearchSheet) {
        RuleSearchBottomSheet(
            query = ui.searchQuery,
            results = ui.searchResults,
            selectedDetail = ui.selectedRuleDetail,
            contextualChips = ui.contextualChips,
            onQueryChange = vm::updateSearchQuery,
            onSelectDetail = vm::selectRuleDetail,
            findTable = vm::findTable,
            getManualPageText = vm::getManualPageText,
            onDismiss = { showSearchSheet = false }
        )
    }

    if (showEncounterPicker) {
        EncounterPickerDialog(
            bestiary = ui.bestiary,
            onStart = { creature, count ->
                vm.startEncounter(creature, count)
                showEncounterPicker = false
            },
            onDismiss = { showEncounterPicker = false }
        )
    }

    if (showHouseRulesDialog) {
        HouseRulesDialog(
            current = ui.houseRules,
            onSave = {
                vm.updateHouseRules(it)
                showHouseRulesDialog = false
            },
            onDismiss = { showHouseRulesDialog = false }
        )
    }

    if (showEditPlayerDialog) {
        QuickEditPlayerDialog(
            player = ui.player,
            onToggleSlot = { idx -> vm.toggleDamageSlot(idx) },
            onToggleCondition = { cond -> vm.toggleCondition(cond) },
            conditionSuggestions = ui.conditionSuggestions,
            onSave = { note, transform ->
                vm.patchPlayer(note, transform)
                showEditPlayerDialog = false
            },
            onDismiss = { showEditPlayerDialog = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExplorationCard(
    player: CharacterState,
    exploration: ExplorationState,
    onRollTension: (Int) -> Unit,
    onEnterRoom: (String, String?) -> Unit,
    onTriggerPending: (String, Int) -> Unit,
    onOpenPicker: () -> Unit
) {
    var tensionRoll by remember(exploration.roomNumber, exploration.tensionSteps) { mutableStateOf<Int?>(null) }
    var tileInput by remember(exploration.currentTileName) { mutableStateOf(exploration.currentTileName) }
    val dieSides = exploration.tensionDie.label.removePrefix("D").toIntOrNull() ?: 8

    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Exploración · Prof. ${exploration.depth}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                StatPill("Luz", "${player.lightsource}", Color(0xFFD9A441))
            }

            Text(
                "Sala #${exploration.roomNumber} · ${exploration.currentTileName} · Fase: ${exploration.phase.name}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
                
                val tileCtx = androidx.compose.ui.platform.LocalContext.current
                var showTilePicker by remember { mutableStateOf(false) }
                val tileCatalog = remember { loadTilesFromAssets(tileCtx) }
                var selectedTileFile by remember(tileCatalog) {
                    mutableStateOf(
                        tileCatalog.firstOrNull { it.label.equals(tileInput, ignoreCase = true) }?.file
                    )
                }



                if (exploration.recentTileFiles.isNotEmpty()) {
                    Text(
                        "Historial reciente",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    androidx.compose.foundation.lazy.LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(exploration.recentTileFiles.size) { index ->
                            val histPath = exploration.recentTileFiles[index]
                            val thumb = rememberCachedTileBitmap(histPath, sampleSize = 4)
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                tonalElevation = 1.dp,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clickable { selectedTileFile = histPath }
                            ) {
                                if (thumb != null) {
                                    Image(
                                        bitmap = thumb,
                                        contentDescription = histPath,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }
                }
                LaunchedEffect(exploration.currentTileFile) {
                    if (exploration.currentTileFile != null) {
                        selectedTileFile = exploration.currentTileFile
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    selectedTileFile?.let { assetPath ->
                        androidx.compose.runtime.key(assetPath) {
                        val previewThumb = rememberCachedTileBitmap(assetPath, sampleSize = 4)
                        previewThumb?.let { bmp ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.size(56.dp)
                            ) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = tileInput,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        }
                    }
            OutlinedTextField(
                value = tileInput,
                onValueChange = { tileInput = it },
                label = { Text("Tile / Sala actual") }
,
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
                }
                OutlinedButton(
                    onClick = { showTilePicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Elegir loseta (${tileCatalog.size})") }
                if (showTilePicker) {
                    TilePickerDialog(
                        tiles = tileCatalog,
                        currentName = tileInput,
                        onSelect = { chosen ->
                            tileInput = chosen.label.ifBlank { "Tile #${chosen.roll}" }
                            selectedTileFile = chosen.file
                            showTilePicker = false
                        },
                        onDismiss = { showTilePicker = false }
                    )
                }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onEnterRoom(tileInput.ifBlank { "Sala sin nombre" }, selectedTileFile) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Entrar (-1 Luz)")
                }
                Button(
                    onClick = onOpenPicker,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Combate")
                }
            }

            HorizontalDivider()

            QuickDieChipRow(
                label = "Tension Die (${exploration.tensionDie.label}, pasos: ${exploration.tensionSteps})",
                sides = dieSides,
                selectedValue = tensionRoll,
                onSelect = { r ->
                    tensionRoll = r
                    onRollTension(r)
                }
            )

            val pendingId = exploration.pendingEncounterCreatureId
            if (exploration.phase == ExplorationPhase.ENCOUNTER_TRIGGERED && pendingId != null) {
                Button(
                    onClick = { onTriggerPending(pendingId, exploration.pendingEncounterCount) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Detonar encuentro pendiente ( · ${exploration.pendingEncounterCount})")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConsolidadoCard(
    player: CharacterState,
    combat: CombatState?,
    onEditClick: () -> Unit,
    onSpendReroll: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth().clickable { onEditClick() }
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${player.name} · Nv ${player.level} · ${player.xp} XP",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (combat != null && player.rerollsRemaining > 0) {
                        TextButton(
                            onClick = onSpendReroll,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                        ) {
                            Text("Re-roll (${player.rerollsRemaining})", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    Icon(Icons.Default.Edit, contentDescription = "Editar", modifier = Modifier.size(16.dp))
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                StatPill("HP", "${player.health}/${player.maxHealth}", Color(0xFFC94A4A))
                StatPill("Tough", "${player.toughness}/${player.maxToughness}", Color(0xFFD9A441))
                StatPill("Aether", "${player.aether}/${player.effectiveMaxAether}", Color(0xFF4F8CC9))
                StatPill("Sanity", "${player.sanity}/${player.maxSanity}", Color(0xFF9C6ADE))
                StatPill("MR", "${player.magicResistance}", Color(0xFF5FA88E))
                StatPill("Perc", "${player.skillValue("perception")}", Color(0xFF8C96A6))
                StatPill("Filo", "${player.skillValue(player.mainWeapon.skillId)}", Color(0xFF8C96A6))
            }

            val buffs = buildList {
                if (combat != null && combat.playerNextDefenseBonus != 0) {
                    val sign = if (combat.playerNextDefenseBonus > 0) "+" else ""
                    add("$sign${combat.playerNextDefenseBonus} Def")
                }
                if (combat != null && combat.playerNextAttackBonus > 0) add("+${combat.playerNextAttackBonus} Atq")
                if (combat != null && combat.playerNextAttackAdvantage) add("Ventaja Atq")
                if (combat != null && combat.playerNextAttackExtraD10) add("+1D10 Atq")
                if (combat != null && combat.playerReactionsThisRound > 0) add("Reac usadas: ${combat.playerReactionsThisRound}")
                if (player.domainInfluenceName.isNotBlank()) add("Dominio: ${player.domainInfluenceName}")
            }

            if (player.activeConditions.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    player.activeConditions.forEach { cond ->
                        StatPill("Estado", cond, Color(0xFFE06C75))
                    }
                }
            }
            if (buffs.isNotEmpty()) {
                Text(buffs.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }

            if (combat != null && combat.enemies.isNotEmpty()) {
                HorizontalDivider()
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    combat.enemies.forEach { e ->
                        val color = if (e.isAlive) Color(0xFFD46A6A) else Color(0xFF666A73)
                        StatPill(
                            label = e.label,
                            value = if (e.isAlive) "${e.currentHp}/${e.maxHp} HP" else "KO",
                            color = color
                        )
                    }
                }
            }

            if (player.personalGoals.isNotEmpty()) {
                Text(
                    player.personalGoals.joinToString(" | ") { "${it.name}: ${it.current}/${it.target}" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun StatPill(label: String, value: String, color: Color) {
    Surface(color = color.copy(alpha = 0.18f), shape = MaterialTheme.shapes.small) {
        Text(
            text = "$label $value",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun ContextualRuleChipsRow(
    chips: List<RuleSearchResult>,
    onChipClick: (RuleSearchResult) -> Unit
) {
    if (chips.isEmpty()) return
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        items(chips.take(6), key = { it.id }) { chip ->
            AssistChip(
                onClick = { onChipClick(chip) },
                leadingIcon = { Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(14.dp)) },
                label = {
                    val pageTag = chip.pages.firstOrNull()?.let { " · p.$it" }.orEmpty()
                    Text(
                        "${chip.title.substringBefore("(").trim()}$pageTag",
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                }
            )
        }
    }
}

@Composable
private fun CombatFeedList(combat: CombatState?, exploration: ExplorationState, modifier: Modifier) {
    val listState = rememberLazyListState()
    val entries = combat?.log ?: exploration.log

    LaunchedEffect(entries.size) {
        if (entries.isNotEmpty()) listState.animateScrollToItem(entries.lastIndex)
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
    ) {
        if (entries.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                Text(
                    "El historial con f · rmulas transparentes aparecer · aqu · turno a turno.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(entries) { item ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "R${item.round} · ${item.summary}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (item.formula.isNotBlank()) {
                            Text(
                                item.formula,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                }
            }
        }
    }
}

@Composable
private fun ActiveStepActionCard(
    combat: CombatState,
    vm: GuidedCombatViewModel,
    onNewEncounter: () -> Unit
) {
    val stepsHint = CombatEngine.checklistForPhase(combat)
    if (stepsHint.isNotEmpty()) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Qu · checar ahora", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                stepsHint.forEach { hint ->
                    Text(" · $hint", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (combat.phase) {
                CombatPhase.INITIATIVE -> InitiativeStep(combat, vm)
                CombatPhase.PLAYER_TURN, CombatPhase.PLAYER_ATTACK_CHECK -> PlayerTurnStep(combat, vm)
                CombatPhase.ENEMY_ACTION_ROLL -> EnemyActionRollStep(combat, vm)
                CombatPhase.ENEMY_ATTACK_CHECK -> EnemyAttackCheckStep(combat, vm)
                CombatPhase.DEFENSIVE_MOVE -> DefensiveMoveStep(combat, vm)
                CombatPhase.DAMAGE_RESOLUTION -> DamageResolutionStep(combat, vm)
                CombatPhase.ON_DEATH_HOOK -> UnstableDeathStep(combat, vm)
                CombatPhase.VICTORY -> VictoryStep(combat, vm, onNewEncounter)
                CombatPhase.DEFEAT -> DefeatStep(vm, onNewEncounter)
            }
        }
    }
}

@Composable
private fun InitiativeStep(combat: CombatState, vm: GuidedCombatViewModel) {
    var playerRoll by remember(combat.round) { mutableStateOf("") }
    var enemyRoll by remember(combat.round) { mutableStateOf("") }
    val maxAware = combat.aliveEnemies.maxOfOrNull { it.creature.awareness } ?: 40

    Text("Paso 1 · Iniciativa (p. 66)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    Text(
        "Tira Percepci · n (${combat.player.skillValue("perception")}) vs Awareness enemiga ($maxAware).",
        style = MaterialTheme.typography.bodySmall
    )
    QuickNumberDieField("Tu D100 (Percepci · n)", 100, playerRoll, { playerRoll = it })
    QuickNumberDieField("D100 Enemigo (Awareness)", 100, enemyRoll, { enemyRoll = it })
    Button(
        onClick = {
            val p = playerRoll.toIntOrNull() ?: return@Button
            val e = enemyRoll.toIntOrNull() ?: return@Button
            vm.updateCombat { CombatEngine.resolveInitiative(it, p, e) }
        },
        enabled = playerRoll.toIntOrNull() != null && enemyRoll.toIntOrNull() != null,
        modifier = Modifier.fillMaxWidth()
    ) { Text("Resolver Iniciativa") }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlayerTurnStep(combat: CombatState, vm: GuidedCombatViewModel) {
    val alive = combat.aliveEnemies
    var selectedTargetId by remember(combat.round, alive.size) { mutableStateOf(alive.firstOrNull()?.instanceId.orEmpty()) }
    var isEvasive by remember(combat.round) { mutableStateOf(false) }
    var playerRoll by remember(combat.round) { mutableStateOf("") }
    var enemyRoll by remember(combat.round) { mutableStateOf("") }

    val w = combat.player.mainWeapon
    val targetSkill = combat.player.skillValue(w.skillId) + w.speed + 10 + combat.playerNextAttackBonus

    Text("Tu turno · Ronda ${combat.round}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    if (alive.size > 1) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            alive.forEach { e ->
                FilterChip(
                    selected = selectedTargetId == e.instanceId,
                    onClick = { selectedTargetId = e.instanceId },
                    label = { Text("${e.label} (${e.currentHp}/${e.maxHp})") }
                )
            }
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = isEvasive,
            onClick = { isEvasive = !isEvasive },
            label = { Text("Evasive Strike (+20 sig. defensa)") }
        )
    }
    Text("Ataque con ${w.name}: objetivo = $targetSkill", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
    QuickNumberDieField("Tu D100 de ataque", 100, playerRoll, { playerRoll = it })
    QuickNumberDieField("D100 defensa enemiga", 100, enemyRoll, { enemyRoll = it })
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = { vm.updateCombat { CombatEngine.endPlayerTurnWithoutAttack(it, "Acci · n no ofensiva / pasar turno") } },
            modifier = Modifier.weight(1f)
        ) { Text("Otra acci · n") }
        Button(
            onClick = {
                val p = playerRoll.toIntOrNull() ?: return@Button
                val e = enemyRoll.toIntOrNull() ?: return@Button
                vm.updateCombat { CombatEngine.resolvePlayerAttackCheck(it, selectedTargetId, p, e, isEvasiveStrike = isEvasive) }
            },
            enabled = selectedTargetId.isNotBlank() && playerRoll.toIntOrNull() != null && enemyRoll.toIntOrNull() != null,
            modifier = Modifier.weight(1f)
        ) { Text("Resolver Ataque") }
    }
}

@Composable
private fun EnemyActionRollStep(combat: CombatState, vm: GuidedCombatViewModel) {
    val active = combat.enemies.firstOrNull { it.instanceId == combat.pending.enemyId && it.isAlive }
        ?: CombatEngine.nextUnactedEnemy(combat)
        ?: return
    var d6 by remember(combat.round, active.instanceId) { mutableStateOf<Int?>(null) }

    Text("Turno de ${active.label} · Acci · n D6", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    QuickDieChipRow("Tira 1D6 f · sico para ${active.label}", sides = 6, selectedValue = d6, onSelect = { d6 = it })

    d6?.let { roll ->
        val preview = active.creature.actions.firstOrNull { roll in it.min..it.max }
        if (preview != null) {
            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small) {
                Column(Modifier.padding(8.dp)) {
                    Text("${preview.name} (${preview.kind})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    Text(preview.description, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }

    Button(
        onClick = { d6?.let { roll -> vm.updateCombat { CombatEngine.resolveEnemyActionRoll(it, active.instanceId, roll) } } },
        enabled = d6 != null,
        modifier = Modifier.fillMaxWidth()
    ) { Text("Confirmar Acci · n") }
}

@Composable
private fun EnemyAttackCheckStep(combat: CombatState, vm: GuidedCombatViewModel) {
    val enemy = combat.enemies.firstOrNull { it.instanceId == combat.pending.enemyId } ?: return
    val action = enemy.rolledAction
    val isPhysical = action == null || action.kind.equals("Physical", ignoreCase = true)

    var enemyRoll by remember(combat.round, enemy.instanceId, combat.playerReactionsThisRound) { mutableStateOf("") }
    var playerRoll by remember(combat.round, enemy.instanceId, combat.playerReactionsThisRound) { mutableStateOf("") }
    var useDodge by remember(combat.round, enemy.instanceId) { mutableStateOf(enemy.creature.isSavage) }
    var hasMoreAttacks by remember(combat.round, enemy.instanceId) { mutableStateOf(false) }
    var specialDmg by remember(combat.round, enemy.instanceId) { mutableStateOf("0") }

    Text("${enemy.label}: ${action?.name ?: "Ataque"}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    if (!action?.description.isNullOrBlank()) {
        Text(action!!.description, style = MaterialTheme.typography.bodySmall)
    }

    if (isPhysical) {
        val reactPenalty = combat.playerReactionsThisRound * -20
        val defVal = (if (useDodge) combat.player.skillValue("dodge")
        else combat.player.skillValue(combat.player.mainWeapon.skillId) + combat.player.offHandShieldParry) +
                reactPenalty + combat.playerNextDefenseBonus
        Text(
            "CS enemigo: ${enemy.creature.combatSkill + 10} vs Tu defensa: ${defVal.coerceAtLeast(0)} (Reac #${combat.playerReactionsThisRound + 1})",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!enemy.creature.isSavage) {
                FilterChip(selected = !useDodge, onClick = { useDodge = false }, label = { Text("Parar") })
            }
            FilterChip(selected = useDodge, onClick = { useDodge = true }, label = { Text("Esquivar") })
            FilterChip(
                selected = hasMoreAttacks,
                onClick = { hasMoreAttacks = !hasMoreAttacks },
                label = { Text("+1 ataque tras este") }
            )
        }
        QuickNumberDieField("D100 Enemigo", 100, enemyRoll, { enemyRoll = it })
        QuickNumberDieField("Tu D100 Defensivo", 100, playerRoll, { playerRoll = it })
        Button(
            onClick = {
                val e = enemyRoll.toIntOrNull() ?: return@Button
                val p = playerRoll.toIntOrNull() ?: return@Button
                vm.updateCombat {
                    CombatEngine.resolveEnemyAttackCheck(it, enemy.instanceId, e, p, useDodge = useDodge, markEnemyDoneOnMiss = !hasMoreAttacks)
                }
            },
            enabled = enemyRoll.toIntOrNull() != null && playerRoll.toIntOrNull() != null,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Resolver Enfrentado") }
    } else {
        Text(
            "Acci · n ${action?.kind} (p. 68): no usa enfrentado CS. Resuelve salvaci · n (MR ${combat.player.magicResistance} / Dodge ${combat.player.skillValue("dodge")}) e indica da · o final si aplica:",
            style = MaterialTheme.typography.bodySmall
        )
        QuickNumberDieField("Da · o neto recibido (0 si resistes/buff)", 30, specialDmg, { specialDmg = it })
        Button(
            onClick = {
                val dmg = specialDmg.toIntOrNull() ?: 0
                vm.updateCombat {
                    CombatEngine.resolveEnemyNonAttackAction(it, enemy.instanceId, dmg, action?.name ?: "Especial", markEnemyDone = !hasMoreAttacks)
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Aplicar y Continuar") }
    }
}

@Composable
private fun defensiveMovePreview(roll: Int, forPlayer: Boolean): String = when (roll) {
    1 -> if (forPlayer) "+10 a tu pr · ximo ataque." else "+10 al pr · ximo ataque del enemigo."
    2 -> if (forPlayer) "-1 Armor en zona aleatoria del enemigo." else "-1 Armor en una zona tuya al azar."
    3 -> if (forPlayer) "Enemigo sufre Bleeding (1)." else "Sufres Bleeding (1) (p. 76)."
    4 -> if (forPlayer) "Te recuperas de condici · n o +10 pr · ximo ataque." else "Se recupera o +10 a su pr · ximo ataque."
    5 -> if (forPlayer) "Enemigo sufre 1D4 directo (ignora armadura)." else "Sufres 1D4 directo (ignora armadura)."
    6 -> if (forPlayer) "Tu pr · ximo ataque suma +1D10." else "Su pr · ximo ataque suma +1D10."
    7 -> if (forPlayer) "Ventaja en tu pr · ximo ataque." else "Enemigo gana Ventaja en su pr · ximo ataque."
    8 -> if (forPlayer) "-20 a la pr · xima defensa del enemigo." else "-20 a tu pr · xima defensa."
    9 -> if (forPlayer) "Recuperas +2 Toughness." else "Enemigo recupera +2 Health."
    10 -> if (forPlayer) "Ignoras -30 al apuntar en tu pr · ximo ataque." else "Pr · ximo ataque apunta a tu Punto D · bil (Cabeza)."
    else -> ""
}

@Composable
private fun DefensiveMoveStep(combat: CombatState, vm: GuidedCombatViewModel) {
    var d10 by remember(combat.round, combat.pending) { mutableStateOf<Int?>(null) }
    var zoneD20 by remember(combat.round, combat.pending) { mutableStateOf("10") }
    var counterD4 by remember(combat.round, combat.pending) { mutableStateOf<Int?>(null) }
    var hasMoreEnemyAttacks by remember(combat.round, combat.pending) { mutableStateOf(false) }

    val forPlayer = combat.pending.defenderWonForPlayer
    val who = if (forPlayer) "TUYO (ganaste la defensa)" else "DEL ENEMIGO"
    Text("D10 Defensive Move · $who (p. 67)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    QuickDieChipRow("Tira 1D10 f · sico", sides = 10, selectedValue = d10, onSelect = { d10 = it })

    d10?.let { roll ->
        Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
            Text(defensiveMovePreview(roll, forPlayer), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(8.dp))
        }
    }

    if (d10 == 2) {
        QuickNumberDieField("D20 zona de armadura reducida", 20, zoneD20, { zoneD20 = it })
    }
    if (d10 == 5) {
        QuickDieChipRow("Contraataque 1D4 directo", sides = 4, selectedValue = counterD4, onSelect = { counterD4 = it })
    }
    if (!combat.pending.attackerIsPlayer) {
        FilterChip(
            selected = hasMoreEnemyAttacks,
            onClick = { hasMoreEnemyAttacks = !hasMoreEnemyAttacks },
            label = { Text("El enemigo a · n tiene otro ataque este turno") }
        )
    }

    Button(
        onClick = {
            val roll = d10 ?: return@Button
            vm.updateCombat {
                CombatEngine.applyDefensiveMove(
                    it,
                    d10Roll = roll,
                    randomZoneRoll = zoneD20.toIntOrNull() ?: 10,
                    counterD4Roll = counterD4 ?: 1,
                    markEnemyDone = !hasMoreEnemyAttacks
                )
            }
        },
        enabled = d10 != null && (d10 != 5 || counterD4 != null),
        modifier = Modifier.fillMaxWidth()
    ) { Text("Aplicar Defensive Move") }
}

@Composable
private fun DamageResolutionStep(combat: CombatState, vm: GuidedCombatViewModel) {
    var d20Zone by remember(combat.round, combat.pending) { mutableStateOf("") }

    if (combat.pending.attackerIsPlayer) {
        val slots = remember(combat.round, combat.pending) {
            CombatEngine.requiredPlayerDamageSlots(combat, isCritical = combat.pending.isCriticalHit)
        }
        val rolls = remember(slots) { mutableStateMapOf<Int, Int>() }

        Text(
            "Da · o al enemigo" + if (combat.pending.isCriticalHit) " ( · CR · TICO · 2 dados!)" else "",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )
        QuickNumberDieField("D20 Zona de Impacto (p. 69)", 20, d20Zone, { d20Zone = it })

        slots.forEachIndexed { idx, slot ->
            QuickDieChipRow(
                label = "${slot.label} (D${slot.dieSides} ${slot.damageType})",
                sides = slot.dieSides,
                selectedValue = rolls[idx],
                onSelect = { rolls[idx] = it }
            )
        }

        val allFilled = d20Zone.toIntOrNull() != null && slots.indices.all { rolls[idxOrNull(it)] != null }
        Button(
            onClick = {
                val locRoll = d20Zone.toIntOrNull() ?: return@Button
                val inputs = slots.mapIndexed { idx, s ->
                    DamageDieInput(s.label, s.dieSides, rolls[idx] ?: 1, s.damageType, s.isMagicSource)
                }
                vm.updateCombat { CombatEngine.applyPlayerDamage(it, locRoll, inputs) }
            },
            enabled = allFilled,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Calcular y Aplicar Da · o") }
    } else {
        var dieSides by remember(combat.round, combat.pending) { mutableIntStateOf(8) }
        var enemyDmgRoll by remember(combat.round, combat.pending) { mutableStateOf<Int?>(null) }
        var dmgType by remember(combat.round, combat.pending) { mutableStateOf("Slashing") }
        var hasMoreEnemyAttacks by remember(combat.round, combat.pending) { mutableStateOf(false) }

        Text("Da · o recibido por ${combat.player.name}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        QuickNumberDieField("D20 Zona impactada en ti (Cabeza 19-20 = Armor 0)", 20, d20Zone, { d20Zone = it })

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(4, 6, 8, 10).forEach { s ->
                FilterChip(
                    selected = dieSides == s,
                    onClick = { dieSides = s; enemyDmgRoll = null },
                    label = { Text("D$s") }
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Slashing", "Piercing", "Bludgeoning").forEach { t ->
                FilterChip(selected = dmgType == t, onClick = { dmgType = t }, label = { Text(t.take(6)) })
            }
        }
        QuickDieChipRow("Resultado del dado enemigo (D$dieSides $dmgType)", sides = dieSides, selectedValue = enemyDmgRoll, onSelect = { enemyDmgRoll = it })
        FilterChip(
            selected = hasMoreEnemyAttacks,
            onClick = { hasMoreEnemyAttacks = !hasMoreEnemyAttacks },
            label = { Text("El enemigo a · n tiene otro ataque este turno") }
        )

        Button(
            onClick = {
                val locRoll = d20Zone.toIntOrNull() ?: return@Button
                val r = enemyDmgRoll ?: return@Button
                val inputs = listOf(DamageDieInput("Ataque", dieSides, r, dmgType))
                vm.updateCombat { CombatEngine.applyEnemyDamageToPlayer(it, locRoll, inputs, markEnemyDone = !hasMoreEnemyAttacks) }
            },
            enabled = d20Zone.toIntOrNull() != null && enemyDmgRoll != null,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Aplicar Da · o Recibido") }
    }
}

private fun idxOrNull(i: Int): Int = i

@Composable
private fun UnstableDeathStep(combat: CombatState, vm: GuidedCombatViewModel) {
    var d8 by remember(combat.round, combat.pending) { mutableStateOf<Int?>(null) }
    var mrRoll by remember(combat.round, combat.pending) { mutableStateOf("") }
    val needsMr = combat.houseRules.unstableMrRule != UnstableMrRule.NONE_LITERAL

    Text("Influencia Unstable al morir (p. 87)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    Text("La criatura explota en 1D8 de da · o Arcano.", style = MaterialTheme.typography.bodySmall)
    QuickDieChipRow("Tira 1D8 Arcane", sides = 8, selectedValue = d8, onSelect = { d8 = it })
    if (needsMr) {
        QuickNumberDieField("Tu D100 Resistencia M · gica (${combat.player.magicResistance})", 100, mrRoll, { mrRoll = it })
    }
    Button(
        onClick = {
            val roll = d8 ?: return@Button
            vm.updateCombat { CombatEngine.resolveUnstableOnDeath(it, roll, mrRoll.toIntOrNull()) }
        },
        enabled = d8 != null && (!needsMr || mrRoll.toIntOrNull() != null),
        modifier = Modifier.fillMaxWidth()
    ) { Text("Resolver Unstable") }
}

@Composable
private fun VictoryStep(combat: CombatState, vm: GuidedCombatViewModel, onNewEncounter: () -> Unit) {
    var d4 by remember { mutableStateOf<Int?>(null) }
    var applied by remember { mutableStateOf(false) }

    Text(" · Encuentro superado!", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
    val spoilsText = combat.enemies.map { "${it.label}: ${it.creature.spoils}" }.distinct().joinToString("\n")
    Text("Bot · n (p. 196):\n$spoilsText", style = MaterialTheme.typography.bodySmall)

    if (!applied) {
        QuickDieChipRow("Recuperaci · n post-combate: +1D4 Toughness (p. 74)", sides = 4, selectedValue = d4, onSelect = { d4 = it })
        Button(
            onClick = {
                d4?.let { roll ->
                    vm.updateCombat { CombatEngine.applyPostCombatRecovery(it, roll) }
                    applied = true
                }
            },
            enabled = d4 != null,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Aplicar +XP y +D4 Toughness") }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = { vm.closeEncounter() }, modifier = Modifier.weight(1f)) { Text("Salir") }
            Button(onClick = onNewEncounter, modifier = Modifier.weight(1f)) { Text("Nuevo Combate") }
        }
    }
}

@Composable
private fun DefeatStep(vm: GuidedCombatViewModel, onNewEncounter: () -> Unit) {
    Text("Salud en 0 · Derrota (p. 74)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
    Text("Consulta 'Forgiving Death' en p. 74 o usa Undo si hubo un error de captura.", style = MaterialTheme.typography.bodySmall)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = { vm.undo() }, modifier = Modifier.weight(1f)) { Text("Deshacer") }
        Button(onClick = onNewEncounter, modifier = Modifier.weight(1f)) { Text("Nuevo Combate") }
    }
}

@Composable
private fun EncounterPickerDialog(
    bestiary: List<CreatureData>,
    onStart: (CreatureData, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var filter by remember { mutableStateOf("") }
    var count by remember { mutableIntStateOf(2) }
    val filtered = remember(bestiary, filter) {
        val q = filter.trim()
        if (q.isEmpty()) bestiary else bestiary.filter {
            it.name.contains(q, ignoreCase = true) || it.type.contains(q, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Elegir Enemigo (${bestiary.size})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.heightIn(max = 420.dp)) {
                OutlinedTextField(
                    value = filter,
                    onValueChange = { filter = it },
                    placeholder = { Text("Ej: Cryptguards, Archon, Leech...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Cantidad:", style = MaterialTheme.typography.labelMedium)
                    listOf(1, 2, 3, 4).forEach { n ->
                        FilterChip(selected = count == n, onClick = { count = n }, label = { Text("$n") })
                    }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filtered, key = { it.id }) { c ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth().clickable { onStart(c, count) }
                        ) {
                            Column(Modifier.padding(10.dp)) {
                                Text(c.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    "${c.type} · HP ${c.health} · CS ${c.combatSkill} · Aw ${c.awareness} · Armor ${c.armorRaw} (${c.pageRef})",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
private fun HouseRulesDialog(
    current: HouseRulesConfig,
    onSave: (HouseRulesConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var lowerWins by remember { mutableStateOf(current.opposedLowerWins) }
    var mrRule by remember { mutableStateOf(current.unstableMrRule) }
    var holyDoubled by remember { mutableStateOf(current.holyGoalCountsDoubled) }
    var slashingBonus by remember { mutableStateOf(current.applySlashingUnarmoredBonus) }
    var dmOnlyBothPass by remember { mutableStateOf(current.defensiveMoveOnlyWhenBothPass) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reglas de Mesa") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("Enfrentados: menor gana", style = MaterialTheme.typography.bodyMedium)
                        Text("OFF = Manual literal (blackjack, mayor gana)", style = MaterialTheme.typography.labelSmall)
                    }
                    Switch(checked = lowerWins, onCheckedChange = { lowerWins = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("Defensive Move solo si ambos pasan", style = MaterialTheme.typography.bodyMedium)
                        Text("OFF = Tambi · n se activa al parar un ataque fallido", style = MaterialTheme.typography.labelSmall)
                    }
                    Switch(checked = dmOnlyBothPass, onCheckedChange = { dmOnlyBothPass = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("Slashing +1 sin armadura", style = MaterialTheme.typography.bodyMedium)
                        Text("Manual p. 71 (ON por defecto)", style = MaterialTheme.typography.labelSmall)
                    }
                    Switch(checked = slashingBonus, onCheckedChange = { slashingBonus = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.weight(1f)) {
                        Text("Holy Expert cuenta · 2", style = MaterialTheme.typography.bodyMedium)
                        Text("Suma da · o Holy duplicado contra Undead", style = MaterialTheme.typography.labelSmall)
                    }
                    Switch(checked = holyDoubled, onCheckedChange = { holyDoubled = it })
                }
                Text("Resistencia M · gica vs Unstable (p. 87):", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = mrRule == UnstableMrRule.NONE_LITERAL, onClick = { mrRule = UnstableMrRule.NONE_LITERAL }, label = { Text("Literal") })
                    FilterChip(selected = mrRule == UnstableMrRule.HALVE_ON_PASS, onClick = { mrRule = UnstableMrRule.HALVE_ON_PASS }, label = { Text("Mitad") })
                    FilterChip(selected = mrRule == UnstableMrRule.NEGATE_ON_PASS, onClick = { mrRule = UnstableMrRule.NEGATE_ON_PASS }, label = { Text("Anula") })
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    HouseRulesConfig(
                        opposedLowerWins = lowerWins,
                        unstableMrRule = mrRule,
                        holyGoalCountsDoubled = holyDoubled,
                        applySlashingUnarmoredBonus = slashingBonus,
                        defensiveMoveOnlyWhenBothPass = dmOnlyBothPass
                    )
                )
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickEditPlayerDialog(
    player: CharacterState,
    conditionSuggestions: List<String> = ConditionCatalog.quickConditions,
    onToggleSlot: (Int) -> Unit,
    onToggleCondition: (String) -> Unit,
    onSave: (String, (CharacterState) -> CharacterState) -> Unit,
    onDismiss: () -> Unit
) {
    var hp by remember { mutableStateOf(player.health.toString()) }
    var tough by remember { mutableStateOf(player.toughness.toString()) }
    var sanity by remember { mutableStateOf(player.sanity.toString()) }
    var aether by remember { mutableStateOf(player.aether.toString()) }
    var perc by remember { mutableStateOf((player.skills["perception"] ?: 40).toString()) }
    var bladed by remember { mutableStateOf((player.skills["bladed"] ?: 70).toString()) }
    var customCond by remember { mutableStateOf("") }

    val quickConditions = ConditionCatalog.quickConditions
    val extraActive = player.activeConditions.filterNot { active ->
        quickConditions.any { it.equals(active, ignoreCase = true) }
    }
    val filteredSuggestions = remember(customCond, conditionSuggestions, player.activeConditions) {
        val q = customCond.trim()
        val base = if (q.isEmpty()) conditionSuggestions
        else conditionSuggestions.filter { it.contains(q, ignoreCase = true) }
        base.filterNot { s -> player.activeConditions.any { it.equals(s, ignoreCase = true) } }.take(6)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ajuste r?pido de ${player.name}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickNumberDieField("Health (max ${player.maxHealth})", 99, hp, { hp = it })
                QuickNumberDieField("Toughness (max ${player.maxToughness})", 99, tough, { tough = it })
                QuickNumberDieField("Aether (eff max ${player.effectiveMaxAether})", 99, aether, { aether = it })
                QuickNumberDieField("Sanity (max ${player.maxSanity})", 99, sanity, { sanity = it })
                QuickNumberDieField("Percepci?n base", 95, perc, { perc = it })
                QuickNumberDieField("Bladed Weapons base", 95, bladed, { bladed = it })

                Text("Slots de da?o", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    player.activeExtraDamageSlots.forEachIndexed { i, slot ->
                        FilterChip(
                            selected = slot.enabled,
                            onClick = { onToggleSlot(i) },
                            label = { Text(slot.label) }
                        )
                    }
                }

                Text("Estados r?pidos", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    quickConditions.forEach { cond ->
                        val active = player.activeConditions.any { it.equals(cond, ignoreCase = true) }
                        FilterChip(
                            selected = active,
                            onClick = { onToggleCondition(cond) },
                            label = { Text(cond) }
                        )
                    }
                }

                if (extraActive.isNotEmpty()) {
                    Text("Otros estados activos", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        extraActive.forEach { cond ->
                            FilterChip(
                                selected = true,
                                onClick = { onToggleCondition(cond) },
                                label = { Text(cond) }
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = customCond,
                        onValueChange = { customCond = it },
                        label = { Text("Estado / stack (ej. Dazed (2))") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            val clean = customCond.trim()
                            if (clean.isNotEmpty()) {
                                onToggleCondition(clean)
                                customCond = ""
                            }
                        },
                        enabled = customCond.isNotBlank()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Agregar estado")
                    }
                }

                if (filteredSuggestions.isNotEmpty()) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        filteredSuggestions.forEach { sug ->
                            AssistChip(
                                onClick = { onToggleCondition(sug) },
                                label = { Text("+ ", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave("HP=$hp Tough=$tough Aeth=$aether San=$sanity Perc=$perc Filo=$bladed") { p ->
                    p.copy(
                        health = (hp.toIntOrNull() ?: p.health).coerceIn(0, p.maxHealth),
                        toughness = (tough.toIntOrNull() ?: p.toughness).coerceIn(0, p.maxToughness),
                        aether = (aether.toIntOrNull() ?: p.aether).coerceIn(0, p.effectiveMaxAether),
                        sanity = (sanity.toIntOrNull() ?: p.sanity).coerceIn(0, p.maxSanity),
                        skills = p.skills + mapOf(
                            "perception" to (perc.toIntOrNull() ?: (p.skills["perception"] ?: 40)),
                            "bladed" to (bladed.toIntOrNull() ?: (p.skills["bladed"] ?: 70))
                        )
                    )
                }
            }) { Text("Aplicar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}
