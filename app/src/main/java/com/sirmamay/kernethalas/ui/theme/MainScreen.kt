package com.sirmamay.kernethalas.ui

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.sirmamay.kernethalas.data.CharacterSlot
import com.sirmamay.kernethalas.data.ReleaseUpdateInfo
import com.sirmamay.kernethalas.data.UpdateChecker
import com.sirmamay.kernethalas.model.CharacterState
import com.sirmamay.kernethalas.ui.theme.*
import kotlinx.coroutines.launch
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sirmamay.kernethalas.model.CombatSavedState
import kotlinx.coroutines.delay
import android.Manifest

private enum class SectionTab { STATUS, COMBAT, GEAR, PROGRESSION, MASTERIES, MAP, TABLES, SKILLS, CAMP }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(viewModel: KerNethalasViewModel) {
    val state by viewModel.state.collectAsState()
    val roster by viewModel.roster.collectAsState()
    val campPlan by viewModel.campPlan.collectAsState()
    val guideProgress by viewModel.guideProgress.collectAsState()

    val activePenaltiesSummary = remember(state.gear) {
        buildList {
            if (state.gear.totalManeuverabilityPenalty != 0) {
                add("Maniobrabilidad ${state.gear.totalManeuverabilityPenalty}")
            }
            if (state.gear.totalPerceptionPenalty != 0) {
                add("Percepción ${state.gear.totalPerceptionPenalty}")
            }
            if (state.gear.usedBagSlots > state.gear.maxBagSlots) {
                add("Sobrecargado (${state.gear.usedBagSlots}/${state.gear.maxBagSlots} slots)")
            }
        }.joinToString(" · ").ifBlank { null }
    }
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
    var showCharactersDialog by remember { mutableStateOf(false) }
    var showNotesDialog by remember { mutableStateOf(false) }
    var showManualAiDialog by remember { mutableStateOf(false) }
    var showCampaignDialog by remember { mutableStateOf(false) }
    var campaignDialogTab by remember { mutableIntStateOf(0) }
    var pendingUpdate by remember { mutableStateOf<ReleaseUpdateInfo?>(null) }
    var isDownloadingUpdate by remember { mutableStateOf(false) }
    var updateStatusMessage by remember { mutableStateOf<String?>(null) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    var showMoreMenu by remember { mutableStateOf(false) }
    var isStoryGuideMode by remember { mutableStateOf(false) }
    var returnToStoryGuideBanner by remember { mutableStateOf(false) }
    var storyGuideSession by remember { mutableStateOf(StoryGuideSession()) }
    val welcomeContext = LocalContext.current
    val uxPrefs = remember(welcomeContext) {
        welcomeContext.getSharedPreferences("ker_nethalas_ux_prefs", Context.MODE_PRIVATE)
    }
    var showWelcomeDialog by remember {
        mutableStateOf(!uxPrefs.getBoolean("hide_first_run_welcome", false))
    }
    var dontShowWelcomeAgain by remember { mutableStateOf(false) }
    val coopContext = LocalContext.current
    val combatViewModel: CombatViewModel = viewModel()
    val coopManager = remember(coopContext) { CoopSyncManager(coopContext.applicationContext) }
    val coopState by coopManager.uiState.collectAsState()
    val incomingCoopPayload by coopManager.incomingPayload.collectAsState()
    val combatUiForCoop by combatViewModel.uiState.collectAsState()
    var showCoopDialog by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = {}
    )

    LaunchedEffect(coopState.isConnected) {
        if (coopState.isConnected &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !CoopTurnNotifier.hasNotificationPermission(coopContext)
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    DisposableEffect(Unit) {
        onDispose { coopManager.disconnect() }
    }

    LaunchedEffect(incomingCoopPayload) {
        val remote = incomingCoopPayload ?: return@LaunchedEffect
        viewModel.applyCoopSharedDomain(
            dungeonMap = remote.dungeonMap,
            tensionDie = remote.tensionDie,
            defaultTensionDie = remote.defaultTensionDie,
            domainDie = remote.domainDie,
            lairFound = remote.lairFound,
            domainOverseerName = remote.domainOverseerName,
            domainInfluence = remote.domainInfluence,
            overseerDefeated = remote.overseerDefeated,
            thickDarknessActive = remote.thickDarknessActive,
            growingDarknessAlert = remote.growingDarknessAlert
        )
        combatViewModel.applyCoopCombatState(remote.combat)
        storyGuideSession = remote.storyGuide
        coopManager.consumeIncomingPayload()
    }

    LaunchedEffect(
        coopState.isConnected,
        state.dungeonMap,
        state.tensionDie,
        state.defaultTensionDie,
        state.domainDie,
        state.lairFound,
        state.domainOverseerName,
        state.domainInfluence,
        state.overseerDefeated,
        state.thickDarknessActive,
        state.growingDarknessAlert,
        combatUiForCoop.activeEnemies,
        combatUiForCoop.round,
        combatUiForCoop.combatLog,
        storyGuideSession
    ) {
        if (!coopState.isConnected) return@LaunchedEffect
        delay(200)
        coopManager.pushSharedPayload(
            CoopSharedPayload(
                dungeonMap = state.dungeonMap,
                tensionDie = state.tensionDie,
                defaultTensionDie = state.defaultTensionDie,
                domainDie = state.domainDie,
                lairFound = state.lairFound,
                domainOverseerName = state.domainOverseerName,
                domainInfluence = state.domainInfluence,
                overseerDefeated = state.overseerDefeated,
                thickDarknessActive = state.thickDarknessActive,
                growingDarknessAlert = state.growingDarknessAlert,
                combat = CombatSavedState(
                    activeEnemies = combatUiForCoop.activeEnemies,
                    round = combatUiForCoop.round,
                    combatLog = combatUiForCoop.combatLog
                ),
                storyGuide = storyGuideSession,
                activeTurnPlayerId = coopState.activeTurnPlayerId,
                turnSequence = coopState.turnSequence,
                lastTurnMessage = coopState.lastTurnMessage
            )
        )
    }

    LaunchedEffect(
        coopState.isConnected,
        state.name,
        state.level,
        state.health,
        state.maxHealth,
        state.toughness,
        state.maxToughness,
        state.lightsource,
        state.maxLightsource
    ) {
        if (!coopState.isConnected) return@LaunchedEffect
        delay(200)
        coopManager.pushLocalPlayer(state)
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val result = runCatching {
                val jsonText = viewModel.exportCharacterJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(jsonText.toByteArray(Charsets.UTF_8))
                } ?: error("No se pudo abrir el archivo de destino")
            }
            scope.launch {
                snackbarHostState.showSnackbar(
                    if (result.isSuccess) "Respaldo JSON guardado"
                    else "Error al exportar: ${result.exceptionOrNull()?.localizedMessage}"
                )
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val result = runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("No se pudo leer el archivo")
                viewModel.importCharacterJson(raw).getOrThrow()
            }
            scope.launch {
                snackbarHostState.showSnackbar(
                    result.fold(
                        onSuccess = { name -> "Personaje \"$name\" importado" },
                        onFailure = { err -> "JSON inválido: ${err.localizedMessage}" }
                    )
                )
            }
        }
    }

    LaunchedEffect(Unit) {
        val info = UpdateChecker.checkForUpdate(BuildConfig.VERSION_NAME)
        if (info != null) {
            pendingUpdate = info
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isFoldOpen = maxWidth >= 600.dp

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

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "${state.name} • Nv ${state.level} (v${BuildConfig.VERSION_NAME})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "XP: ${state.xp} / 1000  •  MR: ${state.magicResistance}  •  ER: ${state.exhaustionResistance}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            enabled = !isCheckingUpdate,
                            onClick = {
                                isCheckingUpdate = true
                                scope.launch {
                                    val info = UpdateChecker.checkForUpdate(BuildConfig.VERSION_NAME)
                                    isCheckingUpdate = false
                                    if (info != null) {
                                        pendingUpdate = info
                                    } else {
                                        snackbarHostState.showSnackbar("Ya tienes la última versión (v${BuildConfig.VERSION_NAME})")
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Default.SystemUpdate, contentDescription = "Buscar actualización")
                        }
                        IconButton(onClick = { showEditCharDialog = true }) {
                            Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.edit_character))
                        }
                        TextButton(onClick = { toggleLanguage(context) }) {
                            Icon(Icons.Default.Translate, contentDescription = "Idioma", modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ES/EN")
                        }
                        Box {
                            IconButton(onClick = { showMoreMenu = true }) {
                                Icon(Icons.Default.MoreVert, contentDescription = "Más opciones")
                            }
                            DropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(if (coopState.isConnected) "Sala Co-op (${coopState.roomCode})" else "Sala Co-op (Conectar)") },
                                    leadingIcon = { Icon(Icons.Default.Group, contentDescription = null) },
                                    onClick = {
                                        showMoreMenu = false
                                        showCoopDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(if (isStoryGuideMode) "Salir a Modo Completo" else "Modo Guía (Paso a paso)") },
                                    leadingIcon = { Icon(Icons.Default.MenuBook, contentDescription = null) },
                                    onClick = {
                                        showMoreMenu = false
                                        isStoryGuideMode = !isStoryGuideMode
                                        returnToStoryGuideBanner = false
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Dominio, Locura y Metas") },
                                    leadingIcon = { Icon(Icons.Default.Flag, contentDescription = null) },
                                    onClick = {
                                        showMoreMenu = false
                                        campaignDialogTab = 0
                                        showCampaignDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Crear personaje (Asistente)") },
                                    leadingIcon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                                    onClick = {
                                        showMoreMenu = false
                                        viewModel.setGuideMode(0)
                                        viewModel.openGuide()
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Consultar manual (IA)") },
                                    leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) },
                                    onClick = {
                                        showMoreMenu = false
                                        showManualAiDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Bitácora de campaña") },
                                    leadingIcon = { Icon(Icons.Default.Description, contentDescription = null) },
                                    onClick = {
                                        showMoreMenu = false
                                        showNotesDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Personajes (${roster.slots.size})") },
                                    leadingIcon = { Icon(Icons.Default.Group, contentDescription = null) },
                                    onClick = {
                                        showMoreMenu = false
                                        showCharactersDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Exportar respaldo (.json)") },
                                    leadingIcon = { Icon(Icons.Default.UploadFile, contentDescription = null) },
                                    onClick = {
                                        showMoreMenu = false
                                        val safeName = state.name
                                            .lowercase()
                                            .replace(Regex("[^a-z0-9]+"), "_")
                                            .trim('_')
                                            .ifBlank { "personaje" }
                                        exportJsonLauncher.launch("kernethalas_${safeName}.json")
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Importar respaldo (.json)") },
                                    leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) },
                                    onClick = {
                                        showMoreMenu = false
                                        importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    }
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!isFoldOpen && !isStoryGuideMode) {
                    val bottomTabs = listOf(
                        Triple(SectionTab.STATUS, Icons.Default.Favorite, stringResource(R.string.tab_status)),
                        Triple(SectionTab.COMBAT, Icons.Default.Shield, stringResource(R.string.tab_combat)),
                        Triple(SectionTab.GEAR, Icons.Default.Backpack, "Equipo"),
                        Triple(SectionTab.PROGRESSION, Icons.Default.TrendingUp, "Subir Nivel"),
                        Triple(SectionTab.MAP, Icons.Default.Map, stringResource(R.string.tab_map)),
                        Triple(SectionTab.MASTERIES, Icons.Default.AutoAwesome, "Maestrías"),
                        Triple(SectionTab.TABLES, Icons.Default.MenuBook, stringResource(R.string.tab_tables)),
                        Triple(SectionTab.SKILLS, Icons.Default.Checklist, stringResource(R.string.tab_skills)),
                        Triple(SectionTab.CAMP, Icons.Default.LocalFireDepartment, stringResource(R.string.tab_camp))
                    )
                    val selectedIndex = bottomTabs.indexOfFirst { it.first == selectedTab }.coerceAtLeast(0)
                    Surface(tonalElevation = 3.dp) {
                        PrimaryScrollableTabRow(
                            selectedTabIndex = selectedIndex,
                            edgePadding = 4.dp,
                            modifier = Modifier.navigationBarsPadding()
                        ) {
                            bottomTabs.forEach { (tab, icon, label) ->
                                Tab(
                                    selected = selectedTab == tab,
                                    onClick = { selectedTab = tab },
                                    icon = { Icon(icon, contentDescription = null) },
                                    text = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                )
                            }
                        }
                    }
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                if (returnToStoryGuideBanner && !isStoryGuideMode) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        tonalElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    isStoryGuideMode = true
                                    returnToStoryGuideBanner = false
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Volver a Modo Guía · Sala #${storyGuideSession.roomNumber} (${storyGuideSession.stage.title})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { returnToStoryGuideBanner = false },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Ocultar",
                                    tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
                if (coopState.isConnected) {
                    val partner = coopState.partners.firstOrNull()
                    Surface(
                        color = if (coopState.isMyTurn) CrimsonAccent.copy(alpha = 0.28f) else CryptVariant,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showCoopDialog = true }
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (coopState.isMyTurn) Icons.Default.NotificationsActive else Icons.Default.Group,
                                contentDescription = null,
                                tint = AmberToughness,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = when {
                                    coopState.isMyTurn && partner != null ->
                                        "¡TU TURNO! · ${partner.name}: HP ${partner.health}/${partner.maxHealth}"
                                    partner != null ->
                                        "Co-op ${coopState.roomCode} · ${partner.name}: HP ${partner.health}/${partner.maxHealth} · Ag ${partner.toughness}/${partner.maxToughness}"
                                    else ->
                                        "Co-op ${coopState.roomCode} · Esperando compañero..."
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = AmberToughness,
                                modifier = Modifier.weight(1f)
                            )
                            if (partner != null) {
                                FilledTonalButton(
                                    onClick = {
                                        val payload = CoopSharedPayload(
                                            dungeonMap = state.dungeonMap,
                                            tensionDie = state.tensionDie,
                                            defaultTensionDie = state.defaultTensionDie,
                                            domainDie = state.domainDie,
                                            lairFound = state.lairFound,
                                            domainOverseerName = state.domainOverseerName,
                                            domainInfluence = state.domainInfluence,
                                            overseerDefeated = state.overseerDefeated,
                                            thickDarknessActive = state.thickDarknessActive,
                                            growingDarknessAlert = state.growingDarknessAlert,
                                            combat = CombatSavedState(
                                                activeEnemies = combatUiForCoop.activeEnemies,
                                                round = combatUiForCoop.round,
                                                combatLog = combatUiForCoop.combatLog
                                            ),
                                            storyGuide = storyGuideSession,
                                            activeTurnPlayerId = coopState.activeTurnPlayerId,
                                            turnSequence = coopState.turnSequence,
                                            lastTurnMessage = coopState.lastTurnMessage
                                        )
                                        coopManager.passTurnToPartner(state.name, payload)
                                    },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.height(28.dp)
                                ) {
                                    Text("Pasar turno", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
                                if (state.sanity <= 0) {
                    Surface(
                        color = CrimsonAccent.copy(alpha = 0.28f),
                        tonalElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    campaignDialogTab = 1
                                    showCampaignDialog = true
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = AmberToughness,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Cordura en 0 · Toca para tirar Locura (D10) y restaurar",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = AmberToughness,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                /* TOP_GUIDE_RETURN_BANNER */
                if (guideProgress.returnBannerVisible && !guideProgress.isDialogOpen) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        tonalElevation = 4.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.openGuide() }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Volver a Guía · ${guideProgress.badgeLabel}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { viewModel.dismissGuideBanner() },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Ocultar acceso rápido",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (isStoryGuideMode) {
                StoryGuideScreen(
                            combatViewModel = combatViewModel,
                    state = state,
                    db = viewModel.referenceDb,
                    vm = viewModel,
                    session = storyGuideSession,
                    onSessionChange = { storyGuideSession = it },
                    onJumpToTab = { target ->
                        isStoryGuideMode = false
                        returnToStoryGuideBanner = true
                        when (target) {
                            "MAP" -> { selectedTab = SectionTab.MAP; rightPaneTab = SectionTab.MAP }
                            "COMBAT" -> { selectedTab = SectionTab.COMBAT; rightPaneTab = SectionTab.COMBAT }
                            "CAMP" -> { selectedTab = SectionTab.CAMP; rightPaneTab = SectionTab.CAMP }
                            "GEAR" -> { selectedTab = SectionTab.GEAR; rightPaneTab = SectionTab.GEAR }
                            "TABLES" -> { selectedTab = SectionTab.TABLES; rightPaneTab = SectionTab.TABLES }
                            else -> selectedTab = SectionTab.STATUS
                        }
                    },
                    onOpenBreather = { showBreatherDialog = true },
                    onOpenCreateWizard = {
                        viewModel.setGuideMode(0)
                        viewModel.openGuide()
                    },
                    onOpenManualAi = { showManualAiDialog = true },
                    onExitGuideMode = {
                        isStoryGuideMode = false
                        returnToStoryGuideBanner = false
                    }
                )
            } else if (isFoldOpen) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(modifier = Modifier.weight(0.44f)) {
                        StatusPane(
                            activePenaltiesSummary = activePenaltiesSummary,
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
                                text = { Text("Subir Nivel", maxLines = 1) }
                            )
                            Tab(
                                selected = rightPaneTab == SectionTab.MASTERIES,
                                onClick = { rightPaneTab = SectionTab.MASTERIES },
                                text = { Text("Maestrías", maxLines = 1) }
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
                            combatViewModel = combatViewModel,
                                heroLevelExternal = state.level,
                                activePenaltiesSummary = activePenaltiesSummary,
                                domainInfluenceBanner = if (state.domainInfluence.isNotBlank() && !state.overseerDefeated) "${state.domainOverseerName.ifBlank { "Overseer" }} · ${state.domainInfluence}" else null,
                                traitsReference = viewModel.referenceDb.creatureTraits,
                                onOpenEndFight = { showEndFightDialog = true },
                                onOpenSpoilsTable = openSpoilsTable,
                                mainHandLabel = state.gear.mainHand?.let { "${it.name} (${it.damageDie} ${it.damageType})" },
                                shieldName = state.gear.offHandShieldName,
                                shieldIntegrity = state.gear.offHandShieldIntegrity,
                                shieldParry = state.gear.offHandShieldParry,
                                armorPieces = state.gear.armorPieces,
                                beltQuickslots = state.gear.beltQuickslots,
                                onAdjustShieldIntegrity = { delta -> viewModel.adjustShieldIntegrity(delta) },
                                onAdjustArmorIntegrity = { zone, delta -> viewModel.adjustArmorIntegrity(zone, delta) }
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
                        .padding(horizontal = 12.dp)
                ) {
                    when (selectedTab) {
                        SectionTab.STATUS -> StatusPane(
                            activePenaltiesSummary = activePenaltiesSummary,
                            state = state,
                            vm = viewModel,
                            onOpenEndFight = { showEndFightDialog = true },
                            onOpenBreather = { showBreatherDialog = true },
                            onOpenGrowingDarkness = openGrowingDarknessTable
                        )
                        SectionTab.COMBAT -> CombatPane(
                            combatViewModel = combatViewModel,
                            heroLevelExternal = state.level,
                            activePenaltiesSummary = activePenaltiesSummary,
                            domainInfluenceBanner = if (state.domainInfluence.isNotBlank() && !state.overseerDefeated) "${state.domainOverseerName.ifBlank { "Overseer" }} · ${state.domainInfluence}" else null,
                            traitsReference = viewModel.referenceDb.creatureTraits,
                            onOpenEndFight = { showEndFightDialog = true },
                            onOpenSpoilsTable = openSpoilsTable,
                            mainHandLabel = state.gear.mainHand?.let { "${it.name} (${it.damageDie} ${it.damageType})" },
                            shieldName = state.gear.offHandShieldName,
                            shieldIntegrity = state.gear.offHandShieldIntegrity,
                            shieldParry = state.gear.offHandShieldParry,
                            armorPieces = state.gear.armorPieces,
                            beltQuickslots = state.gear.beltQuickslots,
                            onAdjustShieldIntegrity = { delta -> viewModel.adjustShieldIntegrity(delta) },
                            onAdjustArmorIntegrity = { zone, delta -> viewModel.adjustArmorIntegrity(zone, delta) }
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
                        Column(modifier = Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())) {
                        Text(
                            text = updateInfo.notes,
                            style = MaterialTheme.typography.bodySmall
                        )
                        }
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

    if (showCharactersDialog) {
        CharacterSlotsDialog(
            slots = roster.slots,
            activeId = roster.activeId,
            onSelect = { slotId ->
                viewModel.selectCharacter(slotId)
                showCharactersDialog = false
            },
            onCreate = { newName ->
                viewModel.createCharacter(newName)
                showCharactersDialog = false
            },
            onDelete = { slotId ->
                viewModel.deleteCharacter(slotId)
            },
            onDismiss = { showCharactersDialog = false }
        )
    }

    if (showNotesDialog) {
        CampaignNotesDialog(
            initialNotes = state.campaignNotes,
            onSave = { notes ->
                viewModel.updateCampaignNotes(notes)
                showNotesDialog = false
            },
            onDismiss = { showNotesDialog = false }
        )
    }
    if (showManualAiDialog) {
        ManualAssistantDialog(onDismiss = { showManualAiDialog = false })
    }
    if (showCampaignDialog) {
        CampaignTrackerDialog(
            state = state,
            vm = viewModel,
            initialTab = campaignDialogTab,
            onDismiss = { showCampaignDialog = false }
        )
    }
    if (showCoopDialog) {
        CoopRoomDialog(
            coopState = coopState,
            onCreateRoom = {
                val initial = CoopSharedPayload(
                    dungeonMap = state.dungeonMap,
                    tensionDie = state.tensionDie,
                    defaultTensionDie = state.defaultTensionDie,
                    domainDie = state.domainDie,
                    lairFound = state.lairFound,
                    domainOverseerName = state.domainOverseerName,
                    domainInfluence = state.domainInfluence,
                    overseerDefeated = state.overseerDefeated,
                    thickDarknessActive = state.thickDarknessActive,
                    growingDarknessAlert = state.growingDarknessAlert,
                    combat = CombatSavedState(
                        activeEnemies = combatUiForCoop.activeEnemies,
                        round = combatUiForCoop.round,
                        combatLog = combatUiForCoop.combatLog
                    ),
                    storyGuide = storyGuideSession
                )
                coopManager.createRoom(initial, state)
            },
            onJoinRoom = { code -> coopManager.joinRoom(code, state) },
            onLeaveRoom = { coopManager.disconnect() },
            onDismiss = {
                coopManager.clearError()
                showCoopDialog = false
            }
        )
    }

    if (showWelcomeDialog) {
        AlertDialog(
            onDismissRequest = {
                if (dontShowWelcomeAgain) {
                    uxPrefs.edit().putBoolean("hide_first_run_welcome", true).apply()
                }
                showWelcomeDialog = false
            },
            icon = {
                Icon(
                    imageVector = Icons.Default.Explore,
                    contentDescription = null,
                    tint = AmberToughness
                )
            },
            title = {
                Text(
                    text = "¿Es tu primera partida?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Si estás aprendiendo Ker Nethalas, te recomendamos empezar en el Modo Guía: te lleva sala por sala y te explica los combates paso a paso.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Siempre puedes cambiar entre Modo Guía y Modo Completo desde el menú ⋮ arriba a la derecha.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { dontShowWelcomeAgain = !dontShowWelcomeAgain }
                            .padding(vertical = 2.dp)
                    ) {
                        Checkbox(
                            checked = dontShowWelcomeAgain,
                            onCheckedChange = { dontShowWelcomeAgain = it }
                        )
                        Text(
                            text = "No volver a mostrar este aviso",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (dontShowWelcomeAgain) {
                            uxPrefs.edit().putBoolean("hide_first_run_welcome", true).apply()
                        }
                        isStoryGuideMode = true
                        showWelcomeDialog = false
                    }
                ) {
                    Text("Ir al Modo Guía")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        if (dontShowWelcomeAgain) {
                            uxPrefs.edit().putBoolean("hide_first_run_welcome", true).apply()
                        }
                        showWelcomeDialog = false
                    }
                ) {
                    Text("Modo Completo")
                }
            }
        )
    }

    if (guideProgress.isDialogOpen) {
        GuidedPlayDialog(
            state = state,
            referenceDb = viewModel.referenceDb,
            mode = guideProgress.mode,
            onModeChange = { nextMode ->
                if (nextMode == 1) {
                    viewModel.closeGuide(keepReturnBanner = false)
                    isStoryGuideMode = true
                } else {
                    viewModel.setGuideMode(0)
                }
            },
            wizardStep = guideProgress.creationStep,
            onWizardStepChange = { viewModel.setGuideCreationStep(it) },
            currentTurnStep = guideProgress.turnStep,
            onTurnStepChange = { viewModel.setGuideTurnStep(it) },
            creationSaved = guideProgress.creationSaved,
            onCreationSavedChange = { viewModel.setGuideCreationSaved(it) },
            onApplyCreation = { name, hp, tough, aether, sanity, skillBonuses, resetGear, createNewSlot ->
                viewModel.applyCharacterCreation(
                    name = name,
                    health = hp,
                    toughness = tough,
                    aether = aether,
                    sanity = sanity,
                    skillBonuses = skillBonuses,
                    resetGearForIntro = resetGear,
                    createNewSlot = createNewSlot
                )
                scope.launch {
                    snackbarHostState.showSnackbar("Personaje \"$name\" creado con sus tiradas y skills")
                }
            },
            onEnterNewRoom = { viewModel.enterNewRoom() },
            onStepDownTension = { viewModel.stepDownTensionDie() },
            onStepDownDomain = { viewModel.stepDownDomainDie() },
            onOpenEndFight = {
                viewModel.closeGuide(keepReturnBanner = true)
                showEndFightDialog = true
            },
            onOpenBreather = {
                viewModel.closeGuide(keepReturnBanner = true)
                showBreatherDialog = true
            },
            onNavigate = { target ->
                viewModel.closeGuide(keepReturnBanner = true)
                if (isStoryGuideMode) {
                    isStoryGuideMode = false
                    returnToStoryGuideBanner = true
                }
                when (target) {
                    "EDIT_CHAR" -> showEditCharDialog = true
                    "STATUS" -> selectedTab = SectionTab.STATUS
                    "COMBAT" -> { selectedTab = SectionTab.COMBAT; rightPaneTab = SectionTab.COMBAT }
                    "GEAR" -> { selectedTab = SectionTab.GEAR; rightPaneTab = SectionTab.GEAR }
                    "MASTERIES" -> { selectedTab = SectionTab.MASTERIES; rightPaneTab = SectionTab.MASTERIES }
                    "MAP" -> { selectedTab = SectionTab.MAP; rightPaneTab = SectionTab.MAP }
                    "TABLES" -> { selectedTab = SectionTab.TABLES; rightPaneTab = SectionTab.TABLES }
                    "SKILLS" -> { selectedTab = SectionTab.SKILLS; rightPaneTab = SectionTab.SKILLS }
                    "CAMP" -> { selectedTab = SectionTab.CAMP; rightPaneTab = SectionTab.CAMP }
                }
            },
            onOpenManualAi = {
                viewModel.closeGuide(keepReturnBanner = true)
                showManualAiDialog = true
            },
            onDismiss = { viewModel.closeGuide(keepReturnBanner = false) }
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
    activePenaltiesSummary: String?,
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
        if (!activePenaltiesSummary.isNullOrBlank()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "⚠ Penalizaciones activas: $activePenaltiesSummary",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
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
                                label = { Text(when (condition) { "Bleeding" -> "Sangrando"; "Poisoned" -> "Envenenado"; "Burning" -> "Ardiendo"; "Blinded" -> "Cegado"; "Stunned" -> "Aturdido"; "Prone" -> "Derribado"; "Diseased" -> "Enfermo"; else -> condition }) },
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
                        Text(when (skill.id) { "acrobatics" -> "Acrobacias (Acrobatics)"; "athletics" -> "Atletismo (Athletics)"; "bladed" -> "Armas de Filo (Bladed)"; "bludgeoning" -> "Armas Contundentes"; "dodge" -> "Esquivar (Dodge)"; "endurance" -> "Aguante (Endurance)"; "medicine" -> "Medicina (Medicine)"; "perception" -> "Percepción (Perception)"; "reason" -> "Razón (Reason)"; "resolve" -> "Voluntad (Resolve)"; "scavenging" -> "Rebuscar (Scavenging)"; "shafted" -> "Armas de Asta (Shafted)"; "stealth" -> "Sigilo (Stealth)"; "thievery" -> "Latrocinio (Thievery)"; "unarmed" -> "Sin Armas / Puños"; else -> skill.name }, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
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
private fun CampaignNotesDialog(
    initialNotes: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var notes by remember(initialNotes) { mutableStateOf(initialNotes) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Bitácora de campaña") },
        text = {
            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Llaves, pistas, reliquias, eventos del dominio...") },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 320.dp)
            )
        },
        confirmButton = {
            Button(onClick = { onSave(notes) }) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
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
                    NumberField("Máx. ${stringResource(R.string.health)}", maxHp, { maxHp = it }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField("Máx. ${stringResource(R.string.toughness)}", maxTough, { maxTough = it }, Modifier.weight(1f))
                    NumberField("Máx. ${stringResource(R.string.aether)}", maxAether, { maxAether = it }, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField("Máx. ${stringResource(R.string.sanity)}", maxSanity, { maxSanity = it }, Modifier.weight(1f))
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
private fun CharacterSlotsDialog(
    slots: List<CharacterSlot>,
    activeId: String,
    onSelect: (String) -> Unit,
    onCreate: (String) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newCharName by remember { mutableStateOf("") }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Personajes (${slots.size})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    slots.forEach { slot ->
                        val isActive = slot.id == activeId
                        Surface(
                            onClick = { onSelect(slot.id) },
                            shape = MaterialTheme.shapes.small,
                            color = if (isActive) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = slot.state.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                                    )
                                    Text(
                                        text = "Nv ${slot.state.level} • HP ${slot.state.health}/${slot.state.maxHealth} • XP ${slot.state.xp}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                if (isActive) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Activo",
                                        modifier = Modifier.padding(end = 4.dp)
                                    )
                                }
                                if (slots.size > 1) {
                                    if (pendingDeleteId == slot.id) {
                                        TextButton(
                                            onClick = {
                                                onDelete(slot.id)
                                                pendingDeleteId = null
                                            }
                                        ) {
                                            Text("Borrar", color = MaterialTheme.colorScheme.error)
                                        }
                                    } else {
                                        IconButton(onClick = { pendingDeleteId = slot.id }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Eliminar")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newCharName,
                        onValueChange = { newCharName = it },
                        label = { Text("Nuevo personaje") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            onCreate(newCharName)
                            newCharName = ""
                        }
                    ) {
                        Text("Crear")
                    }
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
