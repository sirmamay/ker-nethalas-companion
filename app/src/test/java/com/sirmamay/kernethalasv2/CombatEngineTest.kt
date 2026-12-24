package com.sirmamay.kernethalasv2

import com.sirmamay.kernethalasv2.engine.CombatEngine
import com.sirmamay.kernethalasv2.engine.OpposedWinner
import com.sirmamay.kernethalasv2.engine.RuleSearchEngine
import com.sirmamay.kernethalasv2.model.*
import org.junit.Assert.*
import org.junit.Test

class CombatEngineTest {

    private fun cryptguard(): CreatureData = CreatureData(
        id = "desiccated_cryptguards_p134",
        name = "DESICCATED CRYPTGUARDS",
        type = "Undead",
        types = listOf("Undead"),
        health = 5,
        combatSkill = 40,
        awareness = 60,
        hitLocation = "Humanoid (Head)",
        hitLocationTable = "Humanoid",
        weakSpot = "Head",
        armorRaw = "1 (Pecho)",
        armorDefault = 0,
        armorByZone = mapOf("chest" to 1),
        traits = listOf("Undead"),
        vulnerabilities = listOf("Holy"),
        restoredBy = listOf("Necrotic"),
        isUndead = true
    )

    @Test
    fun opposedCheck_manualLiteral_blackjackAndDoubles() {
        // Ejemplo literal p. 73: 12 vs 45 (ambos pasan) -> gana el MÁS ALTO (defensor)
        val res = CombatEngine.evaluateOpposedCombat(
            attackerRoll = 12, attackerSkill = 103,
            defenderRoll = 45, defenderSkill = 60,
            houseRules = HouseRulesConfig(opposedLowerWins = false)
        )
        assertEquals(OpposedWinner.DEFENDER, res.winner)
        assertTrue(res.triggersDefensiveMove)

        // Mismo escenario bajo regla de casa (menor gana)
        val house = CombatEngine.evaluateOpposedCombat(
            attackerRoll = 12, attackerSkill = 103,
            defenderRoll = 45, defenderSkill = 60,
            houseRules = HouseRulesConfig(opposedLowerWins = true)
        )
        assertEquals(OpposedWinner.ATTACKER, house.winner)

        // Crítico por dobles (33 <= 70) vence a un éxito normal más alto (58 <= 60)
        val crit = CombatEngine.evaluateOpposedCombat(
            attackerRoll = 33, attackerSkill = 70,
            defenderRoll = 58, defenderSkill = 60
        )
        assertEquals(OpposedWinner.ATTACKER, crit.winner)
        assertTrue(crit.isCriticalHit)
    }

    @Test
    fun typedDamage_round3Chest_armorAppliedBeforeHolyVulnerability() {
        // Caso real de tu partida: Chest (11, Armor 1), D6=1 (0), WM D4=1 (0), Holy D4=2 (1)
        // Total bruto = 1 -> menos Armor 1 = 0 -> x2 Vulnerable = 0
        val loc = CombatEngine.resolveHitLocation("Humanoid", "Head", 11)
        assertEquals("chest", loc.zoneKey)

        val breakdown = CombatEngine.resolveTypedDamage(
            dice = listOf(
                DamageDieInput("Longsword", 6, 1, "Slashing", isMagicSource = false),
                DamageDieInput("Weapon Master", 4, 1, "Slashing", isMagicSource = false),
                DamageDieInput("Arma Sagrada", 4, 2, "Holy", isMagicSource = true)
            ),
            hitLocation = loc,
            zoneArmor = cryptguard().armorForZone(loc.zoneKey),
            targetVulnerabilities = listOf("Holy")
        )
        assertEquals(0, breakdown.totalFinalDamage)
        assertEquals(0, breakdown.finalDamageByType["Holy"])
    }

    @Test
    fun typedDamage_leftArmUnarmored_appliesSlashingBonusAndHolyDoubled() {
        // Left Arm (15, Armor 0): D6=6 (2), WM D4=3 (+1 Slashing sin armadura -> 4 = 1), Holy D4=4 (1 -> x2 = 2)
        // Total = 2 + 1 + 2 = 5 daño (mata Cryptguard A)
        val loc = CombatEngine.resolveHitLocation("Humanoid", "Head", 15)
        assertEquals("arms", loc.zoneKey)

        val breakdown = CombatEngine.resolveTypedDamage(
            dice = listOf(
                DamageDieInput("Longsword", 6, 6, "Slashing"),
                DamageDieInput("Weapon Master", 4, 3, "Slashing"),
                DamageDieInput("Arma Sagrada", 4, 4, "Holy", isMagicSource = true)
            ),
            hitLocation = loc,
            zoneArmor = cryptguard().armorForZone(loc.zoneKey),
            targetVulnerabilities = listOf("Holy")
        )
        assertEquals(3, breakdown.finalDamageByType["Slashing"])
        assertEquals(2, breakdown.finalDamageByType["Holy"])
        assertEquals(5, breakdown.totalFinalDamage)
    }

    @Test
    fun defensiveMove9_recoversToughnessCappedAtMax_andUndoRestores() {
        val player = CharacterState.sirmamayPreset().copy(toughness = 17, maxToughness = 18)
        var state = CombatEngine.startEncounter(player, listOf(cryptguard(), cryptguard()))
        val enemyB = state.enemies[1]

        // Enemigo B saca 50 (<= 50) y jugador saca 55 (<= 70) -> jugador gana blackjack y dispara Defensive Move
        state = CombatEngine.resolveEnemyAttackCheck(state, enemyB.instanceId, enemyRoll = 50, playerRoll = 55)
        assertEquals(CombatPhase.DEFENSIVE_MOVE, state.phase)
        assertTrue(state.pending.defenderWonForPlayer)

        state = CombatEngine.applyDefensiveMove(state, d10Roll = 9)
        assertEquals(18, state.player.toughness)

        // Probar Undo
        val undone = CombatEngine.undo(state)
        assertEquals(17, undone.player.toughness)
        assertEquals(CombatPhase.DEFENSIVE_MOVE, undone.phase)
    }

    @Test
    fun unstableOnDeath_respectsLiteralVsHouseRule() {
        val player = CharacterState.sirmamayPreset().copy(toughness = 18, magicResistance = 20)

        // 1. Literal: D8=4 -> 1 daño Arcane directo
        val literalState = CombatEngine.startEncounter(player, listOf(cryptguard()), HouseRulesConfig(unstableMrRule = UnstableMrRule.NONE_LITERAL))
        val afterLiteral = CombatEngine.resolveUnstableOnDeath(literalState, d8Roll = 4, mrRoll = 11)
        assertEquals(17, afterLiteral.player.toughness)

        // 2. Regla de mesa: pasar MR (11 <= 20) anula el daño
        val houseState = CombatEngine.startEncounter(player, listOf(cryptguard()), HouseRulesConfig(unstableMrRule = UnstableMrRule.NEGATE_ON_PASS))
        val afterHouse = CombatEngine.resolveUnstableOnDeath(houseState, d8Roll = 4, mrRoll = 11)
        assertEquals(18, afterHouse.player.toughness)
    }

    @Test
    fun ruleSearchEngine_findsSpanishSynonymsAndContextualChips() {
        val rules = listOf(
            RuleIndexEntry("unstable_influence", "Influencias del Overseer (incl. Unstable)", listOf(87), "Exploración", keywords = listOf("unstable", "inestable", "arcano"), summary = "D8 Arcane al morir.")
        )
        val refs = ReferenceDatabase(
            creatureTraits = listOf(TraitReference("Undead", "Vulnerable al daño Holy.")),
            conditions = listOf(ConditionReference("bleeding", "Bleeding (X)", "Sangrado (X)", "p. 76", true, "Daño acumulable."))
        )
        val engine = RuleSearchEngine(rules, refs, listOf(ManualChunk(87, "Unstable: Deals D8 Arcane damage when killed")))

        val searchRes = engine.search("sangrado")
        assertTrue(searchRes.any { it.id == "cond_bleeding" })

        val chips = engine.contextualRules(listOf("unstable_influence"), traits = listOf("Undead"))
        assertEquals(2, chips.size)
    }

    @Test
    fun enemyDamageToPlayer_respectsFullSuitHeadGapAndPenetrating() {
        val player = CharacterState.sirmamayPreset().copy(toughness = 18, health = 5)
        val enemy = cryptguard().copy(penetrating = 0)
        var state = CombatEngine.startEncounter(player, listOf(enemy))
        state = state.copy(pending = PendingCombatContext(attackerIsPlayer = false, enemyId = state.enemies[0].instanceId))

        // Cabeza (D20=20): Heavy Cloth (Full Suit) NO cubre cabeza -> Armor 0 -> D8[5] (+1 Slashing=6 -> 2 dmg)
        val headHit = CombatEngine.applyEnemyDamageToPlayer(
            state, d20HitLocation = 20,
            diceInputs = listOf(DamageDieInput("Espada", 8, 5, "Slashing"))
        )
        assertEquals(16, headHit.player.toughness)

        // Pecho (D20=11): Heavy Cloth cubre TORSO -> Armor 1 -> D8[5]=2 - 1 = 1 dmg
        val chestHit = CombatEngine.applyEnemyDamageToPlayer(
            state, d20HitLocation = 11,
            diceInputs = listOf(DamageDieInput("Espada", 8, 5, "Slashing"))
        )
        assertEquals(17, chestHit.player.toughness)
    }

    @Test
    fun multiEnemyCycle_advancesFromEnemyAToEnemyBThenPlayerThenNextRound() {
        val player = CharacterState.sirmamayPreset()
        val cg = cryptguard().copy(
            actions = listOf(CreatureAction("1-6", 1, 6, "Tajo", "Physical", "D8 Slashing"))
        )
        var state = CombatEngine.startEncounter(player, listOf(cg, cg))
        // Enemigos ganan iniciativa (Percepción 40 falla 88 vs Awareness 60 pasa 30)
        state = CombatEngine.resolveInitiative(state, playerRoll = 88, enemyRoll = 30)
        assertEquals(CombatPhase.ENEMY_ACTION_ROLL, state.phase)
        val idA = state.enemies[0].instanceId
        val idB = state.enemies[1].instanceId

        // A tira acción y falla ataque -> pasa a B
        state = CombatEngine.resolveEnemyActionRoll(state, idA, 1)
        state = CombatEngine.resolveEnemyAttackCheck(state, idA, enemyRoll = 90, playerRoll = 85)
        assertEquals(CombatPhase.ENEMY_ACTION_ROLL, state.phase)
        assertEquals(idB, state.pending.enemyId)

        // B tira acción y falla ataque -> pasa al turno del jugador
        state = CombatEngine.resolveEnemyActionRoll(state, idB, 2)
        state = CombatEngine.resolveEnemyAttackCheck(state, idB, enemyRoll = 90, playerRoll = 85)
        assertEquals(CombatPhase.PLAYER_TURN, state.phase)

        // Jugador termina turno -> inicia Ronda 2 y reinicia reacciones
        state = CombatEngine.endPlayerTurnWithoutAttack(state, "Activa Arma Sagrada")
        assertEquals(2, state.round)
        assertEquals(0, state.playerReactionsThisRound)
    }
    @Test
    fun defenseAgainstMissedAttack_triggersDefensiveMoveByDefault_andRespectsHouseRule() {
        // Caso real de tu captura: Cryptguard B falla (85 > 50) y tú paras (10 <= 50)
        val defaultEval = CombatEngine.evaluateOpposedCombat(
            attackerRoll = 85, attackerSkill = 50,
            defenderRoll = 10, defenderSkill = 50,
            houseRules = HouseRulesConfig(defensiveMoveOnlyWhenBothPass = false)
        )
        assertEquals(OpposedWinner.DEFENDER, defaultEval.winner)
        assertTrue(defaultEval.triggersDefensiveMove)

        val restrictiveEval = CombatEngine.evaluateOpposedCombat(
            attackerRoll = 85, attackerSkill = 50,
            defenderRoll = 10, defenderSkill = 50,
            houseRules = HouseRulesConfig(defensiveMoveOnlyWhenBothPass = true)
        )
        assertEquals(OpposedWinner.DEFENDER, restrictiveEval.winner)
        assertFalse(restrictiveEval.triggersDefensiveMove)
    }
    @Test
    fun extraD10FromDefensiveMove6_clearsWhenAttackIsParried() {
        val player = CharacterState.sirmamayPreset()
        var state = CombatEngine.startEncounter(player, listOf(cryptguard()))
        state = state.copy(phase = CombatPhase.PLAYER_TURN, playerNextAttackExtraD10 = true, playerNextAttackBonus = 10)
        val enemyId = state.enemies[0].instanceId

        // Reproducción exacta de tu captura: 1/90 vs 12/40 -> gana defensor
        state = CombatEngine.resolvePlayerAttackCheck(state, enemyId, playerRoll = 1, enemyRoll = 12)
        assertFalse(state.playerNextAttackExtraD10)
        assertEquals(0, state.playerNextAttackBonus)
        assertEquals(CombatPhase.DEFENSIVE_MOVE, state.phase)
    }

    @Test
    fun enemyDefensiveMoves_applyBleedingCounterDamageAndDefensePenalty() {
        val player = CharacterState.sirmamayPreset().copy(toughness = 18, health = 5)
        var state = CombatEngine.startEncounter(player, listOf(cryptguard()))
        val enemyId = state.enemies[0].instanceId
        state = state.copy(
            phase = CombatPhase.DEFENSIVE_MOVE,
            pending = PendingCombatContext(attackerIsPlayer = true, enemyId = enemyId, defenderWonForPlayer = false)
        )

        // DM 3 -> Bleeding (1)
        val bleedingState = CombatEngine.applyDefensiveMove(state, d10Roll = 3)
        assertTrue(bleedingState.player.activeConditions.contains("Bleeding (1)"))

        // DM 5 con D4=3 -> 1 daño directo a Toughness (18 -> 17)
        val counterState = CombatEngine.applyDefensiveMove(state, d10Roll = 5, counterD4Roll = 3)
        assertEquals(17, counterState.player.toughness)

        // DM 8 -> -20 a próxima defensa del jugador
        val penaltyState = CombatEngine.applyDefensiveMove(state, d10Roll = 8)
        assertEquals(-20, penaltyState.playerNextDefenseBonus)
    }
}