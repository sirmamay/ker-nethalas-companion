package com.sirmamay.kernethalasv2.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.sirmamay.kernethalasv2.data.AssetRepository
import com.sirmamay.kernethalasv2.data.GameDataBundle
import com.sirmamay.kernethalasv2.data.LocalSessionStorage
import com.sirmamay.kernethalasv2.engine.CombatEngine
import com.sirmamay.kernethalasv2.engine.RuleSearchEngine
import com.sirmamay.kernethalasv2.engine.RuleSearchResult
import com.sirmamay.kernethalasv2.model.*
import com.sirmamay.kernethalasv2.data.ConditionCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import com.sirmamay.kernethalasv2.engine.ExplorationEngine

data class GuidedUiState(
    val isLoading: Boolean = true,
    val loadError: String? = null,
    val player: CharacterState = CharacterState.sirmamayPreset(),
    val houseRules: HouseRulesConfig = HouseRulesConfig(),
    val combat: CombatState? = null,
    val exploration: ExplorationState = ExplorationState(),
    val conditionSuggestions: List<String> = ConditionCatalog.quickConditions,
    val bestiary: List<CreatureData> = emptyList(),
    val tables: List<LookupTable> = emptyList(),
    val contextualChips: List<RuleSearchResult> = emptyList(),
    val searchQuery: String = "",
    val searchResults: List<RuleSearchResult> = emptyList(),
    val selectedRuleDetail: RuleSearchResult? = null
)

class GuidedCombatViewModel(application: Application) : AndroidViewModel(application) {

    private val assetRepo = AssetRepository(application.applicationContext)
    private val storage = LocalSessionStorage(application.applicationContext)

    private var dataBundle: GameDataBundle? = null
    private var searchEngine: RuleSearchEngine? = null

    private val _uiState = MutableStateFlow(GuidedUiState())
    val uiState: StateFlow<GuidedUiState> = _uiState.asStateFlow()

    init {
        loadAllData()
    }

    private fun loadAllData() {
        runCatching {
            val bundle = assetRepo.loadAll()
            dataBundle = bundle
            searchEngine = RuleSearchEngine(bundle.rulesIndex, bundle.references, bundle.manualChunks)

            val savedChar = storage.loadCharacter()
            val savedRules = storage.loadHouseRules()
            val savedCombat = storage.loadActiveCombat()?.copy(houseRules = savedRules)
            val savedExploration = storage.loadExploration()

            _uiState.value = GuidedUiState(
                isLoading = false,
                player = savedCombat?.player ?: savedChar,
                houseRules = savedRules,
                combat = savedCombat,
                exploration = savedExploration,
                conditionSuggestions = ConditionCatalog.extractFromAssets(bundle.rulesIndex, bundle.bestiary),
                bestiary = bundle.bestiary,
                tables = bundle.references.tables,
                contextualChips = computeContextualChips(savedCombat)
            )
        }.onFailure { err ->
            _uiState.update { it.copy(isLoading = false, loadError = "Error cargando assets: ${err.message}") }
        }
    }

    private fun computeContextualChips(combat: CombatState?): List<RuleSearchResult> {
        val engine = searchEngine ?: return emptyList()
        if (combat == null) {
            return engine.contextualRules(listOf("domain_mapping_loop", "breather_camp", "spoils_magic_items"))
        }
        val baseIds = when (combat.phase) {
            CombatPhase.INITIATIVE -> listOf("initiative_lead", "opposed_checks")
            CombatPhase.PLAYER_TURN, CombatPhase.PLAYER_ATTACK_CHECK -> listOf("opposed_checks", "crit_fumble", "hit_location")
            CombatPhase.ENEMY_ACTION_ROLL, CombatPhase.ENEMY_ATTACK_CHECK -> listOf("reactions", "opposed_checks", "defensive_moves")
            CombatPhase.DEFENSIVE_MOVE -> listOf("defensive_moves")
            CombatPhase.DAMAGE_RESOLUTION -> listOf("damage_armor_vuln", "hit_location", "toughness_health")
            CombatPhase.ON_DEATH_HOOK -> listOf("unstable_influence", "toughness_health")
            CombatPhase.VICTORY -> listOf("spoils_magic_items", "leveling_progression", "toughness_health")
            CombatPhase.DEFEAT -> listOf("toughness_health")
        }.toMutableList()

        if (combat.player.domainInfluenceHook == "ON_DEATH_ARCANE_D8" && "unstable_influence" !in baseIds) {
            baseIds.add("unstable_influence")
        }
        val activeTraits = combat.aliveEnemies.flatMap { it.creature.traits }.distinct()
        return engine.contextualRules(baseIds, traits = activeTraits, conditions = combat.player.activeConditions)
    }

    private fun commitCombat(next: CombatState?) {
        val nextPlayer = next?.player ?: _uiState.value.player
        storage.saveCharacter(nextPlayer)
        storage.saveActiveCombat(next)
        _uiState.update {
            it.copy(
                player = nextPlayer,
                combat = next,
                contextualChips = computeContextualChips(next)
            )
        }
    }

    fun startEncounter(creature: CreatureData, count: Int) {
        val cur = _uiState.value
        val list = List(count.coerceIn(1, 6)) { creature }
        val started = CombatEngine.startEncounter(cur.player, list, cur.houseRules)
        commitCombat(started)
    }

    fun closeEncounter() {
        commitCombat(null)
    }

    fun updateCombat(transform: (CombatState) -> CombatState) {
        val cur = _uiState.value.combat ?: return
        commitCombat(transform(cur))
    }

    fun undo() {
        val cur = _uiState.value.combat ?: return
        if (!cur.canUndo) return
        commitCombat(CombatEngine.undo(cur))
    }

    fun spendZealotReroll() {
        updateCombat { CombatEngine.spendZealotReroll(it) }
    }

    fun patchPlayer(note: String, transform: (CharacterState) -> CharacterState) {
        val curCombat = _uiState.value.combat
        if (curCombat != null) {
            commitCombat(CombatEngine.patchPlayer(curCombat, note, transform))
        } else {
            val updated = transform(_uiState.value.player)
            storage.saveCharacter(updated)
            _uiState.update { it.copy(player = updated) }
        }
    }

    fun updateHouseRules(newRules: HouseRulesConfig) {
        storage.saveHouseRules(newRules)
        val nextCombat = _uiState.value.combat?.copy(houseRules = newRules)
        if (nextCombat != null) storage.saveActiveCombat(nextCombat)
        _uiState.update { it.copy(houseRules = newRules, combat = nextCombat) }
    }

    fun updateSearchQuery(query: String) {
        val results = searchEngine?.search(query) ?: emptyList()
        _uiState.update { it.copy(searchQuery = query, searchResults = results) }
    }

    fun selectRuleDetail(item: RuleSearchResult?) {
        _uiState.update { it.copy(selectedRuleDetail = item) }
    }

    fun toggleDamageSlot(index: Int) {
        patchPlayer("Toggle slot #$index") { p ->
            if (index !in p.activeExtraDamageSlots.indices) return@patchPlayer p
            val updated = p.activeExtraDamageSlots.mapIndexed { i, slot ->
                if (i == index) slot.copy(enabled = !slot.enabled) else slot
            }
            val newSustained = updated.filter { it.enabled }.sumOf { it.sustainedCost }
            p.copy(activeExtraDamageSlots = updated, sustainedAether = newSustained)
        }
    }

    fun toggleCondition(conditionLabel: String) {
        patchPlayer("Estado $conditionLabel") { p ->
            val exists = p.activeConditions.any { it.equals(conditionLabel, ignoreCase = true) }
            val nextConds = if (exists) {
                p.activeConditions.filterNot { it.equals(conditionLabel, ignoreCase = true) }
            } else {
                p.activeConditions + conditionLabel
            }
            p.copy(activeConditions = nextConds)
        }
    }

    fun rollTensionDie(roll: Int, threshold: Int = 1) {
        val cur = _uiState.value
        val next = ExplorationEngine.stepTension(cur.exploration, roll, threshold)
        storage.saveExploration(next)
        _uiState.update { it.copy(exploration = next) }
    }

    fun enterExplorationRoom(tileName: String, tileId: String = "", tileFile: String? = null, lightCost: Int = 1) {
        val cur = _uiState.value
        val nextPlayer = if (lightCost > 0) {
            ExplorationEngine.consumeLightsource(cur.player, lightCost)
        } else {
            cur.player
        }
        val nextExploration = ExplorationEngine.enterRoom(cur.exploration, tileName, tileId, tileFile = tileFile, lightCost = lightCost)
        storage.saveCharacter(nextPlayer)
        storage.saveExploration(nextExploration)
        _uiState.update { it.copy(player = nextPlayer, exploration = nextExploration) }
    }
    fun triggerCombatFromExploration(creatureId: String, count: Int, lightCost: Int = 0) {
        val bundle = dataBundle ?: return
        val creature = bundle.bestiary.firstOrNull { it.id == creatureId }
            ?: bundle.bestiary.firstOrNull()
            ?: return
        val cur = _uiState.value
        val safeCount = count.coerceIn(1, 6)

        val playerForCombat = if (lightCost > 0) {
            ExplorationEngine.consumeLightsource(cur.player, lightCost)
        } else {
            cur.player
        }

        val started = CombatEngine.startEncounter(
            player = playerForCombat,
            creatures = List(safeCount) { creature },
            houseRules = cur.houseRules
        )

        val nextExploration = ExplorationEngine.prepareEncounter(cur.exploration, creature.id, safeCount)
        storage.saveExploration(nextExploration)
        commitCombat(started)
        _uiState.update { it.copy(exploration = nextExploration) }
    }

    fun getManualPageText(page: Int): String = searchEngine?.getManualPageText(page).orEmpty()

    fun findTable(tableId: String): LookupTable? = _uiState.value.tables.firstOrNull { it.id == tableId }
}
