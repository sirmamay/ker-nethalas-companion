package com.sirmamay.kernethalas.ui.theme

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import com.sirmamay.kernethalas.data.BestiaryRepository
import com.sirmamay.kernethalas.model.ActiveEnemy
import com.sirmamay.kernethalas.model.CombatDice
import com.sirmamay.kernethalas.model.CombatLogEntry
import com.sirmamay.kernethalas.model.CombatSavedState
import com.sirmamay.kernethalas.model.CombatUiState
import com.sirmamay.kernethalas.model.CreatureData
import com.sirmamay.kernethalas.model.HitLocationTables
import com.sirmamay.kernethalas.model.RolledActionResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class CombatViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = BestiaryRepository(application.applicationContext)
    private val prefs = application.getSharedPreferences("ker_nethalas_combat_state", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true }

    private val _uiState = MutableStateFlow(loadSavedUiState())
    val uiState: StateFlow<CombatUiState> = _uiState.asStateFlow()

    init {
        loadBestiary()
    }

    private fun loadSavedUiState(): CombatUiState {
        val raw = prefs.getString("encounter_json", null) ?: return CombatUiState()
        val saved = runCatching { json.decodeFromString<CombatSavedState>(raw) }.getOrNull()
            ?: return CombatUiState()
        return CombatUiState(
            activeEnemies = saved.activeEnemies,
            round = saved.round.coerceAtLeast(1),
            combatLog = saved.combatLog
        )
    }

    private fun updateAndPersist(transform: (CombatUiState) -> CombatUiState) {
        _uiState.update { current ->
            val updated = transform(current)
            val payload = CombatSavedState(
                activeEnemies = updated.activeEnemies,
                round = updated.round,
                combatLog = updated.combatLog
            )
            runCatching { json.encodeToString(payload) }.getOrNull()?.let { encoded ->
                prefs.edit().putString("encounter_json", encoded).apply()
            }
            updated
        }
    }

    private fun loadBestiary() {
        repository.loadCreatures()
            .onSuccess { list ->
                _uiState.update { it.copy(catalog = list, loadError = null) }
            }
            .onFailure { err ->
                _uiState.update {
                    it.copy(loadError = "No se pudo leer bestiary.json: ${err.message}")
                }
            }
    }

    fun setCoopScaling(enabled: Boolean) {
        _uiState.update { it.copy(coopScaling = enabled) }
    }

    fun setHeroLevel(level: Int) {
        val clamped = level.coerceIn(1, 20)
        updateAndPersist { state ->
            if (state.heroLevel == clamped) return@updateAndPersist state
            val hpMult = if (state.coopScaling) 2 else 1
            val updatedEnemies = state.activeEnemies.map { enemy ->
                val newMax = enemy.creature.scaledBaseHp(clamped) * hpMult
                val delta = newMax - enemy.maxHp
                val newCurrent = if (enemy.isAlive) {
                    (enemy.currentHp + delta).coerceIn(1, newMax)
                } else {
                    0
                }
                enemy.copy(maxHp = newMax, currentHp = newCurrent)
            }
            state.copy(heroLevel = clamped, activeEnemies = updatedEnemies)
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun updateTypeFilter(filter: String) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun addCreature(creature: CreatureData, count: Int = 1, rollNote: String? = null) {
        updateAndPersist { state ->
            val coop = state.coopScaling
            val finalCount = if (coop && !creature.isOverseer) count * 2 else count
            val safeCount = finalCount.coerceIn(1, 20)
            val existingSame = state.activeEnemies.count { it.creature.id == creature.id }
            val hp = creature.scaledBaseHp(state.heroLevel) * (if (coop) 2 else 1)
            val newOnes = (1..safeCount).map { idx ->
                val num = existingSame + idx
                val label = if (safeCount == 1 && existingSame == 0) {
                    creature.name
                } else {
                    "${creature.name} #$num"
                }
                ActiveEnemy(
                    creature = creature,
                    label = label,
                    maxHp = hp,
                    currentHp = hp
                )
            }
            val coopTag = if (coop) " [Co-op x2]" else ""
            val msg = if (rollNote != null) {
                "Entran ${safeCount}x ${creature.name} ($rollNote)$coopTag con $hp HP c/u."
            } else {
                "Entra ${if (safeCount > 1) "${safeCount}x " else ""}${creature.name}$coopTag ($hp HP)."
            }
            state.copy(
                activeEnemies = state.activeEnemies + newOnes,
                combatLog = prependLog(state, msg)
            )
        }
    }

    fun addCreatureRollingNumber(creature: CreatureData) {
        val (count, note) = CombatDice.rollNumberExpression(creature.number)
        addCreature(creature, count = count, rollNote = note)
    }

    fun adjustEnemyHp(instanceId: String, delta: Int) {
        updateAndPersist { state ->
            var defeatMsg: String? = null
            val updated = state.activeEnemies.map { enemy ->
                if (enemy.instanceId != instanceId) return@map enemy
                val nextHp = (enemy.currentHp + delta).coerceIn(0, enemy.maxHp)
                if (enemy.isAlive && nextHp == 0) {
                    defeatMsg = "${enemy.label} derrotado."
                }
                enemy.copy(currentHp = nextHp)
            }
            state.copy(
                activeEnemies = updated,
                combatLog = defeatMsg?.let { prependLog(state, it) } ?: state.combatLog
            )
        }
    }

    fun adjustEnemyMaxHp(instanceId: String, delta: Int) {
        updateAndPersist { state ->
            val updated = state.activeEnemies.map { enemy ->
                if (enemy.instanceId != instanceId) return@map enemy
                val newMax = (enemy.maxHp + delta).coerceAtLeast(1)
                val newCurrent = (enemy.currentHp + delta).coerceIn(0, newMax)
                enemy.copy(maxHp = newMax, currentHp = newCurrent)
            }
            state.copy(activeEnemies = updated)
        }
    }

    fun rollHitLocationForEnemy(instanceId: String) {
        updateAndPersist { state ->
            var logMsg: String? = null
            val updated = state.activeEnemies.map { enemy ->
                if (enemy.instanceId != instanceId) return@map enemy
                val result = HitLocationTables.rollFor(enemy.creature.hitLocation)
                val critTag = if (result.isWeakSpot) " ¡CRÍTICO (Punto Débil)!" else ""
                logMsg = "Impacto a ${enemy.label} [D20=${result.dieRoll}] → ${result.bodyPart}$critTag"
                enemy.copy(lastHitLocation = result)
            }
            state.copy(
                activeEnemies = updated,
                combatLog = logMsg?.let { prependLog(state, it) } ?: state.combatLog
            )
        }
    }

    fun rollActionForEnemy(instanceId: String) {
        updateAndPersist { state ->
            var logMsg: String? = null
            val updated = state.activeEnemies.map { enemy ->
                if (enemy.instanceId != instanceId) return@map enemy
                val die = CombatDice.rollD6()
                val matched = enemy.creature.actions.firstOrNull { die in it.min..it.max }
                logMsg = if (matched != null) {
                    "${enemy.label} tira D6=$die → ${matched.name} (${matched.kind.ifBlank { "Especial" }})"
                } else {
                    "${enemy.label} (esbirro) ataca con CS ${enemy.creature.combatSkill}"
                }
                enemy.copy(lastRoll = RolledActionResult(die, matched))
            }
            state.copy(
                activeEnemies = updated,
                combatLog = logMsg?.let { prependLog(state, it) } ?: state.combatLog
            )
        }
    }

    fun rollActionsForAllAlive() {
        updateAndPersist { state ->
            val logs = mutableListOf<CombatLogEntry>()
            val updated = state.activeEnemies.map { enemy ->
                if (!enemy.isAlive) return@map enemy
                val die = CombatDice.rollD6()
                val matched = enemy.creature.actions.firstOrNull { die in it.min..it.max }
                val text = if (matched != null) {
                    "${enemy.label} [D6=$die] → ${matched.name}"
                } else {
                    "${enemy.label} → Ataque base (CS ${enemy.creature.combatSkill})"
                }
                logs.add(CombatLogEntry(round = state.round, message = text))
                enemy.copy(lastRoll = RolledActionResult(die, matched))
            }
            state.copy(
                activeEnemies = updated,
                combatLog = (logs.reversed() + state.combatLog).take(40)
            )
        }
    }

    fun removeEnemy(instanceId: String) {
        updateAndPersist { state ->
            state.copy(activeEnemies = state.activeEnemies.filterNot { it.instanceId == instanceId })
        }
    }

    fun nextRound() {
        updateAndPersist { state ->
            val next = state.round + 1
            state.copy(
                round = next,
                combatLog = (listOf(CombatLogEntry(round = next, message = "— Inicia Ronda $next —")) + state.combatLog).take(40)
            )
        }
    }

    fun clearEncounter() {
        updateAndPersist {
            it.copy(activeEnemies = emptyList(), round = 1, combatLog = emptyList())
        }
    }

    private fun prependLog(state: CombatUiState, message: String): List<CombatLogEntry> {
        return (listOf(CombatLogEntry(round = state.round, message = message)) + state.combatLog).take(40)
    }

    fun applyCoopCombatState(saved: CombatSavedState) {
        updateAndPersist { current ->
            current.copy(
                activeEnemies = saved.activeEnemies,
                round = saved.round.coerceAtLeast(1),
                combatLog = saved.combatLog
            )
        }
    }
}
