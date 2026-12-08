package com.sirmamay.kernethalas.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.sirmamay.kernethalas.data.CharacterStorage
import com.sirmamay.kernethalas.model.CampPlan
import com.sirmamay.kernethalas.model.CharacterState
import com.sirmamay.kernethalas.model.UsageDie
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class KerNethalasViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = CharacterStorage(application)

    private val _state = MutableStateFlow(storage.load())
    val state: StateFlow<CharacterState> = _state.asStateFlow()

    private val _campPlan = MutableStateFlow(CampPlan())
    val campPlan: StateFlow<CampPlan> = _campPlan.asStateFlow()

    private fun updateAndSave(transform: (CharacterState) -> CharacterState) {
        _state.update { current ->
            val updated = transform(current)
            storage.save(updated)
            updated
        }
    }

    fun adjustHealth(delta: Int) = updateAndSave {
        it.copy(health = (it.health + delta).coerceIn(0, it.maxHealth))
    }

    fun adjustToughness(delta: Int) = updateAndSave {
        it.copy(toughness = (it.toughness + delta).coerceIn(0, it.maxToughness))
    }

    fun adjustAether(delta: Int) = updateAndSave {
        it.copy(aether = (it.aether + delta).coerceIn(0, it.effectiveMaxAether))
    }

    fun adjustSustainedAether(delta: Int) = updateAndSave {
        val nextSustained = (it.sustainedAether + delta).coerceIn(0, it.maxAether)
        val nextCap = (it.maxAether - nextSustained).coerceAtLeast(0)
        it.copy(sustainedAether = nextSustained, aether = it.aether.coerceAtMost(nextCap))
    }

    fun adjustSanity(delta: Int) = updateAndSave {
        it.copy(sanity = (it.sanity + delta).coerceIn(0, it.maxSanity))
    }

    fun adjustExhaustion(delta: Int) = updateAndSave {
        it.copy(exhaustion = (it.exhaustion + delta).coerceAtLeast(0))
    }

    fun adjustLightsource(delta: Int) = updateAndSave {
        it.copy(lightsource = (it.lightsource + delta).coerceIn(0, it.maxLightsource))
    }

    fun toggleThickDarkness(enabled: Boolean) = updateAndSave {
        it.copy(thickDarknessActive = enabled)
    }

    fun addXp(amount: Int) = updateAndSave {
        val total = it.xp + amount
        if (total >= 1000) {
            it.copy(level = it.level + 1, xp = total - 1000)
        } else {
            it.copy(xp = total.coerceAtLeast(0))
        }
    }

    fun enterNewRoom() = updateAndSave {
        val lightCost = if (it.thickDarknessActive) 2 else 1
        it.copy(
            aether = it.effectiveMaxAether,
            lightsource = (it.lightsource - lightCost).coerceAtLeast(0)
        )
    }

    fun finishFight(d4PhysicalRoll: Int) = updateAndSave {
        it.copy(toughness = (it.toughness + d4PhysicalRoll.coerceIn(1, 4)).coerceAtMost(it.maxToughness))
    }

    fun stepDownTensionDie() = updateAndSave {
        val next = it.tensionDie.stepDown()
        if (next == null) {
            it.copy(tensionDie = it.defaultTensionDie, growingDarknessAlert = true)
        } else {
            it.copy(tensionDie = next, growingDarknessAlert = false)
        }
    }

    fun resetTensionDie() = updateAndSave {
        it.copy(tensionDie = it.defaultTensionDie, growingDarknessAlert = false)
    }

    fun dismissGrowingDarknessAlert() = updateAndSave {
        it.copy(growingDarknessAlert = false)
    }

    fun stepDownDomainDie() = updateAndSave {
        val next = it.domainDie.stepDown() ?: UsageDie.D10
        it.copy(domainDie = next)
    }

    fun takeABreather(d10PhysicalRoll: Int) = updateAndSave {
        val nextDie = it.tensionDie.stepDown()
        val triggeredDarkness = nextDie == null
        it.copy(
            toughness = (it.toughness + d10PhysicalRoll.coerceIn(1, 10)).coerceAtMost(it.maxToughness),
            health = (it.health + 1).coerceAtMost(it.maxHealth),
            exhaustion = (it.exhaustion - 2).coerceAtLeast(0),
            lightsource = (it.lightsource - 5).coerceAtLeast(0),
            tensionDie = nextDie ?: it.defaultTensionDie,
            growingDarknessAlert = triggeredDarkness || it.growingDarknessAlert
        )
    }

    fun adjustSkill(skillId: String, delta: Int) = updateAndSave { state ->
        state.copy(
            skills = state.skills.map {
                if (it.id == skillId) it.copy(value = (it.value + delta).coerceIn(0, 120)) else it
            }
        )
    }

    fun toggleSkillDoubleMark(skillId: String) = updateAndSave { state ->
        state.copy(
            skills = state.skills.map {
                if (it.id == skillId) it.copy(markedForImprovement = !it.markedForImprovement) else it
            }
        )
    }

    fun updateCampPlan(transform: (CampPlan) -> CampPlan) {
        _campPlan.update(transform)
    }

    fun adjustSupplies(
        rations: Int = 0,
        crafting: Int = 0,
        cooking: Int = 0,
        bandages: Int = 0
    ) = updateAndSave {
        val s = it.supplies
        it.copy(
            supplies = s.copy(
                rations = (s.rations + rations).coerceAtLeast(0),
                craftingSupplies = (s.craftingSupplies + crafting).coerceAtLeast(0),
                cookingIngredients = (s.cookingIngredients + cooking).coerceAtLeast(0),
                bandages = (s.bandages + bandages).coerceAtLeast(0)
            )
        )
    }

    fun resolveCamp(checkPassed: Boolean, d4SanityPhysicalRoll: Int) {
        val plan = _campPlan.value
        updateAndSave { current ->
            val hasRation = plan.spendRation && current.supplies.rations > 0
            val divisor = (if (!checkPassed) 2 else 1) * (if (!hasRation) 2 else 1)

            val missingToughness = (current.maxToughness - current.toughness).coerceAtLeast(0)
            val regainedToughness = missingToughness / divisor
            val baseHealthGain = 1 + if (plan.restOnly) 1 else 0
            val regainedHealth = baseHealthGain / divisor
            val regainedSanity = d4SanityPhysicalRoll.coerceIn(1, 4) / divisor
            val baseExhaustionRecovery = 10 / divisor

            val newExhaustion = (current.exhaustion + plan.exhaustionDelta - baseExhaustionRecovery)
                .coerceAtLeast(0)

            val s = current.supplies
            val updatedSupplies = if (plan.restOnly) {
                s.copy(rations = if (hasRation) s.rations - 1 else s.rations)
            } else {
                s.copy(
                    rations = ((if (hasRation) s.rations - 1 else s.rations) + plan.cookCount).coerceAtLeast(0),
                    craftingSupplies = (s.craftingSupplies - plan.requiredCraftingSupplies).coerceAtLeast(0),
                    cookingIngredients = (s.cookingIngredients - plan.cookCount).coerceAtLeast(0),
                    bandages = (s.bandages - plan.healConditionsCount + plan.craftBandagesCount).coerceAtLeast(0),
                    lampOil = s.lampOil + plan.craftLampOilCount,
                    torches = s.torches + plan.craftTorchesCount,
                    ritualIngredients = s.ritualIngredients + plan.craftRitualCount
                )
            }

            current.copy(
                toughness = (current.toughness + regainedToughness).coerceAtMost(current.maxToughness),
                health = (current.health + regainedHealth).coerceAtMost(current.maxHealth),
                sanity = (current.sanity + regainedSanity).coerceAtMost(current.maxSanity),
                exhaustion = newExhaustion,
                supplies = updatedSupplies
            )
        }
        _campPlan.value = CampPlan()
    }
}