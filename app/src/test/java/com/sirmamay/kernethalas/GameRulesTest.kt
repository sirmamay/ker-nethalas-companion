package com.sirmamay.kernethalas

import com.sirmamay.kernethalas.model.CampPlan
import com.sirmamay.kernethalas.model.CampSupplies
import com.sirmamay.kernethalas.model.CharacterState
import com.sirmamay.kernethalas.model.CombatDice
import com.sirmamay.kernethalas.model.GameRules
import com.sirmamay.kernethalas.model.UsageDie
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameRulesTest {

    @Test
    fun addXp_accumulatesAbove1000_withoutPrematureReset() {
        val base = CharacterState(level = 1, xp = 950)
        val after = GameRules.addXp(base, 100)
        assertEquals(1, after.level)
        assertEquals(1050, after.xp)
    }

    @Test
    fun addXp_neverDropsBelowZero() {
        val base = CharacterState(xp = 20)
        val after = GameRules.addXp(base, -50)
        assertEquals(0, after.xp)
    }

    @Test
    fun applyLevelUpBenefit_requires1000Xp() {
        val base = CharacterState(level = 1, xp = 999, abilityPoints = 0)
        val after = GameRules.applyLevelUpBenefit(base, "health_d4", d4Roll = 4)
        assertEquals(1, after.level)
        assertEquals(999, after.xp)
        assertEquals(0, after.abilityPoints)
    }

    @Test
    fun applyLevelUpBenefit_incrementsLevelSubtracts1000AndGrantsAbilityPoint() {
        val base = CharacterState(level = 1, xp = 1250, maxHealth = 12, health = 10, abilityPoints = 0)
        val after = GameRules.applyLevelUpBenefit(base, "health_d4", d4Roll = 3)
        assertEquals(2, after.level)
        assertEquals(250, after.xp)
        assertEquals(1, after.abilityPoints)
        assertEquals(15, after.maxHealth)
        assertEquals(13, after.health)
    }

    @Test
    fun applyLevelUpBenefit_skillPlus5_respectsNaturalCapOf80() {
        val base = CharacterState(
            xp = 1000,
            skills = CharacterState.defaultSkills().map {
                if (it.name == "Bladed Weapons") it.copy(value = 78) else it
            }
        )
        val after = GameRules.applyLevelUpBenefit(base, "skill_plus_5", selectedSkillName = "Bladed Weapons")
        val bladed = after.skills.first { it.name == "Bladed Weapons" }.value
        assertEquals(80, bladed)
    }

    @Test
    fun stepDownTensionDie_triggersGrowingDarknessAndResetsAtD4() {
        val base = CharacterState(
            tensionDie = UsageDie.D4,
            defaultTensionDie = UsageDie.D8,
            growingDarknessAlert = false
        )
        val after = GameRules.stepDownTensionDie(base)
        assertEquals(UsageDie.D8, after.tensionDie)
        assertTrue(after.growingDarknessAlert)
    }

    @Test
    fun stepDownDomainDie_switchesFromLairD12ChainToExitD8() {
        val base = CharacterState(domainDie = UsageDie.D4, lairFound = false)
        val afterLair = GameRules.stepDownDomainDie(base)
        assertTrue(afterLair.lairFound)
        assertEquals(UsageDie.D8, afterLair.domainDie)
        assertTrue(afterLair.domainEventAlert!!.contains("Guarida"))
    }

    @Test
    fun resolveCamp_withoutRationAndFailedCheck_dividesBenefitsBy4() {
        val base = CharacterState(
            health = 4, maxHealth = 12,
            toughness = 2, maxToughness = 18,
            sanity = 4, maxSanity = 12,
            exhaustion = 12,
            supplies = CampSupplies(rations = 0)
        )
        val plan = CampPlan(spendRation = true, restOnly = false)
        val after = GameRules.resolveCamp(base, plan, checkPassed = false, d4SanityRoll = 4)

        // missingToughness = 16 -> 16/4 = 4
        assertEquals(6, after.toughness)
        // baseHealthGain = 1 -> 1/4 = 0
        assertEquals(4, after.health)
        // d4Sanity = 4 -> 4/4 = 1
        assertEquals(5, after.sanity)
        // exhaustionRecovery = 10/4 = 2 -> 12 - 2 = 10
        assertEquals(10, after.exhaustion)
    }

    @Test
    fun combatDice_damageTable_boundariesMatchManual() {
        assertEquals(0, CombatDice.damageTableValue(1))
        assertEquals(1, CombatDice.damageTableValue(2))
        assertEquals(1, CombatDice.damageTableValue(4))
        assertEquals(2, CombatDice.damageTableValue(5))
        assertEquals(2, CombatDice.damageTableValue(7))
        assertEquals(3, CombatDice.damageTableValue(8))
        assertEquals(3, CombatDice.damageTableValue(9))
        assertEquals(4, CombatDice.damageTableValue(10))
        assertEquals(4, CombatDice.damageTableValue(15))
    }

    @Test
    fun legacyCharacterJson_deserializesSafelyWithDefaults() {
        val legacyJson = """{"name":"TestHero","level":2,"xp":400}"""
        val parser = Json { ignoreUnknownKeys = true }
        val state = parser.decodeFromString(CharacterState.serializer(), legacyJson)
        assertEquals("TestHero", state.name)
        assertEquals(2, state.level)
        assertEquals(400, state.xp)
        assertFalse(state.lairFound)
        assertEquals(UsageDie.D12, state.domainDie)
    }
}