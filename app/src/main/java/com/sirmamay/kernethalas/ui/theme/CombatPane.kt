package com.sirmamay.kernethalas.ui.theme

import androidx.compose.foundation.rememberScrollState
import com.sirmamay.kernethalas.model.EquippedArmorPiece
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sirmamay.kernethalas.model.ActiveEnemy
import com.sirmamay.kernethalas.model.CombatLogEntry
import com.sirmamay.kernethalas.model.CreatureData
import com.sirmamay.kernethalas.model.TraitReference
import com.sirmamay.kernethalas.model.ArmorZone
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore

private val TYPE_FILTERS = listOf("Todos", "Overseers", "Demon", "Undead", "Animal", "Humanoid")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CombatPane(
    modifier: Modifier = Modifier,
    combatViewModel: CombatViewModel = viewModel(),
    heroLevelExternal: Int? = null,
    traitsReference: List<TraitReference> = emptyList(),
    onOpenEndFight: (() -> Unit)? = null,
    onOpenSpoilsTable: (() -> Unit)? = null,
    mainHandLabel: String? = null,
    shieldName: String? = null,
    shieldIntegrity: Int = 0,
    shieldParry: Int = 0,
    armorPieces: List<EquippedArmorPiece> = emptyList(),
    beltQuickslots: List<String> = emptyList(),
    activePenaltiesSummary: String? = null,
    domainInfluenceBanner: String? = null,
    onAdjustShieldIntegrity: (Int) -> Unit = {},
    onAdjustArmorIntegrity: (ArmorZone, Int) -> Unit = { _, _ -> }
) {
    val state by combatViewModel.uiState.collectAsState()
    var showBestiarySheet by remember { mutableStateOf(false) }
    var showLog by remember { mutableStateOf(false) }
    var inspectedTrait by remember { mutableStateOf<Pair<String, String>?>(null) }

    LaunchedEffect(heroLevelExternal) {
        if (heroLevelExternal != null) {
            combatViewModel.setHeroLevel(heroLevelExternal)
        }
    }

    fun inspectTrait(traitName: String) {
        val baseName = traitName.substringBefore("(").trim()
        val match = traitsReference.firstOrNull {
            it.name.equals(traitName, ignoreCase = true) ||
                    it.name.equals(baseName, ignoreCase = true) ||
                    baseName.startsWith(it.name, ignoreCase = true)
        }
        val desc = match?.description
            ?: "Rasgo especial de criatura ($traitName). Aplica su efecto literal en combate."
        inspectedTrait = traitName to desc
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CombatHeaderCard(
            round = state.round,
            heroLevel = state.heroLevel,
            hasAliveEnemies = state.activeEnemies.any { it.isAlive },
            hasAnyEnemies = state.activeEnemies.isNotEmpty(),
            levelLockedExternally = heroLevelExternal != null,
            onLevelChange = combatViewModel::setHeroLevel,
            onAddClick = { showBestiarySheet = true },
            onRollAllD6 = combatViewModel::rollActionsForAllAlive,
            onNextRound = combatViewModel::nextRound,
            onClear = combatViewModel::clearEncounter
        )
        CombatGearQuickCard(
            mainHandLabel = mainHandLabel,
            shieldName = shieldName,
            shieldIntegrity = shieldIntegrity,
            shieldParry = shieldParry,
            armorPieces = armorPieces,
            beltQuickslots = beltQuickslots,
            onAdjustShieldIntegrity = onAdjustShieldIntegrity,
            onAdjustArmorIntegrity = onAdjustArmorIntegrity
        )
        CombatQuickGuideCard()
        if (!activePenaltiesSummary.isNullOrBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Text(
                    text = "⚠ $activePenaltiesSummary",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
        if (!domainInfluenceBanner.isNullOrBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                color = VioletAether.copy(alpha = 0.22f)
            ) {
                Text(
                    text = "👑 Influencia del Dominio: $domainInfluenceBanner",
                    style = MaterialTheme.typography.labelMedium,
                    color = AmberToughness,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        if (state.loadError != null) {
            Text(
                text = state.loadError ?: "",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        if (state.activeEnemies.isEmpty()) {
            EmptyEncounterCard(
                catalogCount = state.catalog.size,
                onOpenBestiary = { showBestiarySheet = true }
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(state.activeEnemies, key = { it.instanceId }) { enemy ->
                    ActiveEnemyCard(
                        enemy = enemy,
                        heroLevel = state.heroLevel,
                        onAdjustHp = { delta -> combatViewModel.adjustEnemyHp(enemy.instanceId, delta) },
                        onAdjustMaxHp = { delta -> combatViewModel.adjustEnemyMaxHp(enemy.instanceId, delta) },
                        onRollD6 = { combatViewModel.rollActionForEnemy(enemy.instanceId) },
                        onRollHitLoc = { combatViewModel.rollHitLocationForEnemy(enemy.instanceId) },
                        onTraitClick = ::inspectTrait,
                        onRemove = { combatViewModel.removeEnemy(enemy.instanceId) }
                    )
                }

                if (state.defeatedSpoils.isNotEmpty() || onOpenEndFight != null) {
                    item(key = "spoils_summary") {
                        SpoilsSummaryCard(
                            spoils = state.defeatedSpoils,
                            onOpenEndFight = onOpenEndFight,
                            onOpenSpoilsTable = onOpenSpoilsTable
                        )
                    }
                }

                if (state.combatLog.isNotEmpty()) {
                    item(key = "combat_log") {
                        CombatLogCard(
                            entries = state.combatLog,
                            expanded = showLog,
                            onToggle = { showLog = !showLog }
                        )
                    }
                }
            }
        }
    }

    if (showBestiarySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showBestiarySheet = false },
            sheetState = sheetState
        ) {
            BestiaryPickerSheet(
                creatures = state.filteredCatalog,
                searchQuery = state.searchQuery,
                selectedFilter = state.selectedFilter,
                heroLevel = state.heroLevel,
                coopScaling = state.coopScaling,
                onToggleCoopScaling = combatViewModel::setCoopScaling,
                onQueryChange = combatViewModel::updateSearchQuery,
                onFilterChange = combatViewModel::updateTypeFilter,
                onAddSingle = { creature ->
                    combatViewModel.addCreature(creature, count = 1)
                    showBestiarySheet = false
                },
                onAddRolled = { creature ->
                    combatViewModel.addCreatureRollingNumber(creature)
                    showBestiarySheet = false
                }
            )
        }
    }

    inspectedTrait?.let { (name, desc) ->
        AlertDialog(
            onDismissRequest = { inspectedTrait = null },
            title = { Text(name, fontWeight = FontWeight.Bold) },
            text = { Text(desc, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = { inspectedTrait = null }) { Text("Cerrar") }
            }
        )
    }
}

@Composable
private fun CombatHeaderCard(
    round: Int,
    heroLevel: Int,
    hasAliveEnemies: Boolean,
    hasAnyEnemies: Boolean,
    levelLockedExternally: Boolean,
    onLevelChange: (Int) -> Unit,
    onAddClick: () -> Unit,
    onRollAllD6: () -> Unit,
    onNextRound: () -> Unit,
    onClear: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Ronda $round",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Nivel PJ: $heroLevel",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!levelLockedExternally) {
                        OutlinedButton(
                            onClick = { onLevelChange(heroLevel - 1) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            enabled = heroLevel > 1
                        ) { Text("Nv -") }
                        Spacer(Modifier.width(4.dp))
                        OutlinedButton(
                            onClick = { onLevelChange(heroLevel + 1) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            enabled = heroLevel < 20
                        ) { Text("Nv +") }
                    }
                    if (hasAnyEnemies) {
                        IconButton(onClick = onClear) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reiniciar encuentro")
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onAddClick,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Enemigo", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                FilledTonalButton(
                    onClick = onRollAllD6,
                    enabled = hasAliveEnemies,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text("Turno D6", maxLines = 1)
                }

                OutlinedButton(
                    onClick = onNextRound,
                    enabled = hasAnyEnemies,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Text("+Ronda", maxLines = 1)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveEnemyCard(
    enemy: ActiveEnemy,
    heroLevel: Int,
    onAdjustHp: (Int) -> Unit,
    onAdjustMaxHp: (Int) -> Unit,
    onRollD6: () -> Unit,
    onRollHitLoc: () -> Unit,
    onTraitClick: (String) -> Unit,
    onRemove: () -> Unit
) {
    var showAllActions by remember(enemy.instanceId) { mutableStateOf(false) }
    val c = enemy.creature
    val hpFraction = (enemy.currentHp.toFloat() / enemy.maxHp.coerceAtLeast(1)).coerceIn(0f, 1f)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (enemy.isAlive) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = enemy.label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        textDecoration = if (enemy.isAlive) TextDecoration.None else TextDecoration.LineThrough
                    )
                    Text(
                        text = "${c.type} · ${c.pageRef}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(onClick = onRemove) {
                    Icon(Icons.Default.Delete, contentDescription = "Quitar enemigo")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (enemy.isAlive) "HP ${enemy.currentHp} / ${enemy.maxHp}" else "DERROTADO (0 / ${enemy.maxHp})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enemy.isAlive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedButton(
                        onClick = { onAdjustHp(-5) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) { Text("-5") }
                    OutlinedButton(
                        onClick = { onAdjustHp(-1) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) { Text("-1") }
                    OutlinedButton(
                        onClick = { onAdjustHp(+1) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) { Text("+1") }
                    TextButton(
                        onClick = { onAdjustMaxHp(+1) },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                    ) { Text("Max+") }
                }
            }

            LinearProgressIndicator(
                progress = { hpFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatBadge("CS", "${c.combatSkill}")
                StatBadge("AW", "${c.awareness}")
                StatBadge("EN", "${c.endurance}")
                StatBadge("AT", "${c.athletics}")
                StatBadge("MR", "${c.magicResistance}")
            }

            Text(
                text = "Armadura: ${c.armor}  ·  Impacto: ${c.hitLocation}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Traits clickeables
            if (c.traits.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    c.traits.forEach { trait ->
                        AssistChip(
                            onClick = { onTraitClick(trait) },
                            label = { Text(trait, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }

            if (c.levelAdaptationRaw.isNotBlank()) {
                val highlight = heroLevel >= 5
                Surface(
                    color = if (highlight) {
                        MaterialTheme.colorScheme.tertiaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    },
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Escalado: ${c.levelAdaptationRaw}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (highlight) {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            HorizontalDivider()

            // Botones de acción D6 + Hit Location D20
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (c.actions.isNotEmpty()) {
                    Button(
                        onClick = onRollD6,
                        enabled = enemy.isAlive,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text("Acción D6", maxLines = 1)
                    }
                }

                FilledTonalButton(
                    onClick = onRollHitLoc,
                    enabled = enemy.isAlive,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("Hit Loc D20", maxLines = 1)
                }

                Spacer(Modifier.weight(1f))

                if (c.actions.isNotEmpty()) {
                    TextButton(onClick = { showAllActions = !showAllActions }) {
                        Text(if (showAllActions) "Ocultar" else "D6 (${c.actions.size})")
                        Icon(
                            imageVector = if (showAllActions) {
                                Icons.Default.KeyboardArrowUp
                            } else {
                                Icons.Default.KeyboardArrowDown
                            },
                            contentDescription = null
                        )
                    }
                }
            }

            if (c.actions.isEmpty()) {
                Text(
                    text = "Sin tabla D6 (invocación/esbirro). Usa ataque básico con CS ${c.combatSkill}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Resultado de Hit Location D20
            enemy.lastHitLocation?.let { hit ->
                Surface(
                    color = if (hit.isWeakSpot) {
                        CrimsonAccent.copy(alpha = 0.28f)
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    },
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Impacto D20 = ${hit.dieRoll} · ${hit.bodyPart}" +
                                if (hit.isWeakSpot) "  ★ ¡CRÍTICO (Punto Débil)!" else "",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (hit.isWeakSpot) AmberToughness else MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            // Última acción D6 tirada
            enemy.lastRoll?.action?.let { act ->
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "D6 = ${enemy.lastRoll.dieRoll} · ${act.name}" +
                                    if (act.kind.isNotBlank()) " (${act.kind})" else "",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = act.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            if (showAllActions) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    c.actions.forEach { act ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text(
                                    text = "[${act.roll}] ${act.name}" +
                                            if (act.kind.isNotBlank()) " (${act.kind})" else "",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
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
}

@Composable
private fun StatBadge(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SpoilsSummaryCard(
    spoils: List<Pair<String, String>>,
    onOpenEndFight: (() -> Unit)?,
    onOpenSpoilsTable: (() -> Unit)?
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (spoils.isNotEmpty()) {
                Text(
                    text = "Botín pendiente (Spoils)",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                spoils.forEach { (enemyName, loot) ->
                    Text(
                        text = "• $enemyName: $loot",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
            if (onOpenEndFight != null || onOpenSpoilsTable != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (onOpenEndFight != null) {
                        Button(
                            onClick = onOpenEndFight,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("Fin de Pelea (D4)", maxLines = 1)
                        }
                    }
                    if (onOpenSpoilsTable != null) {
                        OutlinedButton(
                            onClick = onOpenSpoilsTable,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text("Abrir Spoils", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CombatLogCard(
    entries: List<CombatLogEntry>,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Bitácora (${entries.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                TextButton(onClick = onToggle) {
                    Text(if (expanded) "Ocultar" else "Ver")
                }
            }
            if (expanded) {
                entries.take(15).forEach { log ->
                    Text(
                        text = "[R${log.round}] ${log.message}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyEncounterCard(
    catalogCount: Int,
    onOpenBestiary: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Sin encuentro activo",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "$catalogCount fichas cargadas del bestiario. Añade criaturas o invocaciones para llevar HP, armadura y acciones D6.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(onClick = onOpenBestiary) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Abrir Bestiario")
            }
        }
    }
}
@Composable
private fun CombatGearQuickCard(
    mainHandLabel: String?,
    shieldName: String?,
    shieldIntegrity: Int,
    shieldParry: Int,
    armorPieces: List<EquippedArmorPiece>,
    beltQuickslots: List<String>,
    onAdjustShieldIntegrity: (Int) -> Unit,
    onAdjustArmorIntegrity: (ArmorZone, Int) -> Unit
) {
    val hasShield = !shieldName.isNullOrBlank() || shieldIntegrity > 0
    val headerText = buildList {
        mainHandLabel?.let { add("Arma: $it") }
        if (beltQuickslots.isNotEmpty()) {
            add("Cinturón: ${beltQuickslots.joinToString(", ")}")
        }
    }.joinToString(" · ")

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = headerText.ifBlank {
                    if (hasShield || armorPieces.isNotEmpty()) "Defensa equipada (usa - / + al recibir golpes)"
                    else "Sin arma, escudo ni armadura equipados"
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium
            )

            if (hasShield || armorPieces.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (hasShield) {
                        GearIntegrityChip(
                            title = "${shieldName ?: "Escudo"} (P+$shieldParry)",
                            valueText = "INT $shieldIntegrity",
                            isBroken = shieldIntegrity <= 0,
                            onMinus = { onAdjustShieldIntegrity(-1) },
                            onPlus = { onAdjustShieldIntegrity(1) }
                        )
                    }
                    armorPieces.forEach { piece ->
                        GearIntegrityChip(
                            title = "${piece.zone.label} +${piece.protection}",
                            valueText = "${piece.currentIntegrity}/${piece.maxIntegrity}",
                            isBroken = piece.currentIntegrity <= 0,
                            onMinus = { onAdjustArmorIntegrity(piece.zone, -1) },
                            onPlus = { onAdjustArmorIntegrity(piece.zone, 1) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GearIntegrityChip(
    title: String,
    valueText: String,
    isBroken: Boolean,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (isBroken) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = valueText,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isBroken) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                )
            }
            FilledTonalButton(
                onClick = onMinus,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(32.dp)
            ) {
                Text("-")
            }
            FilledTonalButton(
                onClick = onPlus,
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(32.dp)
            ) {
                Text("+")
            }
        }
    }
}
@Composable
private fun BestiaryPickerSheet(
    creatures: List<CreatureData>,
    searchQuery: String,
    selectedFilter: String,
    heroLevel: Int,
    coopScaling: Boolean,
    onToggleCoopScaling: (Boolean) -> Unit,
    onQueryChange: (String) -> Unit,
    onFilterChange: (String) -> Unit,
    onAddSingle: (CreatureData) -> Unit,
    onAddRolled: (CreatureData) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Bestiario (${creatures.size})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            FilterChip(
                selected = coopScaling,
                onClick = { onToggleCoopScaling(!coopScaling) },
                label = { Text(if (coopScaling) "Co-op x2 ✓" else "Co-op x2", style = MaterialTheme.typography.labelSmall) }
            )
        }
        if (coopScaling) {
            Text(
                text = "Regla Co-op (p. 81): duplica HP y cantidad de enemigos normales (los Overseers solo duplican HP) y ganan +1 activación por jugador.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Buscar por nombre, tipo o rasgo...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Default.Close, contentDescription = "Limpiar")
                    }
                }
            }
        )

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(TYPE_FILTERS) { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { onFilterChange(filter) },
                    label = { Text(filter) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height(420.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(creatures, key = { it.id }) { creature ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = creature.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${creature.type} · HP ${creature.scaledBaseHp(heroLevel)} · CS ${creature.combatSkill} · Cant: ${creature.number}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (creature.hasVariableNumber) {
                                FilledTonalButton(
                                    onClick = { onAddRolled(creature) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(creature.number, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Button(
                                onClick = { onAddSingle(creature) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("+1", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CombatQuickGuideCard() {
    var expanded by remember { mutableStateOf(false) }

    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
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
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
            if (expanded) {
                Text(
                    text = "1. Quién empieza (Sorpresa): Compara tu Percepción/Sigilo (D100) contra la Awareness del enemigo. En combate normal actúas tú primero, salvo que te sorprendan o el enemigo tenga Swift.\n" +
                        "2. Tu turno (2 Acciones): Para atacar, tira 1D100 físico y saca igual o menor a tu Habilidad de arma (si sacas dobles 11, 22, 33… márcala en Habilidades). Si aciertas, usa Zona D20 (Punto Débil = Crítico), tira el daño del arma (usualmente D6), resta su Armadura y baja su HP.\n" +
                        "3. Turno del enemigo: Toca 'Acción D6' (o tira tu D6) para ver qué hace. Si te ataca, puedes usar una Reacción con D100 de Esquivar (Dodge) o Parar (Parry). El daño entra primero a tu Aguante (Toughness); al llegar a 0 pasa a Salud (Health). Si golpea tu armadura o escudo, baja -1 de Integridad arriba.\n" +
                        "4. Al ganar: Toca 'Fin de Pelea (D4)' para recuperar Aguante, suma tu XP y abre Botín (Spoils).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
        }
    }
}
