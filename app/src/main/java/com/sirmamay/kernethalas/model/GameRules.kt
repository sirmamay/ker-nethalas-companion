package com.sirmamay.kernethalas.model

/**
 * Reglas puras y deterministas de Ker Nethalas (edición original).
 * Sin dependencias de Android ni estado global, aptas para pruebas unitarias en JVM.
 */
object GameRules {

    fun addXp(state: CharacterState, amount: Int): CharacterState {
        return state.copy(xp = (state.xp + amount).coerceAtLeast(0))
    }

    /**
     * Aplica un beneficio al subir de nivel.
     * Los valores aleatorios (d4Roll, d6Roll) se inyectan como parámetros para mantener determinismo en tests.
     */
    fun applyLevelUpBenefit(
        state: CharacterState,
        benefitKey: String,
        selectedSkillName: String? = null,
        d4Roll: Int = 1,
        d6Roll: Int = 1
    ): CharacterState {
        if (state.xp < 1000) return state
        val nextXp = state.xp - 1000
        val nextPoints = state.abilityPoints + 1
        val safeD4 = d4Roll.coerceIn(1, 4)
        val safeD6 = d6Roll.coerceIn(1, 6)

        val updated = when (benefitKey) {
            "health_d4" -> state.copy(
                maxHealth = state.maxHealth + safeD4,
                health = state.health + safeD4
            )
            "toughness_d6" -> state.copy(
                maxToughness = state.maxToughness + safeD6,
                toughness = state.toughness + safeD6
            )
            "sanity_d4" -> state.copy(
                maxSanity = state.maxSanity + safeD4,
                sanity = state.sanity + safeD4
            )
            "aether_d6" -> state.copy(
                maxAether = state.maxAether + safeD6,
                aether = state.aether + safeD6
            )
            "exhaustion_res" -> state.copy(
                exhaustionResistance = state.exhaustionResistance + 1
            )
            "magic_res_10" -> state.copy(
                magicResistance = state.magicResistance + 10
            )
            "skill_plus_5" -> {
                val target = selectedSkillName?.trim().orEmpty()
                if (target.isBlank()) state
                else state.copy(
                    skills = state.skills.map { sk ->
                        if (sk.name.equals(target, ignoreCase = true)) {
                            sk.copy(value = (sk.value + 5).coerceAtMost(80))
                        } else sk
                    }
                )
            }
            else -> state
        }

        return updated.copy(
            level = state.level + 1,
            xp = nextXp,
            abilityPoints = nextPoints
        )
    }

    fun stepDownTensionDie(state: CharacterState): CharacterState {
        val next = state.tensionDie.stepDown()
        return if (next == null) {
            state.copy(tensionDie = state.defaultTensionDie, growingDarknessAlert = true)
        } else {
            state.copy(tensionDie = next, growingDarknessAlert = false)
        }
    }

    fun stepDownDomainDie(state: CharacterState): CharacterState {
        val next = state.domainDie.stepDown()
        return if (next != null) {
            state.copy(domainDie = next, domainEventAlert = null)
        } else if (!state.lairFound) {
            state.copy(
                domainDie = UsageDie.D8,
                lairFound = true,
                domainEventAlert = "¡Guarida del Overseer encontrada! El dado cambia ahora a Dado de Salida (D8) en cada sala o pasillo nuevo."
            )
        } else {
            state.copy(
                domainDie = UsageDie.D8,
                domainEventAlert = "¡Salida del Dominio encontrada! Puedes pasar al siguiente Dominio (+50 XP) o seguir explorando."
            )
        }
    }

    fun resolveCamp(
        state: CharacterState,
        plan: CampPlan,
        checkPassed: Boolean,
        d4SanityRoll: Int
    ): CharacterState {
        val hasRation = plan.spendRation && state.supplies.rations > 0
        val divisor = (if (!checkPassed) 2 else 1) * (if (!hasRation) 2 else 1)

        val missingToughness = (state.maxToughness - state.toughness).coerceAtLeast(0)
        val regainedToughness = missingToughness / divisor
        val baseHealthGain = 1 + if (plan.restOnly) 1 else 0
        val regainedHealth = baseHealthGain / divisor
        val regainedSanity = d4SanityRoll.coerceIn(1, 4) / divisor
        val baseExhaustionRecovery = 10 / divisor

        val newExhaustion = (state.exhaustion + plan.exhaustionDelta - baseExhaustionRecovery)
            .coerceAtLeast(0)

        val s = state.supplies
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

        return state.copy(
            toughness = (state.toughness + regainedToughness).coerceAtMost(state.maxToughness),
            health = (state.health + regainedHealth).coerceAtMost(state.maxHealth),
            sanity = (state.sanity + regainedSanity).coerceAtMost(state.maxSanity),
            exhaustion = newExhaustion,
            supplies = updatedSupplies
        )
    }
}