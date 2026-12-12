package com.sirmamay.kernethalas.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import com.sirmamay.kernethalas.data.CharacterRoster
import com.sirmamay.kernethalas.data.CharacterSlot
import com.sirmamay.kernethalas.data.CharacterStorage
import com.sirmamay.kernethalas.data.TableRepository
import com.sirmamay.kernethalas.model.CampPlan
import com.sirmamay.kernethalas.model.CharacterMasteryState
import com.sirmamay.kernethalas.model.CharacterState
import com.sirmamay.kernethalas.model.DungeonMapState
import com.sirmamay.kernethalas.model.MapCell
import com.sirmamay.kernethalas.model.MasteriesCatalog
import com.sirmamay.kernethalas.model.MasteryAbility
import com.sirmamay.kernethalas.model.MasteryEntry
import com.sirmamay.kernethalas.model.ReferenceDatabase
import com.sirmamay.kernethalas.model.TileType
import com.sirmamay.kernethalas.model.ActivePersonalGoal
import com.sirmamay.kernethalas.model.UsageDie
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.Json
import java.util.UUID
import kotlin.random.Random

data class GuideProgressState(
    val isDialogOpen: Boolean = false,
    val returnBannerVisible: Boolean = false,
    val mode: Int = 0,
    val creationStep: Int = 0,
    val turnStep: Int = 0,
    val creationSaved: Boolean = false
) {
    val badgeLabel: String
        get() = if (mode == 0) {
            "Crear PJ (${creationStep + 1}/4)"
        } else {
            "Turno (${turnStep + 1}/4)"
        }
}

class KerNethalasViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = CharacterStorage(application)
    private val tableRepository = TableRepository(application)
    private val guidePrefs = application.getSharedPreferences("guide_progress", Context.MODE_PRIVATE)

    val referenceDb: ReferenceDatabase = tableRepository.loadDatabase()

    private val initialRoster = storage.loadRoster()

    private val _roster = MutableStateFlow(initialRoster)
    val roster: StateFlow<CharacterRoster> = _roster.asStateFlow()

    private val _state = MutableStateFlow(
        initialRoster.slots.firstOrNull { it.id == initialRoster.activeId }?.state ?: CharacterState()
    )
    val state: StateFlow<CharacterState> = _state.asStateFlow()

    private val _campPlan = MutableStateFlow(CampPlan())
    val campPlan: StateFlow<CampPlan> = _campPlan.asStateFlow()

    private val _guideProgress = MutableStateFlow(
        GuideProgressState(
            mode = guidePrefs.getInt("mode", 0).coerceIn(0, 1),
            creationStep = guidePrefs.getInt("creationStep", 0).coerceIn(0, 3),
            turnStep = guidePrefs.getInt("turnStep", 0).coerceIn(0, 3)
        )
    )
    val guideProgress: StateFlow<GuideProgressState> = _guideProgress.asStateFlow()

    private fun saveGuidePrefs(next: GuideProgressState) {
        guidePrefs.edit()
            .putInt("mode", next.mode)
            .putInt("creationStep", next.creationStep)
            .putInt("turnStep", next.turnStep)
            .apply()
    }

    fun openGuide() {
        _guideProgress.update { it.copy(isDialogOpen = true, returnBannerVisible = false) }
    }

    fun closeGuide(keepReturnBanner: Boolean = false) {
        _guideProgress.update {
            it.copy(
                isDialogOpen = false,
                returnBannerVisible = keepReturnBanner
            )
        }
    }

    fun dismissGuideBanner() {
        _guideProgress.update { it.copy(returnBannerVisible = false) }
    }

    fun setGuideMode(mode: Int) {
        _guideProgress.update { current ->
            val next = current.copy(mode = mode.coerceIn(0, 1))
            saveGuidePrefs(next)
            next
        }
    }

    fun setGuideCreationStep(step: Int) {
        _guideProgress.update { current ->
            val next = current.copy(creationStep = step.coerceIn(0, 3))
            saveGuidePrefs(next)
            next
        }
    }

    fun setGuideTurnStep(step: Int) {
        _guideProgress.update { current ->
            val next = current.copy(turnStep = step.coerceIn(0, 3))
            saveGuidePrefs(next)
            next
        }
    }

    fun setGuideCreationSaved(saved: Boolean) {
        _guideProgress.update { it.copy(creationSaved = saved) }
    }

    private fun updateAndSave(transform: (CharacterState) -> CharacterState) {
        val currentRoster = _roster.value
        val updated = transform(_state.value)
        val updatedSlots = currentRoster.slots.map { slot ->
            if (slot.id == currentRoster.activeId) slot.copy(state = updated) else slot
        }
        val nextRoster = currentRoster.copy(slots = updatedSlots)
        _roster.value = nextRoster
        _state.value = updated
        storage.saveRoster(nextRoster)
    }

    fun updateCharacterProfile(
        name: String,
        level: Int,
        maxHealth: Int,
        maxToughness: Int,
        maxAether: Int,
        maxSanity: Int,
        magicResistance: Int,
        exhaustionResistance: Int
    ) = updateAndSave { current ->
        val safeMaxHp = maxHealth.coerceAtLeast(1)
        val safeMaxTough = maxToughness.coerceAtLeast(1)
        val safeMaxAether = maxAether.coerceAtLeast(0)
        val safeMaxSanity = maxSanity.coerceAtLeast(1)
        val safeSustained = current.sustainedAether.coerceAtMost(safeMaxAether)
        current.copy(
            name = name.ifBlank { "Sobreviviente" },
            level = level.coerceAtLeast(1),
            maxHealth = safeMaxHp,
            health = current.health.coerceIn(0, safeMaxHp),
            maxToughness = safeMaxTough,
            toughness = current.toughness.coerceIn(0, safeMaxTough),
            maxAether = safeMaxAether,
            sustainedAether = safeSustained,
            aether = current.aether.coerceIn(0, (safeMaxAether - safeSustained).coerceAtLeast(0)),
            maxSanity = safeMaxSanity,
            sanity = current.sanity.coerceIn(0, safeMaxSanity),
            magicResistance = magicResistance.coerceIn(0, 100),
            exhaustionResistance = exhaustionResistance.coerceAtLeast(0)
        )
    }

    fun toggleCondition(condition: String) = updateAndSave { current ->
        val next = if (condition in current.activeConditions) {
            current.activeConditions - condition
        } else {
            current.activeConditions + condition
        }
        current.copy(activeConditions = next)
    }

    fun addCondition(condition: String) = updateAndSave { current ->
        if (condition in current.activeConditions) current
        else current.copy(activeConditions = current.activeConditions + condition)
    }

    fun applyQuickAction(action: String) {
        when (action) {
            "XP_10" -> addXp(10)
            "XP_20" -> addXp(20)
            "THICK_DARKNESS" -> toggleThickDarkness(true)
            "ADD_POISONED" -> addCondition("Poisoned")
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

    fun applyLevelUpBenefit(benefitKey: String, selectedSkillName: String? = null) = updateAndSave { current ->
        if (current.xp < 1000) return@updateAndSave current
        val nextXp = current.xp - 1000
        val nextPoints = current.abilityPoints + 1

        val updated = when (benefitKey) {
            "health_d4" -> {
                val inc = Random.nextInt(1, 5)
                current.copy(maxHealth = current.maxHealth + inc, health = current.health + inc)
            }
            "toughness_d6" -> {
                val inc = Random.nextInt(1, 7)
                current.copy(maxToughness = current.maxToughness + inc, toughness = current.toughness + inc)
            }
            "sanity_d4" -> {
                val inc = Random.nextInt(1, 5)
                current.copy(maxSanity = current.maxSanity + inc, sanity = current.sanity + inc)
            }
            "aether_d6" -> {
                val inc = Random.nextInt(1, 7)
                current.copy(maxAether = current.maxAether + inc, aether = current.aether + inc)
            }
            "exhaustion_res" -> {
                current.copy(exhaustionResistance = current.exhaustionResistance + 1)
            }
            "magic_res_10" -> {
                current.copy(magicResistance = current.magicResistance + 10)
            }
            "skill_plus_5" -> {
                val target = selectedSkillName?.trim().orEmpty()
                if (target.isBlank()) current
                else current.copy(
                    skills = current.skills.map { sk ->
                        if (sk.name.equals(target, ignoreCase = true)) {
                            sk.copy(value = (sk.value + 5).coerceAtMost(80))
                        } else sk
                    }
                )
            }
            else -> current
        }

        updated.copy(level = current.level + 1, xp = nextXp, abilityPoints = nextPoints)
    }

    fun rollSkillImprovement(skillName: String): String {
        var resultMessage = ""
        updateAndSave { current ->
            val target = current.skills.firstOrNull { it.name.equals(skillName, ignoreCase = true) }
                ?: return@updateAndSave current
            if (target.value >= 80) {
                resultMessage = "${target.name} ya está en el máximo de 80."
                return@updateAndSave current.copy(
                    skills = current.skills.map {
                        if (it.name == target.name) it.copy(markedForImprovement = false) else it
                    }
                )
            }
            val roll = Random.nextInt(1, 101)
            val gain = if (roll > target.value) {
                Random.nextInt(1, 5)
            } else {
                1
            }
            val nextScore = (target.value + gain).coerceAtMost(80)
            val outcome = if (roll > target.value) "Éxito (> ${target.value}): +$gain" else "Por debajo (<= ${target.value}): +$gain"
            resultMessage = "${target.name}: D100=$roll · $outcome → $nextScore"
            current.copy(
                skills = current.skills.map {
                    if (it.name == target.name) it.copy(value = nextScore, markedForImprovement = false) else it
                }
            )
        }
        return resultMessage
    }

    fun togglePerk(perkName: String) = updateAndSave { current ->
        val nextPerks = if (perkName in current.perks) current.perks - perkName else current.perks + perkName
        current.copy(perks = nextPerks)
    }

    val masteriesCatalog: List<MasteryEntry> by lazy {
        try {
            val raw = getApplication<Application>().assets
                .open("masteries.json")
                .bufferedReader()
                .use { it.readText() }
            Json { ignoreUnknownKeys = true }
                .decodeFromString<MasteriesCatalog>(raw)
                .masteries
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun assignMastery(entry: MasteryEntry) = updateAndSave { current ->
        if (current.masteries.any { it.masteryId == entry.id }) return@updateAndSave current
        val next = current.masteries + CharacterMasteryState(
            masteryId = entry.id,
            masteryName = entry.name,
            unlockedRanks = listOf(1),
            activeSustainedRanks = emptyList()
        )
        current.copy(masteries = next)
    }

    fun removeMastery(masteryId: String) = updateAndSave { current ->
        val removed = current.masteries.firstOrNull { it.masteryId == masteryId } ?: return@updateAndSave current
        val freedSustained = removed.activeSustainedRanks.sumOf { rank ->
            masteriesCatalog.firstOrNull { it.id == masteryId }
                ?.abilities?.firstOrNull { it.rank == rank && it.sustained }
                ?.aetherCost ?: 0
        }
        val nextSustained = (current.sustainedAether - freedSustained).coerceAtLeast(0)
        val nextAether = current.aether.coerceAtMost((current.maxAether - nextSustained).coerceAtLeast(0))
        current.copy(
            masteries = current.masteries.filterNot { it.masteryId == masteryId },
            sustainedAether = nextSustained,
            aether = nextAether
        )
    }

    fun toggleAbilityUnlocked(masteryId: String, rank: Int) = updateAndSave { current ->
        val updated = current.masteries.map { m ->
            if (m.masteryId != masteryId) m
            else {
                val exists = rank in m.unlockedRanks
                val nextRanks = if (exists) {
                    if (m.unlockedRanks.size == 1) m.unlockedRanks else m.unlockedRanks - rank
                } else {
                    (m.unlockedRanks + rank).sorted()
                }
                m.copy(
                    unlockedRanks = nextRanks,
                    activeSustainedRanks = if (exists) m.activeSustainedRanks - rank else m.activeSustainedRanks
                )
            }
        }
        current.copy(masteries = updated)
    }

    fun useOrToggleAbility(masteryId: String, ability: MasteryAbility) = updateAndSave { current ->
        val mState = current.masteries.firstOrNull { it.masteryId == masteryId } ?: return@updateAndSave current
        val cost = ability.aetherCost.coerceAtLeast(0)

        if (ability.sustained) {
            val isActive = ability.rank in mState.activeSustainedRanks
            return@updateAndSave if (isActive) {
                val nextSustained = (current.sustainedAether - cost).coerceAtLeast(0)
                val nextMaxPool = (current.maxAether - nextSustained).coerceAtLeast(0)
                val nextMasteries = current.masteries.map {
                    if (it.masteryId == masteryId) it.copy(activeSustainedRanks = it.activeSustainedRanks - ability.rank) else it
                }
                current.copy(
                    masteries = nextMasteries,
                    sustainedAether = nextSustained,
                    aether = current.aether.coerceAtMost(nextMaxPool)
                )
            } else {
                val availablePool = (current.maxAether - current.sustainedAether).coerceAtLeast(0)
                if (cost > availablePool) return@updateAndSave current
                val nextSustained = current.sustainedAether + cost
                val nextMaxPool = (current.maxAether - nextSustained).coerceAtLeast(0)
                val nextMasteries = current.masteries.map {
                    if (it.masteryId == masteryId) it.copy(activeSustainedRanks = (it.activeSustainedRanks + ability.rank).distinct()) else it
                }
                current.copy(
                    masteries = nextMasteries,
                    sustainedAether = nextSustained,
                    aether = current.aether.coerceAtMost(nextMaxPool)
                )
            }
        } else {
            if (cost <= 0) return@updateAndSave current
            val nextAether = (current.aether - cost).coerceAtLeast(0)
            current.copy(aether = nextAether)
        }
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
        it.copy(xp = (it.xp + amount).coerceAtLeast(0))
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
        val next = it.domainDie.stepDown()
        if (next != null) {
            it.copy(domainDie = next, domainEventAlert = null)
        } else if (!it.lairFound) {
            it.copy(
                domainDie = UsageDie.D8,
                lairFound = true,
                domainEventAlert = "¡Guarida del Overseer encontrada! El dado cambia ahora a Dado de Salida (D8) en cada sala o pasillo nuevo."
            )
        } else {
            it.copy(
                domainDie = UsageDie.D8,
                domainEventAlert = "¡Salida del Dominio encontrada! Puedes pasar al siguiente Dominio (+50 XP) o seguir explorando."
            )
        }
    }

    fun dismissDomainEventAlert() = updateAndSave {
        it.copy(domainEventAlert = null)
    }

    fun startNewDomain() = updateAndSave {
        it.copy(
            domainDie = UsageDie.D12,
            lairFound = false,
            domainEventAlert = null,
            domainOverseerName = "",
            domainInfluence = "",
            overseerDefeated = false,
            tensionDie = it.defaultTensionDie,
            growingDarknessAlert = false
        )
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

    fun paintMapCell(row: Int, col: Int, tileType: TileType?) = updateAndSave { current ->
        val map = current.dungeonMap
        val key = DungeonMapState.key(row, col)
        val updatedCells = if (tileType == null) {
            map.cells - key
        } else {
            val existing = map.cells[key]
            map.cells + (key to MapCell(
                type = tileType,
                note = existing?.note ?: "",
                tileId = existing?.tileId,
                rotation = existing?.rotation ?: 0
            ))
        }
        current.copy(dungeonMap = map.copy(cells = updatedCells))
    }

    fun placeMapTile(row: Int, col: Int, tileType: TileType, tileId: Int, rotation: Int) = updateAndSave { current ->
        val map = current.dungeonMap
        val key = DungeonMapState.key(row, col)
        val existingNote = map.cells[key]?.note ?: ""
        val nextCell = MapCell(
            type = tileType,
            note = existingNote,
            tileId = tileId,
            rotation = ((rotation % 360) + 360) % 360
        )
        current.copy(dungeonMap = map.copy(cells = map.cells + (key to nextCell)))
    }

    fun rotateMapCell(row: Int, col: Int) = updateAndSave { current ->
        val map = current.dungeonMap
        val key = DungeonMapState.key(row, col)
        val existing = map.cells[key] ?: return@updateAndSave current
        if (existing.tileId == null) return@updateAndSave current
        val nextCell = existing.copy(rotation = (existing.rotation + 90) % 360)
        current.copy(dungeonMap = map.copy(cells = map.cells + (key to nextCell)))
    }

    fun movePlayerOnMap(row: Int, col: Int) = updateAndSave { current ->
        val map = current.dungeonMap
        val key = DungeonMapState.key(row, col)
        val updatedCells = if (key in map.cells) {
            map.cells
        } else {
            map.cells + (key to MapCell(type = TileType.ROOM))
        }
        current.copy(
            dungeonMap = map.copy(
                playerRow = row,
                playerCol = col,
                cells = updatedCells
            )
        )
    }

    fun updateMapCellNote(row: Int, col: Int, note: String) = updateAndSave { current ->
        val map = current.dungeonMap
        val key = DungeonMapState.key(row, col)
        val existing = map.cells[key] ?: MapCell(TileType.ROOM)
        current.copy(
            dungeonMap = map.copy(
                cells = map.cells + (key to existing.copy(note = note.trim()))
            )
        )
    }

    fun clearDungeonMap() = updateAndSave { current ->
        current.copy(
            dungeonMap = DungeonMapState(),
            domainDie = UsageDie.D10
        )
    }

    fun updateCampPlan(transform: (CampPlan) -> CampPlan) {
        _campPlan.update(transform)
    }

    fun adjustSupplies(
        rations: Int = 0,
        crafting: Int = 0,
        cooking: Int = 0,
        bandages: Int = 0,
        torches: Int = 0,
        lampOil: Int = 0,
        ritual: Int = 0
    ) = updateAndSave { current ->
        val s = current.supplies
        current.copy(
            supplies = s.copy(
                rations = (s.rations + rations).coerceAtLeast(0),
                craftingSupplies = (s.craftingSupplies + crafting).coerceAtLeast(0),
                cookingIngredients = (s.cookingIngredients + cooking).coerceAtLeast(0),
                bandages = (s.bandages + bandages).coerceAtLeast(0),
                torches = (s.torches + torches).coerceAtLeast(0),
                lampOil = (s.lampOil + lampOil).coerceAtLeast(0),
                ritualIngredients = (s.ritualIngredients + ritual).coerceAtLeast(0)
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

    fun adjustGold(delta: Int) = updateAndSave { current ->
        current.copy(gear = current.gear.copy(gold = (current.gear.gold + delta).coerceAtLeast(0)))
    }

    fun toggleBackpack(enabled: Boolean) = updateAndSave { current ->
        current.copy(gear = current.gear.copy(hasBackpack = enabled))
    }

    fun adjustPouches(delta: Int) = updateAndSave { current ->
        val next = (current.gear.pouchesCount + delta).coerceIn(0, 3)
        current.copy(gear = current.gear.copy(pouchesCount = next))
    }

    fun toggleBelt(enabled: Boolean) = updateAndSave { current ->
        current.copy(
            gear = current.gear.copy(
                hasBelt = enabled,
                beltQuickslots = if (enabled) current.gear.beltQuickslots.take(4) else emptyList()
            )
        )
    }

    fun addBeltQuickslot(label: String) = updateAndSave { current ->
        val clean = label.trim()
        if (clean.isEmpty() || !current.gear.hasBelt || current.gear.beltQuickslots.size >= 4) {
            return@updateAndSave current
        }
        current.copy(gear = current.gear.copy(beltQuickslots = current.gear.beltQuickslots + clean))
    }

    fun removeBeltQuickslotAt(index: Int) = updateAndSave { current ->
        if (index !in current.gear.beltQuickslots.indices) return@updateAndSave current
        val next = current.gear.beltQuickslots.filterIndexed { i, _ -> i != index }
        current.copy(gear = current.gear.copy(beltQuickslots = next))
    }

    fun equipWeaponFromTemplate(template: com.sirmamay.kernethalas.model.WeaponTemplate) = updateAndSave { current ->
        val weapon = com.sirmamay.kernethalas.model.EquippedWeapon(
            name = template.name,
            damageDie = "D6",
            damageType = template.damageType,
            skillName = template.skillName,
            speed = template.speed,
            traits = template.notes.split(",").map { it.trim() }.filter { it.isNotBlank() && it != "–" },
            twoHanded = template.twoHanded,
            slot = "Main-hand"
        )
        current.copy(gear = current.gear.copy(mainHand = weapon))
    }

    fun clearEquippedWeapon() = updateAndSave { current ->
        current.copy(gear = current.gear.copy(mainHand = null))
    }

    fun equipShieldFromTemplate(template: com.sirmamay.kernethalas.model.ShieldTemplate) = updateAndSave { current ->
        current.copy(
            gear = current.gear.copy(
                offHandShieldName = template.name,
                offHandShieldParry = template.parryBonus,
                offHandShieldIntegrity = template.maxIntegrity
            )
        )
    }

    fun adjustShieldIntegrity(delta: Int) = updateAndSave { current ->
        if (current.gear.offHandShieldName == null) return@updateAndSave current
        val next = (current.gear.offHandShieldIntegrity + delta).coerceAtLeast(0)
        current.copy(gear = current.gear.copy(offHandShieldIntegrity = next))
    }

    fun clearShield() = updateAndSave { current ->
        current.copy(
            gear = current.gear.copy(
                offHandShieldName = null,
                offHandShieldParry = 0,
                offHandShieldIntegrity = 0
            )
        )
    }

    fun equipArmorTemplate(template: com.sirmamay.kernethalas.model.ArmorTemplate) = updateAndSave { current ->
        val existingFiltered = current.gear.armorPieces.filterNot { it.zone in template.zones || it.isFullSuit }
        val newPieces = template.zones.map { zone ->
            com.sirmamay.kernethalas.model.EquippedArmorPiece(
                zone = zone,
                name = template.name,
                protection = template.protection,
                integrityDie = template.integrityDie,
                currentIntegrity = template.maxIntegrity,
                maxIntegrity = template.maxIntegrity,
                maneuverabilityPenalty = template.maneuverabilityPenalty,
                perceptionPenalty = template.perceptionPenalty,
                isFullSuit = template.isFullSuit
            )
        }
        current.copy(gear = current.gear.copy(armorPieces = existingFiltered + newPieces))
    }

    fun adjustArmorIntegrity(zone: com.sirmamay.kernethalas.model.ArmorZone, delta: Int) = updateAndSave { current ->
        val updated = current.gear.armorPieces.map { piece ->
            if (piece.zone != zone) piece
            else piece.copy(currentIntegrity = (piece.currentIntegrity + delta).coerceIn(0, piece.maxIntegrity))
        }
        current.copy(gear = current.gear.copy(armorPieces = updated))
    }

    fun removeArmorZone(zone: com.sirmamay.kernethalas.model.ArmorZone) = updateAndSave { current ->
        val updated = if (current.gear.armorPieces.firstOrNull { it.zone == zone }?.isFullSuit == true) {
            emptyList()
        } else {
            current.gear.armorPieces.filterNot { it.zone == zone }
        }
        current.copy(gear = current.gear.copy(armorPieces = updated))
    }

    fun addBagItem(
        name: String,
        quantity: Int,
        weight: com.sirmamay.kernethalas.model.ItemWeight,
        isPotion: Boolean = false,
        notes: String = ""
    ) = updateAndSave { current ->
        val clean = name.trim()
        if (clean.isEmpty()) return@updateAndSave current
        val qty = quantity.coerceAtLeast(1)
        val existingIdx = current.gear.bagItems.indexOfFirst {
            it.name.equals(clean, ignoreCase = true) && it.weight == weight && it.isPotion == isPotion
        }
        val nextList = if (existingIdx >= 0) {
            current.gear.bagItems.mapIndexed { idx, item ->
                if (idx == existingIdx) item.copy(quantity = item.quantity + qty) else item
            }
        } else {
            current.gear.bagItems + com.sirmamay.kernethalas.model.InventoryItem(
                name = clean,
                quantity = qty,
                weight = weight,
                isPotion = isPotion,
                notes = notes.trim()
            )
        }
        current.copy(gear = current.gear.copy(bagItems = nextList))
    }

    fun adjustBagItemQty(itemId: String, delta: Int) = updateAndSave { current ->
        val nextList = current.gear.bagItems.mapNotNull { item ->
            if (item.id != itemId) item
            else {
                val nq = item.quantity + delta
                if (nq <= 0) null else item.copy(quantity = nq)
            }
        }
        current.copy(gear = current.gear.copy(bagItems = nextList))
    }

    private val backupJson = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun exportCharacterJson(): String =
        backupJson.encodeToString(CharacterState.serializer(), _state.value)

    fun importCharacterJson(rawJson: String): Result<String> = runCatching {
        val imported = backupJson.decodeFromString(CharacterState.serializer(), rawJson)
        updateAndSave { imported }
        imported.name
    }

    fun selectCharacter(slotId: String) {
        val currentRoster = _roster.value
        val target = currentRoster.slots.firstOrNull { it.id == slotId } ?: return
        if (slotId == currentRoster.activeId) return
        val nextRoster = currentRoster.copy(activeId = slotId)
        _roster.value = nextRoster
        _state.value = target.state
        _campPlan.value = CampPlan()
        storage.saveRoster(nextRoster)
    }

    fun createCharacter(name: String) {
        val cleanName = name.trim().ifBlank { "Sobreviviente ${_roster.value.slots.size + 1}" }
        val newSlot = CharacterSlot(
            id = UUID.randomUUID().toString(),
            state = CharacterState().copy(name = cleanName)
        )
        val nextRoster = _roster.value.copy(
            activeId = newSlot.id,
            slots = _roster.value.slots + newSlot
        )
        _roster.value = nextRoster
        _state.value = newSlot.state
        _campPlan.value = CampPlan()
        storage.saveRoster(nextRoster)
    }

    fun deleteCharacter(slotId: String): Boolean {
        val currentRoster = _roster.value
        if (currentRoster.slots.size <= 1) return false
        val remaining = currentRoster.slots.filterNot { it.id == slotId }
        if (remaining.size == currentRoster.slots.size) return false
        val nextActive = if (currentRoster.activeId == slotId) {
            remaining.first()
        } else {
            remaining.firstOrNull { it.id == currentRoster.activeId } ?: remaining.first()
        }
        val nextRoster = CharacterRoster(activeId = nextActive.id, slots = remaining)
        _roster.value = nextRoster
        _state.value = nextActive.state
        _campPlan.value = CampPlan()
        storage.saveRoster(nextRoster)
        return true
    }

    fun updateCampaignNotes(notes: String) = updateAndSave { current ->
        current.copy(campaignNotes = notes)
    }

    fun setDomainOverseer(overseerName: String, influence: String, defeated: Boolean = false) = updateAndSave { current ->
        current.copy(
            domainOverseerName = overseerName.trim(),
            domainInfluence = influence.trim(),
            overseerDefeated = defeated
        )
    }

    fun toggleOverseerDefeated() = updateAndSave { current ->
        current.copy(overseerDefeated = !current.overseerDefeated)
    }

    fun setRotStage(stage: Int) = updateAndSave { current ->
        current.copy(rotStage = stage.coerceIn(0, 8))
    }

    fun recordMadness(
        entryText: String,
        restoreSanity: Boolean = true,
        xpDelta: Int = 0,
        maxToughnessDelta: Int = 0
    ) = updateAndSave { current ->
        val nextMaxTough = (current.maxToughness + maxToughnessDelta).coerceAtLeast(1)
        current.copy(
            sanity = if (restoreSanity) current.maxSanity else current.sanity,
            xp = (current.xp + xpDelta).coerceAtLeast(0),
            maxToughness = nextMaxTough,
            toughness = current.toughness.coerceAtMost(nextMaxTough),
            madnessHistory = listOf(entryText) + current.madnessHistory
        )
    }

    fun addPersonalGoal(goal: ActivePersonalGoal) = updateAndSave { current ->
        if (current.personalGoals.count { !it.completed } >= 2) return@updateAndSave current
        if (current.personalGoals.any { it.id == goal.id }) return@updateAndSave current
        current.copy(personalGoals = current.personalGoals + goal)
    }

    fun adjustPersonalGoalProgress(goalId: String, delta: Int) = updateAndSave { current ->
        val updated = current.personalGoals.map { g ->
            if (g.id != goalId) g
            else {
                val nextVal = (g.current + delta).coerceIn(0, g.target)
                g.copy(current = nextVal, completed = nextVal >= g.target)
            }
        }
        current.copy(personalGoals = updated)
    }

    fun removePersonalGoal(goalId: String) = updateAndSave { current ->
        current.copy(personalGoals = current.personalGoals.filterNot { it.id == goalId })
    }

    fun applyCharacterCreation(
        name: String,
        health: Int,
        toughness: Int,
        aether: Int,
        sanity: Int,
        skillBonuses: Map<String, Int>,
        resetGearForIntro: Boolean,
        createNewSlot: Boolean
    ) {
        val cleanName = name.trim().ifBlank { "Sobreviviente" }
        val baseSkills = CharacterState.defaultSkills().map { skill ->
            val bonus = skillBonuses[skill.id] ?: 0
            skill.copy(
                value = (skill.value + bonus).coerceAtMost(80),
                markedForImprovement = false
            )
        }
        val safeHp = health.coerceAtLeast(1)
        val safeTough = toughness.coerceAtLeast(1)
        val safeAether = aether.coerceAtLeast(0)
        val safeSanity = sanity.coerceAtLeast(1)

        if (createNewSlot) {
            val fresh = CharacterState(
                name = cleanName,
                level = 1,
                xp = 0,
                health = safeHp,
                maxHealth = safeHp,
                toughness = safeTough,
                maxToughness = safeTough,
                aether = safeAether,
                maxAether = safeAether,
                sustainedAether = 0,
                sanity = safeSanity,
                maxSanity = safeSanity,
                magicResistance = 20,
                exhaustion = 0,
                exhaustionResistance = 0,
                skills = baseSkills,
                gear = com.sirmamay.kernethalas.model.GearState()
            )
            val newSlot = CharacterSlot(id = UUID.randomUUID().toString(), state = fresh)
            val nextRoster = _roster.value.copy(
                activeId = newSlot.id,
                slots = _roster.value.slots + newSlot
            )
            _roster.value = nextRoster
            _state.value = fresh
            _campPlan.value = CampPlan()
            storage.saveRoster(nextRoster)
        } else {
            updateAndSave { current ->
                current.copy(
                    name = cleanName,
                    level = 1,
                    xp = 0,
                    health = safeHp,
                    maxHealth = safeHp,
                    toughness = safeTough,
                    maxToughness = safeTough,
                    aether = safeAether,
                    maxAether = safeAether,
                    sustainedAether = 0,
                    sanity = safeSanity,
                    maxSanity = safeSanity,
                    magicResistance = 20,
                    exhaustion = 0,
                    exhaustionResistance = 0,
                    skills = baseSkills,
                    gear = if (resetGearForIntro) com.sirmamay.kernethalas.model.GearState() else current.gear
                )
            }
        }
    }

    fun applyCoopSharedDomain(
        dungeonMap: DungeonMapState,
        tensionDie: UsageDie,
        defaultTensionDie: UsageDie,
        domainDie: UsageDie,
        thickDarknessActive: Boolean,
        growingDarknessAlert: Boolean,
        lairFound: Boolean = false,
        domainOverseerName: String = "",
        domainInfluence: String = "",
        overseerDefeated: Boolean = false
    ) = updateAndSave { current ->
        current.copy(
            dungeonMap = dungeonMap,
            tensionDie = tensionDie,
            defaultTensionDie = defaultTensionDie,
            domainDie = domainDie,
            lairFound = lairFound,
            domainOverseerName = domainOverseerName,
            domainInfluence = domainInfluence,
            overseerDefeated = overseerDefeated,
            thickDarknessActive = thickDarknessActive,
            growingDarknessAlert = growingDarknessAlert
        )
    }
}
