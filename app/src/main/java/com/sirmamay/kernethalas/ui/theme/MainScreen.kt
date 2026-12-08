package com.sirmamay.kernethalas.ui

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sirmamay.kernethalas.BuildConfig
import com.sirmamay.kernethalas.R
import com.sirmamay.kernethalas.data.ReleaseUpdateInfo
import com.sirmamay.kernethalas.data.UpdateChecker
import com.sirmamay.kernethalas.model.CampPlan
import com.sirmamay.kernethalas.model.CharacterState
import com.sirmamay.kernethalas.ui.theme.*
import kotlinx.coroutines.launch

private enum class SectionTab { STATUS, COMBAT, GEAR, PROGRESSION, MASTERIES, MAP, TABLES, SKILLS, CAMP }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: KerNethalasViewModel) {
    val state by viewModel.state.collectAsState()
    val campPlan by viewModel.campPlan.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableStateOf(SectionTab.STATUS) }
    var rightPaneTab by remember { mutableStateOf(SectionTab.COMBAT) }
    var selectedTableId by remember {
        mutableStateOf(viewModel.referenceDb.tables.firstOrNull()?.id ?: "growing_darkness")
    }

    var showEndFightDialog by remember { mutableStateOf(false) }
    var showBreatherDialog by remember { mutableStateOf(false) }
    var showEditCharDialog by remember { mutableStateOf(false) }

    var pendingUpdate by remember { mutableStateOf<ReleaseUpdateInfo?>(null) }
    var isDownloadingUpdate by remember { mutableStateOf(false) }
    var updateStatusMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val info = UpdateChecker.checkForUpdate(BuildConfig.VERSION_NAME)
        if (info != null) {
            pendingUpdate = info
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isFoldOpen = maxWidth >= 600.dp

        val openPotionAgingTable = {
            selectedTableId = "potion_aging"
            if (isFoldOpen) rightPaneTab = SectionTab.TABLES else selectedTab = SectionTab.TABLES
        }

        val openGrowingDarknessTable = {
            selectedTableId = "growing_darkness"
            if (isFoldOpen) rightPaneTab = SectionTab.TABLES else selectedTab = SectionTab.TABLES
        }

        val openSpoilsTable = {
            selectedTableId = "spoils"
            if (isFoldOpen) rightPaneTab = SectionTab.TABLES else selectedTab = SectionTab.TABLES
        }

        val openPotionsTable = {
            selectedTableId = "potion_aging"
            if (isFoldOpen) rightPaneTab = SectionTab.TABLES else selectedTab = SectionTab.TABLES
        }
        val equippedGearSummary = buildList {
            state.gear.mainHand?.let { w ->
                add("Arma: ${w.name} (${w.damageDie} ${w.damageType})")
            }
            if (!state.gear.offHandShieldName.isNullOrBlank() || state.gear.offHandShieldIntegrity > 0) {
                val shieldLabel = state.gear.offHandShieldName ?: "Escudo"
                add("$shieldLabel [INT ${state.gear.offHandShieldIntegrity}, Parry +${state.gear.offHandShieldParry}]")
            }
            if (state.gear.armorPieces.isNotEmpty()) {
                val zones = state.gear.armorPieces.joinToString(", ") { piece ->
                    "${piece.zone.label} +${piece.protection} (${piece.currentIntegrity}/${piece.maxIntegrity})"
                }
                add("Armadura: $zones")
            }
        }.joinToString(" · ").ifBlank { null }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "${state.name} • Lvl ${state.level}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "XP: ${state.xp} / 1000  •  MR: ${state.magicResistance}  •  ER: ${state.exhaustionResistance}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = { showEditCharDialog = true }) {
                            Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.edit_character))
                        }
                        TextButton(onClick = { toggleLanguage(context) }) {
                            Icon(Icons.Default.Translate, contentDescription = "Language", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ES/EN")
                        }
                    }
                )
            },
            bottomBar = {
                if (!isFoldOpen) {
                    NavigationBar {
                        NavigationBarItem(
                            selected = selectedTab == SectionTab.STATUS,
                            onClick = { selectedTab = SectionTab.STATUS },
                            icon = { Icon(Icons.Default.Favorite, null) },
                            label = { Text(stringResource(R.string.tab_status), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == SectionTab.COMBAT,
                            onClick = { selectedTab = SectionTab.COMBAT },
                            icon = { Icon(Icons.Default.Shield, null) },
                            label = { Text(stringResource(R.string.tab_combat), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == SectionTab.GEAR,
                            onClick = { selectedTab = SectionTab.GEAR },
                            icon = { Icon(Icons.Default.Backpack, null) },
                            label = { Text("Equipo", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == SectionTab.PROGRESSION,
                            onClick = { selectedTab = SectionTab.PROGRESSION },
                            icon = { Icon(Icons.Default.TrendingUp, null) },
                            label = { Text("Level Up", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == SectionTab.MAP,
                            onClick = { selectedTab = SectionTab.MAP },
                            icon = { Icon(Icons.Default.Map, null) },
                            label = { Text(stringResource(R.string.tab_map), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == SectionTab.MASTERIES,
                            onClick = { selectedTab = SectionTab.MASTERIES },
                            icon = { Icon(Icons.Default.AutoAwesome, null) },
                            label = { Text("Masteries", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == SectionTab.TABLES,
                            onClick = { selectedTab = SectionTab.TABLES },
                            icon = { Icon(Icons.Default.MenuBook, null) },
                            label = { Text(stringResource(R.string.tab_tables), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == SectionTab.SKILLS,
                            onClick = { selectedTab = SectionTab.SKILLS },
                            icon = { Icon(Icons.Default.Checklist, null) },
                            label = { Text(stringResource(R.string.tab_skills), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == SectionTab.CAMP,
                            onClick = { selectedTab = SectionTab.CAMP },
                            icon = { Icon(Icons.Default.LocalFireDepartment, null) },
                            label = { Text(stringResource(R.string.tab_camp), maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
            }
        ) { padding ->
            if (isFoldOpen) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(modifier = Modifier.weight(0.44f)) {
                        StatusPane(
                            state = state,
                            vm = viewModel,
                            onOpenEndFight = { showEndFightDialog = true },
                            onOpenBreather = { showBreatherDialog = true },
                            onOpenGrowingDarkness = openGrowingDarknessTable
                        )
                    }
                    VerticalDivider(modifier = Modifier.fillMaxHeight().padding(vertical = 8.dp))
                    Column(modifier = Modifier.weight(0.56f)) {
                        val rightTabs = listOf(
                            SectionTab.COMBAT,
                            SectionTab.GEAR,
                            SectionTab.PROGRESSION,
                            SectionTab.MASTERIES,
                            SectionTab.MAP,
                            SectionTab.TABLES,
                            SectionTab.SKILLS,
                            SectionTab.CAMP
                        )
                        val selectedIndex = rightTabs.indexOf(rightPaneTab).coerceAtLeast(0)
                        PrimaryScrollableTabRow(
                            selectedTabIndex = selectedIndex,
                            edgePadding = 4.dp
                        ) {
                            Tab(
                                selected = rightPaneTab == SectionTab.COMBAT,
                                onClick = { rightPaneTab = SectionTab.COMBAT },
                                text = { Text(stringResource(R.string.tab_combat), maxLines = 1) }
                            )
                            Tab(
                                selected = rightPaneTab == SectionTab.GEAR,
                                onClick = { rightPaneTab = SectionTab.GEAR },
                                text = { Text("Equipo", maxLines = 1) }
                            )
                            Tab(
                                selected = rightPaneTab == SectionTab.PROGRESSION,
                                onClick = { rightPaneTab = SectionTab.PROGRESSION },
                                text = { Text("Level Up", maxLines = 1) }
                            )
                            Tab(
                                selected = rightPaneTab == SectionTab.MASTERIES,
                                onClick = { rightPaneTab = SectionTab.MASTERIES },
                                text = { Text("Masteries", maxLines = 1) }
                            )
                            Tab(
                                selected = rightPaneTab == SectionTab.MAP,
                                onClick = { rightPaneTab = SectionTab.MAP },
                                text = { Text(stringResource(R.string.tab_map), maxLines = 1) }
                            )
                            Tab(
                                selected = rightPaneTab == SectionTab.TABLES,
                                onClick = { rightPaneTab = SectionTab.TABLES },
                                text = { Text(stringResource(R.string.tab_tables), maxLines = 1) }
                            )
                            Tab(
                                selected = rightPaneTab == SectionTab.SKILLS,
                                onClick = { rightPaneTab = SectionTab.SKILLS },
                                text = { Text(stringResource(R.string.tab_skills), maxLines = 1) }
                            )
                            Tab(
                                selected = rightPaneTab == SectionTab.CAMP,
                                onClick = { rightPaneTab = SectionTab.CAMP },
                                text = { Text(stringResource(R.string.tab_camp), maxLines = 1) }
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        when (rightPaneTab) {
                            SectionTab.COMBAT -> CombatPane(
                                heroLevelExternal = state.level,
                                traitsReference = viewModel.referenceDb.creatureTraits,
                                onOpenEndFight = { showEndFightDialog = true },
                                onOpenSpoilsTable = openSpoilsTable,
                                equippedGearSummary = equippedGearSummary
                            )
                            SectionTab.GEAR -> GearPane(
                                state = state,
                                vm = viewModel,
                                onOpenPotionAging = openPotionsTable
                            )
                            SectionTab.PROGRESSION -> ProgressionPane(state = state, vm = viewModel)
                            SectionTab.MAP -> DungeonMapPane(map = state.dungeonMap, vm = viewModel)
                            SectionTab.MASTERIES -> MasteriesPane(state = state, vm = viewModel)
                            SectionTab.TABLES -> TablesPane(
                                db = viewModel.referenceDb,
                                selectedTableId = selectedTableId,
                                onSelectTableId = { selectedTableId = it },
                                vm = viewModel
                            )
                            SectionTab.SKILLS -> SkillsPane(state = state, vm = viewModel)
                            else -> CampPane(state = state, plan = campPlan, vm = viewModel)
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 12.dp)
                ) {
                    when (selectedTab) {
                        SectionTab.STATUS -> StatusPane(
                            state = state,
                            vm = viewModel,
                            onOpenEndFight = { showEndFightDialog = true },
                            onOpenBreather = { showBreatherDialog = true },
                            onOpenGrowingDarkness = openGrowingDarknessTable
                        )
                        SectionTab.COMBAT -> CombatPane(
                            heroLevelExternal = state.level,
                            traitsReference = viewModel.referenceDb.creatureTraits,
                            onOpenEndFight = { showEndFightDialog = true },
                            onOpenSpoilsTable = openSpoilsTable,
                            equippedGearSummary = equippedGearSummary
                        )
                        SectionTab.GEAR -> GearPane(
                            state = state,
                            vm = viewModel,
                            onOpenPotionAging = openPotionsTable
                        )
                        SectionTab.PROGRESSION -> ProgressionPane(state = state, vm = viewModel)
                        SectionTab.MAP -> DungeonMapPane(map = state.dungeonMap, vm = viewModel)
                        SectionTab.MASTERIES -> MasteriesPane(state = state, vm = viewModel)
                        SectionTab.TABLES -> TablesPane(
                            db = viewModel.referenceDb,
                            selectedTableId = selectedTableId,
                            onSelectTableId = { selectedTableId = it },
                            vm = viewModel
                        )
                        SectionTab.SKILLS -> SkillsPane(state = state, vm = viewModel)
                        SectionTab.CAMP -> CampPane(state = state, plan = campPlan, vm = viewModel)
                    }
                }
            }
        }
    }

    val updateInfo = pendingUpdate
    if (updateInfo != null) {
        AlertDialog(
            onDismissRequest = {
                if (!isDownloadingUpdate) {
                    pendingUpdate = null
                    updateStatusMessage = null
                }
            },
            title = { Text("Actualización disponible (${updateInfo.tagName})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Versión actual: ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    if (updateInfo.notes.isNotBlank()) {
                        Text(
                            text = updateInfo.notes,
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 8,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isDownloadingUpdate) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    updateStatusMessage?.let { msg ->
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isDownloadingUpdate,
                    onClick = {
                        isDownloadingUpdate = true
                        updateStatusMessage = null
                        scope.launch {
                            val file = UpdateChecker.downloadApk(context, updateInfo.apkUrl)
                            isDownloadingUpdate = false
                            if (file != null && file.exists()) {
                                val launched = UpdateChecker.installApk(context, file)
                                if (!launched) {
                                    updateStatusMessage = "Activa el permiso para instalar apps desconocidas y vuelve a intentar."
                                } else {
                                    pendingUpdate = null
                                }
                            } else {
                                updateStatusMessage = "No se pudo descargar el APK. Revisa tu conexión."
                            }
                        }
                    }
                ) {
                    Text(if (isDownloadingUpdate) "Descargando..." else "Actualizar")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !isDownloadingUpdate,
                    onClick = {
                        pendingUpdate = null
                        updateStatusMessage = null
                    }
                ) {
                    Text("Después")
                }
            }
        )
    }

    if (showEndFightDialog) {
        PhysicalRollDialog(
            title = stringResource(R.string.dialog_end_fight_title),
            description = stringResource(R.string.dialog_end_fight_desc),
            min = 1,
            max = 4,
            onDismiss = { showEndFightDialog = false },
            onConfirm = { roll ->
                viewModel.finishFight(roll)
                showEndFightDialog = false
            }
        )
    }

    if (showBreatherDialog) {
        PhysicalRollDialog(
            title = stringResource(R.string.dialog_breather_title),
            description = stringResource(R.string.dialog_breather_desc),
            min = 1,
            max = 10,
            onDismiss = { showBreatherDialog = false },
            onConfirm = { roll ->
                viewModel.takeABreather(roll)
                showBreatherDialog = false
            }
        )
    }

    if (showEditCharDialog) {
        EditCharacterDialog(
            state = state,
            onDismiss = { showEditCharDialog = false },
            onSave = { name, level, maxHp, maxTough, maxAether, maxSanity, mr, er ->
                viewModel.updateCharacterProfile(name, level, maxHp, maxTough, maxAether, maxSanity, mr, er)
                showEditCharDialog = false
            }
        )
    }
}

private fun toggleLanguage(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val localeManager = context.getSystemService(LocaleManager::class.java)
        val current = localeManager.applicationLocales.toLanguageTags()
        val nextLocale = if (current.startsWith("es")) "en" else "es-MX"
        localeManager.applicationLocales = LocaleList.forLanguageTags(nextLocale)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatusPane(
    state: CharacterState,
    vm: KerNethalasViewModel,
    onOpenEndFight: () -> Unit,
    onOpenBreather: () -> Unit,
    onOpenGrowingDarkness: () -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        if (state.growingDarknessAlert) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = CrimsonAccent.copy(alpha = 0.28f)),
                    modifier = Modifier.fillMaxWidth().clickable { onOpenGrowingDarkness() }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = stringResource(R.string.growing_darkness_alert),
                            modifier = Modifier.weight(1f),
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { vm.dismissGrowingDarknessAlert() }) {
                            Icon(Icons.Default.Close, contentDescription = null)
                        }
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { vm.enterNewRoom() }, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.btn_new_room), maxLines = 1)
                }
                OutlinedButton(onClick = onOpenEndFight, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.btn_end_fight), maxLines = 1)
                }
            }
            Spacer(Modifier.height(6.dp))
            FilledTonalButton(onClick = onOpenBreather, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.SelfImprovement, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.btn_breather))
            }
        }

        item {
            StatStepperCard(
                stringResource(R.string.health), state.health, state.maxHealth, CrimsonAccent,
                onMinus = { vm.adjustHealth(-1) }, onPlus = { vm.adjustHealth(1) }
            )
        }
        item {
            StatStepperCard(
                stringResource(R.string.toughness), state.toughness, state.maxToughness, AmberToughness,
                onMinus = { vm.adjustToughness(-1) }, onPlus = { vm.adjustToughness(1) }
            )
        }
        item {
            StatStepperCard(
                label = "${stringResource(R.string.aether)} (${stringResource(R.string.sustained_aether)}: ${state.sustainedAether})",
                value = state.aether,
                max = state.effectiveMaxAether,
                accent = VioletAether,
                onMinus = { vm.adjustAether(-1) },
                onPlus = { vm.adjustAether(1) },
                extraContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.sustained_aether), style = MaterialTheme.typography.labelSmall)
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = { vm.adjustSustainedAether(-1) }) { Text("-1") }
                        TextButton(onClick = { vm.adjustSustainedAether(1) }) { Text("+1") }
                    }
                }
            )
        }
        item {
            StatStepperCard(
                stringResource(R.string.sanity), state.sanity, state.maxSanity, CyanSanity,
                onMinus = { vm.adjustSanity(-1) }, onPlus = { vm.adjustSanity(1) }
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactCounterCard(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.exhaustion),
                    valueText = "${state.exhaustion}",
                    onMinus = { vm.adjustExhaustion(-1) },
                    onPlus = { vm.adjustExhaustion(1) }
                )
                CompactCounterCard(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.lightsource),
                    valueText = "${state.lightsource}/${state.maxLightsource}",
                    onMinus = { vm.adjustLightsource(-1) },
                    onPlus = { vm.adjustLightsource(1) }
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = state.thickDarknessActive, onCheckedChange = { vm.toggleThickDarkness(it) })
                Text(stringResource(R.string.thick_darkness), style = MaterialTheme.typography.bodySmall)
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.conditions_title), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        CharacterState.standardConditions.forEach { condition ->
                            val active = condition in state.activeConditions
                            FilterChip(
                                selected = active,
                                onClick = { vm.toggleCondition(condition) },
                                label = { Text(condition) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = CrimsonAccent.copy(alpha = 0.35f),
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.tension_die), style = MaterialTheme.typography.labelMedium)
                            Text(state.tensionDie.label, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = AmberToughness)
                        }
                        OutlinedButton(onClick = { vm.stepDownTensionDie() }) {
                            Text(stringResource(R.string.btn_degrade_die))
                        }
                        Spacer(Modifier.width(4.dp))
                        TextButton(onClick = { vm.resetTensionDie() }) {
                            Text(stringResource(R.string.btn_reset_die))
                        }
                    }
                    HorizontalDivider()
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.domain_die), style = MaterialTheme.typography.labelMedium)
                            Text(state.domainDie.label, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = { vm.stepDownDomainDie() }) {
                            Text(stringResource(R.string.btn_degrade_die))
                        }
                    }
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AssistChip(onClick = { vm.addXp(10) }, label = { Text("+10 XP") })
                AssistChip(onClick = { vm.addXp(50) }, label = { Text("+50 XP") })
                AssistChip(onClick = { vm.addXp(200) }, label = { Text("+200 XP") })
            }
        }
    }
}

@Composable
private fun SkillsPane(state: CharacterState, vm: KerNethalasViewModel) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = stringResource(R.string.skills_doubles_hint),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.padding(vertical = 4.dp)
        )
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(bottom = 12.dp)) {
            items(state.skills, key = { it.id }) { skill ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = skill.markedForImprovement,
                            onCheckedChange = { vm.toggleSkillDoubleMark(skill.id) }
                        )
                        Text(skill.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        IconButton(onClick = { vm.adjustSkill(skill.id, -5) }) { Text("-5") }
                        Text(
                            text = "${skill.value}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(36.dp)
                        )
                        IconButton(onClick = { vm.adjustSkill(skill.id, 5) }) { Text("+5") }
                    }
                }
            }
        }
    }
}

@Composable
private fun CampPane(state: CharacterState, plan: CampPlan, vm: KerNethalasViewModel) {
    var sanityRoll by remember { mutableIntStateOf(2) }
    val modText = if (plan.checkModifier >= 0) "+${plan.checkModifier}" else "${plan.checkModifier}"
    val exhText = if (plan.exhaustionDelta >= 0) "+${plan.exhaustionDelta}" else "${plan.exhaustionDelta}"

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.camp_supplies_title), fontWeight = FontWeight.Bold)
                    SupplyRow("Rations", state.supplies.rations, { vm.adjustSupplies(rations = -1) }, { vm.adjustSupplies(rations = 1) })
                    SupplyRow("Crafting Supplies", state.supplies.craftingSupplies, { vm.adjustSupplies(crafting = -1) }, { vm.adjustSupplies(crafting = 1) })
                    SupplyRow("Cooking Ingredients", state.supplies.cookingIngredients, { vm.adjustSupplies(cooking = -1) }, { vm.adjustSupplies(cooking = 1) })
                    SupplyRow("Bandages", state.supplies.bandages, { vm.adjustSupplies(bandages = -1) }, { vm.adjustSupplies(bandages = 1) })
                    SupplyRow("Torches", state.supplies.torches,
                        { vm.adjustSupplies(torches = -1) },
                        { vm.adjustSupplies(torches = 1) }
                    )
                    SupplyRow("Lamp Oil", state.supplies.lampOil,
                        { vm.adjustSupplies(lampOil = -1) },
                        { vm.adjustSupplies(lampOil = 1) }
                    )
                    SupplyRow("Ritual Ingredients", state.supplies.ritualIngredients,
                        { vm.adjustSupplies(ritual = -1) },
                        { vm.adjustSupplies(ritual = 1) }
                    )
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = plan.spendRation, onCheckedChange = { v -> vm.updateCampPlan { it.copy(spendRation = v) } })
                        Text(stringResource(R.string.camp_has_ration), style = MaterialTheme.typography.bodySmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = plan.restOnly, onCheckedChange = { v -> vm.updateCampPlan { it.copy(restOnly = v) } })
                        Text(stringResource(R.string.camp_rest_only), style = MaterialTheme.typography.bodySmall)
                    }

                    if (!plan.restOnly) {
                        HorizontalDivider()
                        SupplyRow("Barricade (+5 Check, +1 Exh, 1 Sup)", plan.barricadeCount,
                            { vm.updateCampPlan { it.copy(barricadeCount = (it.barricadeCount - 1).coerceAtLeast(0)) } },
                            { vm.updateCampPlan { it.copy(barricadeCount = it.barricadeCount + 1) } })
                        SupplyRow("Cooking (-1 Check, +1 Exh)", plan.cookCount,
                            { vm.updateCampPlan { it.copy(cookCount = (it.cookCount - 1).coerceAtLeast(0)) } },
                            { vm.updateCampPlan { it.copy(cookCount = it.cookCount + 1) } })
                        SupplyRow("Craft Bandages (-1 Check, +1 Exh)", plan.craftBandagesCount,
                            { vm.updateCampPlan { it.copy(craftBandagesCount = (it.craftBandagesCount - 1).coerceAtLeast(0)) } },
                            { vm.updateCampPlan { it.copy(craftBandagesCount = it.craftBandagesCount + 1) } })
                        SupplyRow("Craft Lamp Oil (-2 Check, +1 Exh, 2 Sup)", plan.craftLampOilCount,
                            { vm.updateCampPlan { it.copy(craftLampOilCount = (it.craftLampOilCount - 1).coerceAtLeast(0)) } },
                            { vm.updateCampPlan { it.copy(craftLampOilCount = it.craftLampOilCount + 1) } })
                        SupplyRow("Craft Torches (-2 Check, +1 Exh)", plan.craftTorchesCount,
                            { vm.updateCampPlan { it.copy(craftTorchesCount = (it.craftTorchesCount - 1).coerceAtLeast(0)) } },
                            { vm.updateCampPlan { it.copy(craftTorchesCount = it.craftTorchesCount + 1) } })
                        SupplyRow("Craft Ritual (-2 Check, +1 Exh, 5 Sup)", plan.craftRitualCount,
                            { vm.updateCampPlan { it.copy(craftRitualCount = (it.craftRitualCount - 1).coerceAtLeast(0)) } },
                            { vm.updateCampPlan { it.copy(craftRitualCount = it.craftRitualCount + 1) } })
                        SupplyRow("Repair Gear (-2 Check, +2 Exh, 2 Sup)", plan.repairCount,
                            { vm.updateCampPlan { it.copy(repairCount = (it.repairCount - 1).coerceAtLeast(0)) } },
                            { vm.updateCampPlan { it.copy(repairCount = it.repairCount + 1) } })
                        SupplyRow("Heal Condition (+1 Exh, 1 Bandage)", plan.healConditionsCount,
                            { vm.updateCampPlan { it.copy(healConditionsCount = (it.healConditionsCount - 1).coerceAtLeast(0)) } },
                            { vm.updateCampPlan { it.copy(healConditionsCount = it.healConditionsCount + 1) } })
                        SupplyRow("Attune (+1 Exh)", plan.attuneCount,
                            { vm.updateCampPlan { it.copy(attuneCount = (it.attuneCount - 1).coerceAtLeast(0)) } },
                            { vm.updateCampPlan { it.copy(attuneCount = it.attuneCount + 1) } })
                    }
                }
            }
        }

        item {
            Card(colors = CardDefaults.cardColors(containerColor = CryptVariant)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.camp_check_summary, modText), fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.camp_exhaustion_preview, exhText), style = MaterialTheme.typography.bodySmall)
                    SupplyRow(
                        label = stringResource(R.string.camp_sanity_roll),
                        value = sanityRoll,
                        onMinus = { sanityRoll = (sanityRoll - 1).coerceAtLeast(1) },
                        onPlus = { sanityRoll = (sanityRoll + 1).coerceAtMost(4) }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { vm.resolveCamp(checkPassed = true, d4SanityPhysicalRoll = sanityRoll) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.camp_success))
                        }
                        OutlinedButton(
                            onClick = { vm.resolveCamp(checkPassed = false, d4SanityPhysicalRoll = sanityRoll) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(stringResource(R.string.camp_fail))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditCharacterDialog(
    state: CharacterState,
    onDismiss: () -> Unit,
    onSave: (String, Int, Int, Int, Int, Int, Int, Int) -> Unit
) {
    var name by remember { mutableStateOf(state.name) }
    var level by remember { mutableStateOf(state.level.toString()) }
    var maxHp by remember { mutableStateOf(state.maxHealth.toString()) }
    var maxTough by remember { mutableStateOf(state.maxToughness.toString()) }
    var maxAether by remember { mutableStateOf(state.maxAether.toString()) }
    var maxSanity by remember { mutableStateOf(state.maxSanity.toString()) }
    var mr by remember { mutableStateOf(state.magicResistance.toString()) }
    var er by remember { mutableStateOf(state.exhaustionResistance.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.edit_character)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.char_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField(stringResource(R.string.char_level), level, { level = it }, Modifier.weight(1f))
                    NumberField("Max ${stringResource(R.string.health)}", maxHp, { maxHp = it }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField("Max ${stringResource(R.string.toughness)}", maxTough, { maxTough = it }, Modifier.weight(1f))
                    NumberField("Max ${stringResource(R.string.aether)}", maxAether, { maxAether = it }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField("Max ${stringResource(R.string.sanity)}", maxSanity, { maxSanity = it }, Modifier.weight(1f))
                    NumberField(stringResource(R.string.magic_res), mr, { mr = it }, Modifier.weight(1f))
                }
                NumberField(stringResource(R.string.exhaustion_res), er, { er = it }, Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    name,
                    level.toIntOrNull() ?: state.level,
                    maxHp.toIntOrNull() ?: state.maxHealth,
                    maxTough.toIntOrNull() ?: state.maxToughness,
                    maxAether.toIntOrNull() ?: state.maxAether,
                    maxSanity.toIntOrNull() ?: state.maxSanity,
                    mr.toIntOrNull() ?: state.magicResistance,
                    er.toIntOrNull() ?: state.exhaustionResistance
                )
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun NumberField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = { input -> onValueChange(input.filter { it.isDigit() }) },
        label = { Text(label, maxLines = 1) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = modifier
    )
}

@Composable
private fun StatStepperCard(
    label: String,
    value: Int,
    max: Int,
    accent: Color,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    extraContent: (@Composable () -> Unit)? = null
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(label, style = MaterialTheme.typography.labelMedium)
                    Text("$value / $max", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = accent)
                }
                IconButton(onClick = onMinus) { Icon(Icons.Default.Remove, null) }
                IconButton(onClick = onPlus) { Icon(Icons.Default.Add, null) }
            }
            LinearProgressIndicator(
                progress = { if (max > 0) (value.toFloat() / max.toFloat()).coerceIn(0f, 1f) else 0f },
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                color = accent
            )
            extraContent?.invoke()
        }
    }
}

@Composable
private fun CompactCounterCard(
    modifier: Modifier,
    label: String,
    valueText: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onMinus) { Icon(Icons.Default.Remove, null) }
                Text(valueText, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                IconButton(onClick = onPlus) { Icon(Icons.Default.Add, null) }
            }
        }
    }
}

@Composable
private fun SupplyRow(label: String, value: Int, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
        IconButton(onClick = onMinus, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Remove, null) }
        Text("$value", fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp))
        IconButton(onClick = onPlus, modifier = Modifier.size(32.dp)) { Icon(Icons.Default.Add, null) }
    }
}

@Composable
private fun PhysicalRollDialog(
    title: String,
    description: String,
    min: Int,
    max: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var value by remember { mutableIntStateOf((min + max) / 2) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(description)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { value = (value - 1).coerceAtLeast(min) }) { Icon(Icons.Default.Remove, null) }
                    Text("$value", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = { value = (value + 1).coerceAtMost(max) }) { Icon(Icons.Default.Add, null) }
                }
            }
        },
        confirmButton = { Button(onClick = { onConfirm(value) }) { Text(stringResource(R.string.confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}