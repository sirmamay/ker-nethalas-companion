package com.sirmamay.kernethalasv2.engine

import com.sirmamay.kernethalasv2.model.*

data class HitLocationOutcome(
    val dieRoll: Int,
    val labelEs: String,
    val zoneKey: String,
    val englishName: String,
    val isWeakSpot: Boolean
)

enum class CheckTier { CRITICAL_SUCCESS, SUCCESS, FAILURE, FUMBLE }

data class CheckEvaluation(
    val rawRoll: Int,
    val effectiveRoll: Int,
    val target: Int,
    val tier: CheckTier
) {
    val passed: Boolean get() = tier == CheckTier.CRITICAL_SUCCESS || tier == CheckTier.SUCCESS
}

enum class OpposedWinner { ATTACKER, DEFENDER, NEITHER }

data class OpposedEvaluation(
    val attacker: CheckEvaluation,
    val defender: CheckEvaluation,
    val winner: OpposedWinner,
    val triggersDefensiveMove: Boolean,
    val isCriticalHit: Boolean,
    val explanation: String
)

object CombatEngine {

    private const val MAX_UNDO_DEPTH = 40

    // =========================================================================
    // 1. PURE RULES PRIMITIVES (pp. 64, 67, 69, 70-72)
    // =========================================================================

    fun damageTableValue(dieRoll: Int): Int = when {
        dieRoll <= 1 -> 0
        dieRoll <= 4 -> 1
        dieRoll <= 7 -> 2
        dieRoll <= 9 -> 3
        else -> 4
    }

    fun isDoubles(roll: Int): Boolean = roll == 100 || (roll in 11..99 && roll % 11 == 0)

    fun applyRollMode(rawRoll: Int, mode: RollModifierMode): Int {
        val clamped = rawRoll.coerceIn(1, 100)
        if (mode == RollModifierMode.NORMAL || clamped == 100) return clamped
        val tens = clamped / 10
        val ones = clamped % 10
        val flipped = (ones * 10 + tens).let { if (it == 0) 100 else it }
        return when (mode) {
            RollModifierMode.ADVANTAGE -> minOf(clamped, flipped)
            RollModifierMode.DISADVANTAGE -> maxOf(clamped, flipped)
            RollModifierMode.NORMAL -> clamped
        }
    }

    fun evaluateCheck(rawRoll: Int, target: Int, mode: RollModifierMode = RollModifierMode.NORMAL): CheckEvaluation {
        val effRoll = applyRollMode(rawRoll, mode)
        val doubles = isDoubles(effRoll)
        val passed = effRoll <= target && effRoll != 100
        val tier = when {
            passed && doubles -> CheckTier.CRITICAL_SUCCESS
            passed -> CheckTier.SUCCESS
            !passed && doubles -> CheckTier.FUMBLE
            else -> CheckTier.FAILURE
        }
        return CheckEvaluation(rawRoll = rawRoll, effectiveRoll = effRoll, target = target, tier = tier)
    }

    fun evaluateOpposedCombat(
        attackerRoll: Int,
        attackerSkill: Int,
        defenderRoll: Int,
        defenderSkill: Int,
        attackerMode: RollModifierMode = RollModifierMode.NORMAL,
        defenderMode: RollModifierMode = RollModifierMode.NORMAL,
        houseRules: HouseRulesConfig = HouseRulesConfig()
    ): OpposedEvaluation {
        val att = evaluateCheck(attackerRoll, attackerSkill, attackerMode)
        val def = evaluateCheck(defenderRoll, defenderSkill, defenderMode)

        if (att.tier == CheckTier.FUMBLE && def.tier != CheckTier.FUMBLE) {
            return OpposedEvaluation(att, def, OpposedWinner.DEFENDER, triggersDefensiveMove = def.passed, isCriticalHit = false,
                explanation = "Atacante pifió (${att.effectiveRoll}); defensor gana.")
        }
        if (def.tier == CheckTier.FUMBLE && att.tier != CheckTier.FUMBLE) {
            return OpposedEvaluation(att, def, OpposedWinner.ATTACKER, triggersDefensiveMove = false, isCriticalHit = att.tier == CheckTier.CRITICAL_SUCCESS,
                explanation = "Defensor pifió (${def.effectiveRoll}); atacante impacta.")
        }
        if (att.tier == CheckTier.CRITICAL_SUCCESS && def.tier != CheckTier.CRITICAL_SUCCESS) {
            return OpposedEvaluation(att, def, OpposedWinner.ATTACKER, triggersDefensiveMove = false, isCriticalHit = true,
                explanation = "¡Crítico del atacante (${att.effectiveRoll} <= ${att.target})!")
        }
        if (def.tier == CheckTier.CRITICAL_SUCCESS && att.tier != CheckTier.CRITICAL_SUCCESS) {
            return OpposedEvaluation(att, def, OpposedWinner.DEFENDER, triggersDefensiveMove = true, isCriticalHit = false,
                explanation = "¡Crítico defensivo (${def.effectiveRoll} <= ${def.target})! Dispara Defensive Move.")
        }
        if (att.passed && !def.passed) {
            return OpposedEvaluation(att, def, OpposedWinner.ATTACKER, triggersDefensiveMove = false, isCriticalHit = att.tier == CheckTier.CRITICAL_SUCCESS,
                explanation = "Atacante acierta (${att.effectiveRoll} <= ${att.target}); defensa falló (${def.effectiveRoll} > ${def.target}).")
        }
        if (def.passed && !att.passed) {
            val triggerDm = !houseRules.defensiveMoveOnlyWhenBothPass
            return OpposedEvaluation(
                att, def, OpposedWinner.DEFENDER,
                triggersDefensiveMove = triggerDm,
                isCriticalHit = false,
                explanation = if (triggerDm) {
                    "Ataque falló (${att.effectiveRoll} > ${att.target}); defensa exitosa (${def.effectiveRoll}) → D10 Defensive Move."
                } else {
                    "Ataque falló (${att.effectiveRoll} > ${att.target}); defensa exitosa (${def.effectiveRoll})."
                }
            )
        }
        if (!att.passed && !def.passed) {
            return OpposedEvaluation(att, def, OpposedWinner.NEITHER, triggersDefensiveMove = false, isCriticalHit = false,
                explanation = "Ambos fallaron (${att.effectiveRoll} vs ${def.effectiveRoll}); sin impacto.")
        }

        val attackerWins = when {
            att.effectiveRoll == def.effectiveRoll -> att.target >= def.target
            houseRules.opposedLowerWins -> att.effectiveRoll < def.effectiveRoll
            else -> att.effectiveRoll > def.effectiveRoll
        }
        return if (attackerWins) {
            OpposedEvaluation(
                att, def, OpposedWinner.ATTACKER,
                triggersDefensiveMove = false,
                isCriticalHit = att.tier == CheckTier.CRITICAL_SUCCESS,
                explanation = "Ambos pasaron (${att.effectiveRoll} vs ${def.effectiveRoll}); gana atacante."
            )
        } else {
            OpposedEvaluation(
                att, def, OpposedWinner.DEFENDER,
                triggersDefensiveMove = true,
                isCriticalHit = false,
                explanation = "Ambos pasaron (${att.effectiveRoll} vs ${def.effectiveRoll}); gana defensor → D10 Defensive Move."
            )
        }
    }

    fun resolveHitLocation(tableType: String, weakSpot: String?, d20Roll: Int): HitLocationOutcome {
        val roll = d20Roll.coerceIn(1, 20)
        val (en, es, key) = when (tableType.trim().lowercase()) {
            "none", "–", "" -> Triple("Body", "Cuerpo", "body")
            "serpentoid" -> when (roll) {
                in 1..17 -> Triple("Body", "Cuerpo", "body")
                else -> Triple("Head", "Cabeza", "head")
            }
            "quadruped" -> when (roll) {
                in 1..3 -> Triple("Right Hind Leg", "Pata trasera der.", "legs")
                in 4..6 -> Triple("Left Hind Leg", "Pata trasera izq.", "legs")
                in 7..9 -> Triple("Hindquarters", "Cuartos traseros", "abdomen")
                in 10..12 -> Triple("Forequarters", "Cuartos delanteros", "chest")
                in 13..15 -> Triple("Right Front Leg", "Pata delantera der.", "legs")
                in 16..18 -> Triple("Left Front Leg", "Pata delantera izq.", "legs")
                else -> Triple("Head", "Cabeza", "head")
            }
            "arachnid" -> when (roll) {
                in 1..12, in 15..18 -> Triple("Leg", "Pata", "legs")
                in 13..14 -> Triple("Abdomen", "Abdomen", "abdomen")
                else -> Triple("Cephalothorax", "Cefalotórax", "cephalothorax")
            }
            "winged biped" -> when (roll) {
                1, 2 -> Triple("Leg", "Pierna", "legs")
                3 -> Triple("Abdomen", "Abdomen", "abdomen")
                4 -> Triple("Chest", "Pecho", "chest")
                in 5..13 -> Triple("Wing", "Ala", "wings")
                14, 15 -> Triple("Arm", "Brazo", "arms")
                else -> Triple("Head", "Cabeza", "head")
            }
            "insectoid" -> when (roll) {
                1, 2, 3, 4, 14, 15 -> Triple("Leg", "Pata", "legs")
                in 5..9 -> Triple("Abdomen", "Abdomen", "abdomen")
                in 10..13 -> Triple("Thorax", "Tórax", "chest")
                else -> Triple("Head", "Cabeza", "head")
            }
            else -> when (roll) {
                in 1..3 -> Triple("Right Leg", "Pierna der.", "legs")
                in 4..6 -> Triple("Left Leg", "Pierna izq.", "legs")
                in 7..9 -> Triple("Abdomen", "Abdomen", "abdomen")
                in 10..12 -> Triple("Chest", "Pecho", "chest")
                in 13..15 -> Triple("Left Arm", "Brazo izq.", "arms")
                in 16..18 -> Triple("Right Arm", "Brazo der.", "arms")
                else -> Triple("Head", "Cabeza", "head")
            }
        }
        val isWeak = !weakSpot.isNullOrBlank() && (
                en.equals(weakSpot, ignoreCase = true) || key.equals(weakSpot, ignoreCase = true)
                )
        return HitLocationOutcome(dieRoll = roll, labelEs = es, zoneKey = key, englishName = en, isWeakSpot = isWeak)
    }

    fun resolveTypedDamage(
        dice: List<DamageDieInput>,
        hitLocation: HitLocationOutcome,
        zoneArmor: Int,
        penetrating: Int = 0,
        flatModifier: Int = 0,
        attackerActsFirst: Boolean = false,
        targetVulnerabilities: List<String> = emptyList(),
        targetResistances: List<String> = emptyList(),
        targetImmunities: List<String> = emptyList(),
        targetRestoredBy: List<String> = emptyList(),
        houseRules: HouseRulesConfig = HouseRulesConfig()
    ): DamageBreakdown {
        if (dice.isEmpty()) {
            return DamageBreakdown(
                zoneName = hitLocation.labelEs, zoneKey = hitLocation.zoneKey,
                isWeakSpot = hitLocation.isWeakSpot, effectiveArmor = 0,
                rawDamageByType = emptyMap(), postArmorByType = emptyMap(),
                finalDamageByType = emptyMap(), totalFinalDamage = 0, healedAmount = 0,
                formulaText = "Sin dados de daño."
            )
        }

        val hasBludgeoning = dice.any { it.damageType.equals("Bludgeoning", ignoreCase = true) }
        val bludgeonBypass = if (hasBludgeoning) 1 else 0
        val effectiveArmor = (zoneArmor - penetrating - bludgeonBypass).coerceAtLeast(0)

        val adjustedRolls = dice.map { it.rawRoll.coerceAtLeast(1) }.toMutableList()
        val notes = mutableListOf<String>()

        if (flatModifier != 0) {
            val minIdx = adjustedRolls.indices.minByOrNull { adjustedRolls[it] } ?: 0
            adjustedRolls[minIdx] = (adjustedRolls[minIdx] + flatModifier).coerceAtLeast(1)
            notes.add("${if (flatModifier > 0) "+$flatModifier" else "$flatModifier"} al dado menor")
        }

        if (houseRules.applySlashingUnarmoredBonus && effectiveArmor == 0) {
            val slashingIndices = dice.indices.filter { dice[it].damageType.equals("Slashing", ignoreCase = true) }
            val minSlashing = slashingIndices.minByOrNull { adjustedRolls[it] }
            if (minSlashing != null) {
                adjustedRolls[minSlashing] = adjustedRolls[minSlashing] + 1
                notes.add("Slashing sin armadura (+1)")
            }
        }

        if (attackerActsFirst) {
            val piercingIndices = dice.indices.filter { dice[it].damageType.equals("Piercing", ignoreCase = true) }
            val minPiercing = piercingIndices.minByOrNull { adjustedRolls[it] }
            if (minPiercing != null) {
                adjustedRolls[minPiercing] = adjustedRolls[minPiercing] + 1
                notes.add("Piercing primero (+1)")
            }
        }

        val rawByType = linkedMapOf<String, Int>()
        val diceSummaryParts = mutableListOf<String>()
        val isNonMagicalType = linkedMapOf<String, Boolean>()

        dice.forEachIndexed { idx, d ->
            val dmg = damageTableValue(adjustedRolls[idx])
            rawByType[d.damageType] = (rawByType[d.damageType] ?: 0) + dmg
            val prevNonMag = isNonMagicalType[d.damageType] ?: true
            isNonMagicalType[d.damageType] = prevNonMag && !d.isMagicSource
            val rollDisp = if (adjustedRolls[idx] != d.rawRoll) "${d.rawRoll}→${adjustedRolls[idx]}" else "${d.rawRoll}"
            diceSummaryParts.add("${d.label} D${d.dieSides}[$rollDisp]→$dmg ${d.damageType}")
        }

        val physicalTypes = setOf("Slashing", "Piercing", "Bludgeoning")
        val orderedTypes = rawByType.keys.sortedBy { if (it in physicalTypes) 0 else 1 }
        var remainingArmor = effectiveArmor
        val postArmorByType = linkedMapOf<String, Int>()

        for (type in orderedTypes) {
            val raw = rawByType[type] ?: 0
            val absorbed = minOf(raw, remainingArmor)
            remainingArmor -= absorbed
            postArmorByType[type] = (raw - absorbed).coerceAtLeast(0)
        }

        val finalByType = linkedMapOf<String, Int>()
        var healed = 0
        val modNotes = mutableListOf<String>()

        for ((type, postArmor) in postArmorByType) {
            when {
                targetImmunities.any { it.equals(type, ignoreCase = true) } -> {
                    finalByType[type] = 0
                    if (postArmor > 0) modNotes.add("$type Inmune→0")
                }
                targetRestoredBy.any { it.equals(type, ignoreCase = true) } -> {
                    finalByType[type] = 0
                    healed += postArmor
                    if (postArmor > 0) modNotes.add("$type Cura +$postArmor")
                }
                else -> {
                    var value = postArmor
                    val isPhysicalNonMagResistant =
                        type in physicalTypes &&
                                (isNonMagicalType[type] == true) &&
                                targetResistances.any { it.equals("PhysicalNonMagical", ignoreCase = true) }
                    val isResistant = isPhysicalNonMagResistant || targetResistances.any { it.equals(type, ignoreCase = true) }
                    val isVulnerable = targetVulnerabilities.any { it.equals(type, ignoreCase = true) }

                    if (isResistant && value > 0) {
                        value /= 2
                        modNotes.add("$type Resist ÷2→$value")
                    }
                    if (isVulnerable && value > 0) {
                        value *= 2
                        modNotes.add("$type Vuln ×2→$value")
                    }
                    finalByType[type] = value
                }
            }
        }

        val totalFinal = finalByType.values.sum()
        val extraNotes = (notes + modNotes).joinToString("; ")
        val formula = buildString {
            append("${hitLocation.labelEs} (Armor $effectiveArmor")
            if (hitLocation.isWeakSpot) append(", PUNTO DÉBIL")
            append("): ")
            append(diceSummaryParts.joinToString(" + "))
            if (effectiveArmor > 0) append(" − Armor $effectiveArmor")
            if (extraNotes.isNotBlank()) append(" [$extraNotes]")
            append(" = $totalFinal daño")
            if (healed > 0) append(" (cura +$healed)")
        }

        return DamageBreakdown(
            zoneName = hitLocation.labelEs,
            zoneKey = hitLocation.zoneKey,
            isWeakSpot = hitLocation.isWeakSpot,
            effectiveArmor = effectiveArmor,
            rawDamageByType = rawByType,
            postArmorByType = postArmorByType,
            finalDamageByType = finalByType,
            totalFinalDamage = totalFinal,
            healedAmount = healed,
            formulaText = formula
        )
    }

    // =========================================================================
    // 2. FSM TRANSITIONS + MULTI-ENEMY CYCLING + UNDO
    // =========================================================================

    fun startEncounter(
        player: CharacterState,
        creatures: List<CreatureData>,
        houseRules: HouseRulesConfig = HouseRulesConfig()
    ): CombatState {
        val groupedCount = mutableMapOf<String, Int>()
        val activeEnemies = creatures.map { c ->
            val idx = (groupedCount[c.name] ?: 0) + 1
            groupedCount[c.name] = idx
            val suffix = if (creatures.count { it.name == c.name } > 1) " ${('A' + idx - 1)}" else ""
            val hp = c.scaledBaseHp(player.level)
            ActiveEnemy(
                label = "${c.name}$suffix",
                creature = c,
                maxHp = hp,
                currentHp = hp
            )
        }
        return CombatState(
            round = 1,
            phase = CombatPhase.INITIATIVE,
            player = player,
            enemies = activeEnemies,
            houseRules = houseRules,
            log = listOf(
                CombatLogItem(
                    round = 1,
                    summary = "Encuentro iniciado contra ${activeEnemies.joinToString(", ") { "${it.label} (${it.currentHp}/${it.maxHp} HP)" }}.",
                    ruleRefs = listOf("initiative_lead")
                )
            )
        )
    }

    fun undo(state: CombatState): CombatState {
        if (state.undoStack.isEmpty()) return state
        val previous = state.undoStack.last()
        return previous.copy(undoStack = state.undoStack.dropLast(1))
    }

    private fun pushUndo(state: CombatState): List<CombatState> {
        val cleanSnapshot = state.copy(undoStack = emptyList())
        return (state.undoStack + cleanSnapshot).takeLast(MAX_UNDO_DEPTH)
    }

    fun nextUnactedEnemy(state: CombatState): ActiveEnemy? =
        state.aliveEnemies.firstOrNull { it.instanceId !in state.actedEnemyIdsThisRound }
            ?: state.aliveEnemies.firstOrNull()

    fun requiredPlayerDamageSlots(state: CombatState, isCritical: Boolean = false): List<ExtraDamageSlot> {
        val base = mutableListOf<ExtraDamageSlot>()
        val w = state.player.mainWeapon
        base.add(ExtraDamageSlot(w.name, w.damageDieSides, w.damageType, isMagicSource = w.isMagical, enabled = true))
        base.addAll(state.player.activeExtraDamageSlots.filter { it.enabled })
        if (state.playerNextAttackExtraD10) {
            base.add(ExtraDamageSlot("Defensive Move 6", 10, w.damageType, isMagicSource = w.isMagical, enabled = true))
        }
        return if (isCritical) {
            base + base.map { it.copy(label = "${it.label} (Crít)") }
        } else {
            base
        }
    }

    fun checklistForPhase(state: CombatState): List<String> = when (state.phase) {
        CombatPhase.INITIATIVE -> listOf(
            "Comprueba si hay sorpresa o rasgos Alert/Stealth (p. 66).",
            "Aplica penalizadores de armadura a Percepción si corresponde."
        )
        CombatPhase.PLAYER_TURN, CombatPhase.PLAYER_ATTACK_CHECK -> buildList {
            add("Confirma si tu slot de daño (ej. Arma Sagrada) sigue encendido.")
            if (state.player.activeConditions.isNotEmpty()) {
                add("Revisa condiciones activas: ${state.player.activeConditions.joinToString(", ")}.")
            }
            if (state.playerNextAttackAdvantage) add("Recuerda: tienes Ventaja en este ataque.")
        }
        CombatPhase.ENEMY_ACTION_ROLL -> listOf(
            "Revisa si hay Frightening/Horrifying al inicio de tu turno (p. 80)."
        )
        CombatPhase.ENEMY_ATTACK_CHECK -> buildList {
            add("Reacción #${state.playerReactionsThisRound + 1}: verifica -20 acumulado (salvo Swift).")
            if (state.player.aether < state.player.sustainedAether) {
                add("Aviso: Aether actual (${state.player.aether}) < sostenido (${state.player.sustainedAether}); decide si mantienes el buff.")
            }
        }
        CombatPhase.DEFENSIVE_MOVE -> listOf(
            "Aplica el efecto D10 al bando correcto y registra stacks si es Bleeding."
        )
        CombatPhase.DAMAGE_RESOLUTION -> listOf(
            "Orden p. 70-71: dados → armadura de zona → Vulnerabilidad/Resistencia."
        )
        CombatPhase.ON_DEATH_HOOK -> listOf(
            "Resuelve Unstable (1D8 Arcane) y aplica tu regla de mesa de MR."
        )
        CombatPhase.VICTORY -> listOf("Recupera 1D4 Toughness, suma XP y tira Botín (p. 196).")
        CombatPhase.DEFEAT -> listOf("Revisa Forgiving Death (p. 74) o usa Deshacer.")
    }

    fun resolveInitiative(state: CombatState, playerRoll: Int, enemyRoll: Int): CombatState {
        val highestAwareness = state.aliveEnemies.maxOfOrNull { it.creature.awareness } ?: 40
        val playerPerc = state.player.skillValue("perception")
        val eval = evaluateOpposedCombat(
            attackerRoll = playerRoll,
            attackerSkill = playerPerc,
            defenderRoll = enemyRoll,
            defenderSkill = highestAwareness,
            houseRules = state.houseRules
        )
        val playerFirst = eval.winner != OpposedWinner.DEFENDER
        val nextPhase = if (playerFirst) CombatPhase.PLAYER_TURN else CombatPhase.ENEMY_ACTION_ROLL
        val firstEnemyId = if (!playerFirst) state.aliveEnemies.firstOrNull()?.instanceId else null

        return state.copy(
            playerActsFirst = playerFirst,
            phase = nextPhase,
            pending = PendingCombatContext(attackerIsPlayer = playerFirst, enemyId = firstEnemyId),
            log = state.log + CombatLogItem(
                round = state.round,
                summary = if (playerFirst) "Iniciativa ganada: actúas primero." else "Enemigos ganan iniciativa: actúan primero.",
                formula = "Percepción $playerPerc [${eval.attacker.effectiveRoll}] vs Awareness $highestAwareness [${eval.defender.effectiveRoll}]",
                ruleRefs = listOf("initiative_lead", "opposed_checks")
            ),
            undoStack = pushUndo(state)
        )
    }

    /** Paso A enemigo: tira D6 para consultar su acción en bestiary_v2.json. */
    fun resolveEnemyActionRoll(state: CombatState, enemyId: String, d6Roll: Int): CombatState {
        val enemy = state.enemies.firstOrNull { it.instanceId == enemyId } ?: return state
        val roll = d6Roll.coerceIn(1, 6)
        val action = enemy.creature.actions.firstOrNull { roll in it.min..it.max }
            ?: enemy.creature.actions.firstOrNull()

        val updatedEnemies = state.enemies.map { e ->
            if (e.instanceId == enemyId) e.copy(rolledAction = action) else e
        }

        return state.copy(
            phase = CombatPhase.ENEMY_ATTACK_CHECK,
            enemies = updatedEnemies,
            pending = PendingCombatContext(
                attackerIsPlayer = false,
                enemyId = enemyId,
                actionName = action?.name ?: "Acción D6=$roll"
            ),
            log = state.log + CombatLogItem(
                round = state.round,
                summary = "${enemy.label} saca D6[$roll] → ${action?.name ?: "Ataque"} (${action?.kind ?: "Physical"}).",
                formula = action?.description.orEmpty(),
                ruleRefs = listOf("reactions", "creature_traits_scaling")
            ),
            undoStack = pushUndo(state)
        )
    }

    fun resolvePlayerAttackCheck(
        state: CombatState,
        targetEnemyId: String,
        playerRoll: Int,
        enemyRoll: Int,
        isEvasiveStrike: Boolean = false,
        aimingPenalty: Int = 0
    ): CombatState {
        val target = state.enemies.firstOrNull { it.instanceId == targetEnemyId } ?: return state
        val w = state.player.mainWeapon
        val aimMod = if (state.playerIgnoreAimPenalty) 0 else aimingPenalty
        val playerAttackSkill = state.player.skillValue(w.skillId) + w.speed + 10 + state.playerNextAttackBonus + aimMod

        val enemyReactionPenalty = if (target.creature.isSwift) 0 else target.reactionsUsedThisRound * -20
        val packBonus = if (target.creature.isPack) (state.aliveEnemies.count { it.creature.isPack } - 1).coerceAtLeast(0) * 5 else 0
        val enemyDefenseSkill = (target.creature.combatSkill + packBonus + enemyReactionPenalty - target.nextDefensePenalty - target.combatSkillPenalty).coerceAtLeast(0)

        val playerMode = if (state.playerNextAttackAdvantage) RollModifierMode.ADVANTAGE else RollModifierMode.NORMAL
        val eval = evaluateOpposedCombat(
            attackerRoll = playerRoll,
            attackerSkill = playerAttackSkill,
            defenderRoll = enemyRoll,
            defenderSkill = enemyDefenseSkill,
            attackerMode = playerMode,
            houseRules = state.houseRules
        )

        val updatedEnemies = state.enemies.map { e ->
            if (e.instanceId == targetEnemyId) {
                e.copy(reactionsUsedThisRound = e.reactionsUsedThisRound + 1, nextDefensePenalty = 0)
            } else e
        }

        val actionLabel = if (isEvasiveStrike) "Evasive Strike" else "Ataque con ${w.name}"
        val baseNext = state.copy(
            enemies = updatedEnemies,
            playerNextAttackBonus = 0,
            playerNextAttackAdvantage = false,
            playerIgnoreAimPenalty = false,
            playerNextAttackExtraD10 = if (eval.winner == OpposedWinner.ATTACKER) state.playerNextAttackExtraD10 else false,
            pending = PendingCombatContext(
                attackerIsPlayer = true,
                enemyId = targetEnemyId,
                actionName = actionLabel,
                isEvasiveStrike = isEvasiveStrike,
                isCriticalHit = eval.isCriticalHit,
                defenderWonForPlayer = false,
                playerRoll = eval.attacker.effectiveRoll,
                enemyRoll = eval.defender.effectiveRoll
            ),
            log = state.log + CombatLogItem(
                round = state.round,
                summary = "$actionLabel vs ${target.label}: ${eval.explanation}",
                formula = "Tú ${eval.attacker.effectiveRoll}/$playerAttackSkill vs ${target.label} ${eval.defender.effectiveRoll}/$enemyDefenseSkill",
                ruleRefs = listOf("opposed_checks", "reactions")
            ),
            undoStack = pushUndo(state)
        )

        return when {
            eval.winner == OpposedWinner.ATTACKER -> baseNext.copy(phase = CombatPhase.DAMAGE_RESOLUTION)
            eval.triggersDefensiveMove -> baseNext.copy(phase = CombatPhase.DEFENSIVE_MOVE)
            else -> advanceAfterPlayerAction(baseNext)
        }
    }

    fun endPlayerTurnWithoutAttack(state: CombatState, note: String): CombatState {
        val logged = state.copy(
            log = state.log + CombatLogItem(state.round, "Turno jugador: $note"),
            undoStack = pushUndo(state)
        )
        return advanceAfterPlayerAction(logged)
    }

    fun applyPlayerDamage(
        state: CombatState,
        d20HitLocation: Int,
        diceInputs: List<DamageDieInput>,
        flatModifier: Int = 0
    ): CombatState {
        val targetId = state.pending.enemyId ?: return state
        val target = state.enemies.firstOrNull { it.instanceId == targetId } ?: return state

        val hitLoc = resolveHitLocation(target.creature.hitLocationTable, target.creature.weakSpot, d20HitLocation)
        val breakdown = resolveTypedDamage(
            dice = diceInputs,
            hitLocation = hitLoc,
            zoneArmor = target.effectiveArmor(hitLoc.zoneKey),
            flatModifier = flatModifier,
            attackerActsFirst = state.playerActsFirst,
            targetVulnerabilities = target.creature.vulnerabilities,
            targetResistances = target.creature.resistances,
            targetImmunities = target.creature.immunities,
            targetRestoredBy = target.creature.restoredBy,
            houseRules = state.houseRules
        )

        val newHp = (target.currentHp - breakdown.totalFinalDamage + breakdown.healedAmount).coerceIn(0, target.maxHp)
        val killedNow = target.isAlive && newHp == 0
        val updatedEnemies = state.enemies.map { e ->
            if (e.instanceId == targetId) e.copy(currentHp = newHp) else e
        }

        val holyToCount = if (state.houseRules.holyGoalCountsDoubled) {
            breakdown.finalDamageByType["Holy"] ?: 0
        } else {
            breakdown.postArmorByType["Holy"] ?: 0
        }
        val updatedGoals = state.player.personalGoals.map { g ->
            var delta = 0
            if (g.trackType == "DAMAGE_TYPE:Holy") delta += holyToCount
            if (killedNow && g.trackType == "KILL_SKILL:Bladed Weapons" && state.player.mainWeapon.skillId == "bladed") delta += 1
            if (killedNow && g.trackType == "KILL_TYPE:Undead" && target.creature.isUndead) delta += 1
            if (killedNow && g.trackType == "KILL_ANY") delta += 1
            if (delta > 0) g.copy(current = (g.current + delta).coerceAtMost(g.target)) else g
        }

        val nextDefBonus = if (state.pending.isEvasiveStrike) state.playerNextDefenseBonus + 20 else state.playerNextDefenseBonus
        val updatedPlayer = state.player.copy(personalGoals = updatedGoals)
        val hasUnstableHook = killedNow && state.player.domainInfluenceHook == "ON_DEATH_ARCANE_D8"

        val afterHit = state.copy(
            player = updatedPlayer,
            enemies = updatedEnemies,
            playerNextDefenseBonus = nextDefBonus,
            playerNextAttackExtraD10 = false,
            playerActedThisRound = true,
            log = state.log + CombatLogItem(
                round = state.round,
                summary = "${target.label}: ${target.currentHp}→$newHp HP" +
                        (if (killedNow) " (DERROTADO)" else "") +
                        (if (state.pending.isEvasiveStrike) " · +20 próxima defensa" else ""),
                formula = breakdown.formulaText,
                ruleRefs = listOf("damage_armor_vuln", "hit_location")
            ),
            undoStack = pushUndo(state)
        )

        return if (hasUnstableHook) {
            afterHit.copy(
                phase = CombatPhase.ON_DEATH_HOOK,
                pending = afterHit.pending.copy(pendingDeathEnemyIds = listOf(targetId))
            )
        } else {
            advanceAfterPlayerAction(afterHit)
        }
    }

    fun resolveEnemyAttackCheck(
        state: CombatState,
        enemyId: String,
        enemyRoll: Int,
        playerRoll: Int,
        useDodge: Boolean = false,
        markEnemyDoneOnMiss: Boolean = true
    ): CombatState {
        val enemy = state.enemies.firstOrNull { it.instanceId == enemyId } ?: return state
        val packBonus = if (enemy.creature.isPack) (state.aliveEnemies.count { it.creature.isPack } - 1).coerceAtLeast(0) * 5 else 0
        val enemyAttackSkill = (enemy.creature.combatSkill + 10 + packBonus + enemy.nextAttackBonus - enemy.combatSkillPenalty).coerceAtLeast(0)

        val reactionPenalty = state.playerReactionsThisRound * -20
        val baseDefSkill = if (useDodge || enemy.creature.isSavage) {
            state.player.skillValue("dodge")
        } else {
            val w = state.player.mainWeapon
            state.player.skillValue(w.skillId) + w.speed + w.parryBonus + state.player.offHandShieldParry
        }
        val playerDefenseSkill = (baseDefSkill + reactionPenalty + state.playerNextDefenseBonus).coerceAtLeast(0)

        val eval = evaluateOpposedCombat(
            attackerRoll = enemyRoll,
            attackerSkill = enemyAttackSkill,
            defenderRoll = playerRoll,
            defenderSkill = playerDefenseSkill,
            houseRules = state.houseRules
        )

        val updatedEnemies = state.enemies.map { e ->
            if (e.instanceId == enemyId) e.copy(nextAttackBonus = 0) else e
        }

        val baseNext = state.copy(
            enemies = updatedEnemies,
            playerReactionsThisRound = state.playerReactionsThisRound + 1,
            playerNextDefenseBonus = 0,
            pending = PendingCombatContext(
                attackerIsPlayer = false,
                enemyId = enemyId,
                actionName = enemy.rolledAction?.name ?: "Ataque enemigo",
                isCriticalHit = eval.isCriticalHit,
                defenderWonForPlayer = eval.triggersDefensiveMove,
                enemyRoll = eval.attacker.effectiveRoll,
                playerRoll = eval.defender.effectiveRoll
            ),
            log = state.log + CombatLogItem(
                round = state.round,
                summary = "${enemy.label} ataca: ${eval.explanation}",
                formula = "${enemy.label} ${eval.attacker.effectiveRoll}/$enemyAttackSkill vs Tú ${eval.defender.effectiveRoll}/$playerDefenseSkill (Reac #${state.playerReactionsThisRound + 1})",
                ruleRefs = listOf("opposed_checks", "reactions", "defensive_moves")
            ),
            undoStack = pushUndo(state)
        )

        return when {
            eval.winner == OpposedWinner.ATTACKER -> baseNext.copy(phase = CombatPhase.DAMAGE_RESOLUTION)
            eval.triggersDefensiveMove -> baseNext.copy(phase = CombatPhase.DEFENSIVE_MOVE)
            else -> advanceAfterEnemyAction(baseNext, enemyId, markEnemyDoneOnMiss)
        }
    }

    /** Aplica daño físico/elemental de un enemigo hacia tus zonas de armadura (p. 69, 71, 192). */
    fun applyEnemyDamageToPlayer(
        state: CombatState,
        d20HitLocation: Int,
        diceInputs: List<DamageDieInput>,
        flatModifier: Int = 0,
        markEnemyDone: Boolean = true
    ): CombatState {
        val enemyId = state.pending.enemyId ?: return state
        val enemy = state.enemies.firstOrNull { it.instanceId == enemyId } ?: return state

        val hitLoc = resolveHitLocation("Humanoid", "Head", d20HitLocation)
        val playerZoneArmor = state.player.armorForHitZone(hitLoc.zoneKey)
        val breakdown = resolveTypedDamage(
            dice = diceInputs,
            hitLocation = hitLoc,
            zoneArmor = playerZoneArmor,
            penetrating = enemy.creature.penetrating,
            flatModifier = flatModifier,
            attackerActsFirst = !state.playerActsFirst,
            houseRules = state.houseRules
        )

        val dmg = breakdown.totalFinalDamage
        val toToughness = minOf(state.player.toughness, dmg)
        val overflow = dmg - toToughness
        val newToughness = state.player.toughness - toToughness
        val newHealth = (state.player.health - overflow).coerceAtLeast(0)

        val updatedState = state.copy(
            player = state.player.copy(toughness = newToughness, health = newHealth),
            log = state.log + CombatLogItem(
                round = state.round,
                summary = "${enemy.label} te impacta (-$dmg daño · Toughness ${state.player.toughness}→$newToughness, HP ${state.player.health}→$newHealth).",
                formula = breakdown.formulaText,
                ruleRefs = listOf("damage_armor_vuln", "toughness_health", "encumbrance_belt")
            ),
            undoStack = pushUndo(state)
        )
        return advanceAfterEnemyAction(updatedState, enemyId, markEnemyDone)
    }

    /** Resuelve acciones enemigas Mágicas o Especiales (sin enfrentado CS, p. 68). */
    fun resolveEnemyNonAttackAction(
        state: CombatState,
        enemyId: String,
        directDamageToPlayer: Int = 0,
        note: String = "Efecto resuelto",
        markEnemyDone: Boolean = true
    ): CombatState {
        val enemy = state.enemies.firstOrNull { it.instanceId == enemyId } ?: return state
        val afterDmg = if (directDamageToPlayer > 0) {
            applyDamageToPlayer(state, directDamageToPlayer, "${enemy.label} (${enemy.rolledAction?.name ?: "Especial"}) — $note")
        } else {
            state.copy(
                log = state.log + CombatLogItem(state.round, "${enemy.label}: $note"),
                undoStack = pushUndo(state)
            )
        }
        return advanceAfterEnemyAction(afterDmg, enemyId, markEnemyDone)
    }

    private fun addStackableCondition(conditions: List<String>, baseName: String): List<String> {
        val regex = Regex("""^$baseName\s*\((\d+)\)$""", RegexOption.IGNORE_CASE)
        var incremented = false
        val updated = conditions.map { c ->
            val m = regex.matchEntire(c.trim())
            if (m != null) {
                incremented = true
                val nextStack = (m.groupValues[1].toIntOrNull() ?: 1) + 1
                "$baseName ($nextStack)"
            } else c
        }
        return if (incremented) updated else updated + "$baseName (1)"
    }

    fun applyDefensiveMove(
        state: CombatState,
        d10Roll: Int,
        randomZoneRoll: Int = 10,
        counterD4Roll: Int = 1,
        markEnemyDone: Boolean = true
    ): CombatState {
        val roll = d10Roll.coerceIn(1, 10)
        val forPlayer = state.pending.defenderWonForPlayer
        val enemyId = state.pending.enemyId
        var nextPlayer = state.player
        var nextEnemies = state.enemies
        var nextPlayerAttBonus = state.playerNextAttackBonus
        var nextPlayerDefBonus = state.playerNextDefenseBonus
        var nextPlayerAdv = state.playerNextAttackAdvantage
        var nextPlayerD10 = state.playerNextAttackExtraD10
        var nextPlayerIgnoreAim = state.playerIgnoreAimPenalty
        var msg = ""

        if (forPlayer) {
            when (roll) {
                1, 4 -> { nextPlayerAttBonus += 10; msg = "Defensive Move $roll (Tú): +10 a tu próximo ataque." }
                2 -> {
                    val target = state.enemies.firstOrNull { it.instanceId == enemyId }
                    val loc = resolveHitLocation(target?.creature?.hitLocationTable ?: "Humanoid", target?.creature?.weakSpot, randomZoneRoll)
                    nextEnemies = state.enemies.map { e ->
                        if (e.instanceId == enemyId) {
                            val cur = e.armorPenaltiesByZone[loc.zoneKey] ?: 0
                            e.copy(armorPenaltiesByZone = e.armorPenaltiesByZone + (loc.zoneKey to (cur + 1)))
                        } else e
                    }
                    msg = "Defensive Move 2 (Tú): -1 Armor en ${loc.labelEs} de ${target?.label ?: "enemigo"}."
                }
                3 -> {
                    nextEnemies = state.enemies.map { e ->
                        if (e.instanceId == enemyId) e.copy(activeConditions = addStackableCondition(e.activeConditions, "Bleeding")) else e
                    }
                    msg = "Defensive Move 3 (Tú): Enemigo sufre Bleeding (1)."
                }
                5 -> {
                    val dmg = damageTableValue(counterD4Roll)
                    nextEnemies = state.enemies.map { e ->
                        if (e.instanceId == enemyId) e.copy(currentHp = (e.currentHp - dmg).coerceAtLeast(0)) else e
                    }
                    msg = "Defensive Move 5 (Tú): Contraataque D4[$counterD4Roll]→$dmg daño directo."
                }
                6 -> { nextPlayerD10 = true; msg = "Defensive Move 6 (Tú): +1D10 en tu próximo ataque." }
                7 -> { nextPlayerAdv = true; msg = "Defensive Move 7 (Tú): Ventaja en tu próximo ataque." }
                8 -> {
                    nextEnemies = state.enemies.map { e ->
                        if (e.instanceId == enemyId) e.copy(nextDefensePenalty = e.nextDefensePenalty + 20) else e
                    }
                    msg = "Defensive Move 8 (Tú): -20 a la próxima defensa del enemigo."
                }
                9 -> {
                    val healed = (nextPlayer.toughness + 2).coerceAtMost(nextPlayer.maxToughness)
                    nextPlayer = nextPlayer.copy(toughness = healed)
                    msg = "Defensive Move 9 (Tú): Recuperas +2 Toughness (${state.player.toughness}→$healed/${nextPlayer.maxToughness})."
                }
                10 -> { nextPlayerIgnoreAim = true; msg = "Defensive Move 10 (Tú): Tu próximo ataque ignora el -30 al apuntar." }
            }
        } else {
            when (roll) {
                1, 4 -> {
                    nextEnemies = state.enemies.map { e -> if (e.instanceId == enemyId) e.copy(nextAttackBonus = e.nextAttackBonus + 10) else e }
                    msg = "Defensive Move $roll (Enemigo): +10 a su próximo ataque."
                }
                2 -> {
                    val loc = resolveHitLocation("Humanoid", "Head", randomZoneRoll)
                    msg = "Defensive Move 2 (Enemigo): -1 Armor en tu ${loc.labelEs} hasta fin de combate."
                }
                3 -> {
                    nextPlayer = nextPlayer.copy(activeConditions = addStackableCondition(nextPlayer.activeConditions, "Bleeding"))
                    msg = "Defensive Move 3 (Enemigo): Sufres Bleeding (1) (p. 76)."
                }
                5 -> {
                    val dmg = damageTableValue(counterD4Roll)
                    val toTough = minOf(nextPlayer.toughness, dmg)
                    val overflow = dmg - toTough
                    nextPlayer = nextPlayer.copy(
                        toughness = nextPlayer.toughness - toTough,
                        health = (nextPlayer.health - overflow).coerceAtLeast(0)
                    )
                    msg = "Defensive Move 5 (Enemigo): Contraataque D4[$counterD4Roll]→$dmg daño directo (Toughness ${state.player.toughness}→${nextPlayer.toughness}, HP ${state.player.health}→${nextPlayer.health})."
                }
                6 -> msg = "Defensive Move 6 (Enemigo): Su próximo ataque inflige +1D10 de daño adicional."
                7 -> msg = "Defensive Move 7 (Enemigo): Gana Ventaja en su próximo ataque."
                8 -> {
                    nextPlayerDefBonus -= 20
                    msg = "Defensive Move 8 (Enemigo): -20 a tu próxima tirada defensiva."
                }
                9 -> {
                    nextEnemies = state.enemies.map { e ->
                        if (e.instanceId == enemyId) e.copy(currentHp = (e.currentHp + 2).coerceAtMost(e.maxHp)) else e
                    }
                    msg = "Defensive Move 9 (Enemigo): Recupera +2 Health."
                }
                10 -> msg = "Defensive Move 10 (Enemigo): Su próximo ataque apunta a tu Punto Débil (Cabeza) sin -30."
            }
        }

        val updated = state.copy(
            player = nextPlayer,
            enemies = nextEnemies,
            playerNextAttackBonus = nextPlayerAttBonus,
            playerNextDefenseBonus = nextPlayerDefBonus,
            playerNextAttackAdvantage = nextPlayerAdv,
            playerNextAttackExtraD10 = nextPlayerD10,
            playerIgnoreAimPenalty = nextPlayerIgnoreAim,
            log = state.log + CombatLogItem(state.round, msg, ruleRefs = listOf("defensive_moves")),
            undoStack = pushUndo(state)
        )

        if (nextPlayer.health <= 0) return updated.copy(phase = CombatPhase.DEFEAT)

        return if (state.pending.attackerIsPlayer) {
            advanceAfterPlayerAction(updated)
        } else {
            advanceAfterEnemyAction(updated, enemyId ?: "", markEnemyDone)
        }
    }

    fun applyDamageToPlayer(state: CombatState, damage: Int, reason: String): CombatState {
        if (damage <= 0) {
            return state.copy(
                log = state.log + CombatLogItem(state.round, "$reason: 0 daño recibido."),
                undoStack = pushUndo(state)
            )
        }
        val toToughness = minOf(state.player.toughness, damage)
        val overflow = damage - toToughness
        val newToughness = state.player.toughness - toToughness
        val newHealth = (state.player.health - overflow).coerceAtLeast(0)
        val updatedPlayer = state.player.copy(toughness = newToughness, health = newHealth)
        val nextPhase = if (newHealth == 0) CombatPhase.DEFEAT else state.phase

        return state.copy(
            phase = nextPhase,
            player = updatedPlayer,
            log = state.log + CombatLogItem(
                round = state.round,
                summary = "$reason: -$damage daño (Toughness ${state.player.toughness}→$newToughness, HP ${state.player.health}→$newHealth).",
                ruleRefs = listOf("toughness_health")
            ),
            undoStack = pushUndo(state)
        )
    }

    fun resolveUnstableOnDeath(state: CombatState, d8Roll: Int, mrRoll: Int? = null): CombatState {
        val rawDmg = damageTableValue(d8Roll)
        val mrPassed = mrRoll != null && evaluateCheck(mrRoll, state.player.magicResistance).passed
        val finalDmg = when (state.houseRules.unstableMrRule) {
            UnstableMrRule.NONE_LITERAL -> rawDmg
            UnstableMrRule.HALVE_ON_PASS -> if (mrPassed) rawDmg / 2 else rawDmg
            UnstableMrRule.NEGATE_ON_PASS -> if (mrPassed) 0 else rawDmg
        }

        val afterDmg = applyDamageToPlayer(
            state,
            damage = finalDmg,
            reason = "Unstable D8[$d8Roll]→$rawDmg Arcane" +
                    (if (mrRoll != null) " (MR $mrRoll/${state.player.magicResistance}: ${if (mrPassed) "Éxito" else "Fallo"})" else "")
        ).copy(pending = state.pending.copy(pendingDeathEnemyIds = emptyList()))

        return when {
            afterDmg.player.health <= 0 -> afterDmg.copy(phase = CombatPhase.DEFEAT)
            afterDmg.aliveEnemies.isEmpty() -> afterDmg.copy(phase = CombatPhase.VICTORY)
            else -> advanceAfterPlayerAction(afterDmg)
        }
    }

    /** Edita estadísticas en caliente desde el Consolidado sin perder historial Undo. */
    fun patchPlayer(state: CombatState, note: String, transform: (CharacterState) -> CharacterState): CombatState {
        val nextPlayer = transform(state.player)
        return state.copy(
            player = nextPlayer,
            log = state.log + CombatLogItem(state.round, "Ajuste manual: $note"),
            undoStack = pushUndo(state)
        )
    }

    /** Gasta 1 re-roll de Zealot y deshace el último paso (o registra uso si no hay undo). */
    fun spendZealotReroll(state: CombatState): CombatState {
        if (state.player.rerollsRemaining <= 0) return state
        val base = if (state.canUndo) undo(state) else state
        val updatedPlayer = base.player.copy(rerollsRemaining = (state.player.rerollsRemaining - 1).coerceAtLeast(0))
        return base.copy(
            player = updatedPlayer,
            log = base.log + CombatLogItem(base.round, "Zealot Re-roll gastado (restan ${updatedPlayer.rerollsRemaining}).")
        )
    }

    /** Recuperación post-combate (pp. 16, 60, 74): +D4 Toughness y +XP del encuentro. */
    fun applyPostCombatRecovery(state: CombatState, d4ToughnessRoll: Int): CombatState {
        val hasOverseer = state.enemies.any { it.creature.isOverseer }
        val xpGain = if (hasOverseer) 200 else 50
        val healedToughness = (state.player.toughness + d4ToughnessRoll.coerceIn(1, 4)).coerceAtMost(state.player.maxToughness)
        val updatedPlayer = state.player.copy(
            toughness = healedToughness,
            xp = state.player.xp + xpGain
        )
        return state.copy(
            player = updatedPlayer,
            log = state.log + CombatLogItem(
                state.round,
                "Fin de combate: +$xpGain XP (total ${updatedPlayer.xp}) y +${d4ToughnessRoll.coerceIn(1, 4)} Toughness (${state.player.toughness}→$healedToughness).",
                ruleRefs = listOf("toughness_health", "leveling_progression")
            ),
            undoStack = pushUndo(state)
        )
    }

    fun startNextRound(state: CombatState): CombatState {
        val nextRound = state.round + 1
        val firstEnemyId = if (!state.playerActsFirst) state.aliveEnemies.firstOrNull()?.instanceId else null
        return state.copy(
            round = nextRound,
            phase = if (state.playerActsFirst) CombatPhase.PLAYER_TURN else CombatPhase.ENEMY_ACTION_ROLL,
            playerReactionsThisRound = 0,
            playerActedThisRound = false,
            actedEnemyIdsThisRound = emptyList(),
            pending = PendingCombatContext(attackerIsPlayer = state.playerActsFirst, enemyId = firstEnemyId),
            enemies = state.enemies.map { it.copy(reactionsUsedThisRound = 0, rolledAction = null) },
            log = state.log + CombatLogItem(nextRound, "— Inicio de Ronda $nextRound (reacciones reiniciadas) —")
        )
    }

    private fun advanceAfterPlayerAction(state: CombatState): CombatState {
        val marked = state.copy(playerActedThisRound = true)
        if (marked.aliveEnemies.isEmpty()) return marked.copy(phase = CombatPhase.VICTORY)
        val nextEnemy = marked.aliveEnemies.firstOrNull { it.instanceId !in marked.actedEnemyIdsThisRound }
        return if (nextEnemy != null) {
            marked.copy(
                phase = CombatPhase.ENEMY_ACTION_ROLL,
                pending = PendingCombatContext(attackerIsPlayer = false, enemyId = nextEnemy.instanceId)
            )
        } else {
            startNextRound(marked)
        }
    }

    private fun advanceAfterEnemyAction(state: CombatState, enemyId: String, markEnemyDone: Boolean): CombatState {
        if (state.player.health <= 0) return state.copy(phase = CombatPhase.DEFEAT)
        if (state.aliveEnemies.isEmpty()) return state.copy(phase = CombatPhase.VICTORY)
        if (!markEnemyDone) {
            return state.copy(
                phase = CombatPhase.ENEMY_ATTACK_CHECK,
                pending = state.pending.copy(attackerIsPlayer = false, enemyId = enemyId)
            )
        }
        val acted = (state.actedEnemyIdsThisRound + enemyId).distinct()
        val marked = state.copy(actedEnemyIdsThisRound = acted)
        val nextEnemy = marked.aliveEnemies.firstOrNull { it.instanceId !in acted }
        return when {
            nextEnemy != null -> marked.copy(
                phase = CombatPhase.ENEMY_ACTION_ROLL,
                pending = PendingCombatContext(attackerIsPlayer = false, enemyId = nextEnemy.instanceId)
            )
            !marked.playerActedThisRound -> marked.copy(
                phase = CombatPhase.PLAYER_TURN,
                pending = PendingCombatContext(attackerIsPlayer = true)
            )
            else -> startNextRound(marked)
        }
    }
}