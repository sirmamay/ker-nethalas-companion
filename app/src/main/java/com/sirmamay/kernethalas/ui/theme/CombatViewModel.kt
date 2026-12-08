package com.sirmamay.kernethalas.ui.theme

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.sirmamay.kernethalas.data.BestiaryRepository
import com.sirmamay.kernethalas.model.ActiveEnemy
import com.sirmamay.kernethalas.model.CombatDice
import com.sirmamay.kernethalas.model.CombatLogEntry
import com.sirmamay.kernethalas.model.CombatUiState
import com.sirmamay.kernethalas.model.CreatureData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class CombatViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = BestiaryRepository(application.applicationContext)
    private val _uiState = MutableStateFlow(CombatUiState())
    val uiState: StateFlow<CombatUiState> = _uiState.asStateFlow()

    init {
        loadBestiary()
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

    fun setHeroLevel(level: Int) {
        val clamped = level.coerceIn(1, 20)
        _uiState.update { state ->
            if (state.heroLevel == clamped) return@update state
            val updatedEnemies = state.activeEnemies.map { enemy ->
                val newMax = enemy.creature.scaledBaseHp(clamped)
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
        val safeCount = count.coerceIn(1, 12)
        _uiState.update { state ->
            val existingSame = state.activeEnemies.count { it.creature.id == creature.id }
            val hp = creature.scaledBaseHp(state.heroLevel)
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
            val msg = if (rollNote != null) {
                "Entran ${creature.name} ($rollNote) con $hp HP c/u."
            } else {
                "Entra ${if (safeCount > 1) "${safeCount}x " else ""}${creature.name} ($hp HP)."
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
        _uiState.update { state ->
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
        _uiState.update { state ->
            val updated = state.activeEnemies.map { enemy ->
                if (enemy.instanceId != instanceId) return@map enemy
                val newMax = (enemy.maxHp + delta).coerceAtLeast(1)
                val newCurrent = (enemy.currentHp + delta).coerceIn(0, newMax)
                enemy.copy(maxHp = newMax, currentHp = newCurrent)
            }
            state.copy(activeEnemies = updated)
        }
    }

    fun rollActionForEnemy(instanceId: String) {
        _uiState.update { state ->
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
                enemy.copy(lastRoll = com.sirmamay.kernethalas.model.RolledActionResult(die, matched))
            }
            state.copy(
                activeEnemies = updated,
                combatLog = logMsg?.let { prependLog(state, it) } ?: state.combatLog
            )
        }
    }

    fun rollActionsForAllAlive() {
        _uiState.update { state ->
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
                enemy.copy(lastRoll = com.sirmamay.kernethalas.model.RolledActionResult(die, matched))
            }
            state.copy(
                activeEnemies = updated,
                combatLog = (logs.reversed() + state.combatLog).take(40)
            )
        }
    }

    fun removeEnemy(instanceId: String) {
        _uiState.update { state ->
            state.copy(activeEnemies = state.activeEnemies.filterNot { it.instanceId == instanceId })
        }
    }

    fun nextRound() {
        _uiState.update { state ->
            val next = state.round + 1
            state.copy(
                round = next,
                combatLog = (listOf(CombatLogEntry(round = next, message = "— Inicia Ronda $next —")) + state.combatLog).take(40)
            )
        }
    }

    fun clearEncounter() {
        _uiState.update {
            it.copy(activeEnemies = emptyList(), round = 1, combatLog = emptyList())
        }
    }

    private fun prependLog(state: CombatUiState, message: String): List<CombatLogEntry> {
        return (listOf(CombatLogEntry(round = state.round, message = message)) + state.combatLog).take(40)
    }
}