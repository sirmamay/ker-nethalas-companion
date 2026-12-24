package com.sirmamay.kernethalasv2.data

import android.content.Context
import com.sirmamay.kernethalasv2.model.*
import kotlinx.serialization.json.Json
import java.io.File

data class GameDataBundle(
    val bestiary: List<CreatureData>,
    val references: ReferenceDatabase,
    val campaign: CampaignTablesDatabase,
    val gearSi: GearCatalogDatabase,
    val masteries: List<MasteryEntry>,
    val rulesIndex: List<RuleIndexEntry>,
    val manualChunks: List<ManualChunk>
)

object ConditionCatalog {
    val quickConditions = listOf(
        "Bleeding (1)", "Poisoned (1)", "Burning",
        "Frightened", "Stunned", "Prone"
    )

    private val knownTokens = listOf(
        "Bleeding", "Poisoned", "Burning", "Frightened", "Stunned",
        "Prone", "Blinded", "Entangled", "Dazed", "Cursed",
        "Corrupting", "Exhaustion", "Disease", "Paralyzed"
    )

    fun extractFromAssets(
        rules: List<Any>,
        bestiary: List<CreatureData>
    ): List<String> {
        val fromRules = rules.flatMap { r ->
            val blob = r.toString()
            knownTokens.filter { tok -> blob.contains(tok, ignoreCase = true) }
        }
        val fromCreatures = bestiary.flatMap { c ->
            val blob = buildString {
                append(c.name).append(' ')
                append(c.type).append(' ')
                append(c.actions.joinToString(" ") { "${it.name} ${it.description}" })
            }
            knownTokens.filter { tok -> blob.contains(tok, ignoreCase = true) }
        }
        return (quickConditions + fromRules + fromCreatures)
            .map { it.trim() }
            .distinctBy { it.lowercase() }
    }
}

class AssetRepository(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private fun readAsset(name: String): String =
        context.assets.open(name).bufferedReader(Charsets.UTF_8).use { it.readText() }

    fun loadAll(): GameDataBundle {
        val bestiary = json.decodeFromString<BestiaryDatabase>(readAsset("bestiary_v2.json")).creatures
        val references = json.decodeFromString<ReferenceDatabase>(readAsset("tables_v2.json"))
        val campaign = json.decodeFromString<CampaignTablesDatabase>(readAsset("campaign_tables.json"))
        val gear = json.decodeFromString<GearCatalogDatabase>(readAsset("gear_catalog.json"))
        val masteries = json.decodeFromString<MasteriesDatabase>(readAsset("masteries_v2.json")).masteries
        val rulesIndex = json.decodeFromString<RulesIndexDatabase>(readAsset("rules_index.json")).rules
        val manualChunks = json.decodeFromString<List<ManualChunk>>(readAsset("manual_chunks_v2.json"))

        return GameDataBundle(
            bestiary = bestiary,
            references = references,
            campaign = campaign,
            gearSi = gear,
            masteries = masteries,
            rulesIndex = rulesIndex,
            manualChunks = manualChunks
        )
    }
}

class LocalSessionStorage(context: Context) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val characterFile = File(context.filesDir, "character_v2.json")
    private val houseRulesFile = File(context.filesDir, "house_rules_v2.json")
    private val activeCombatFile = File(context.filesDir, "active_combat_v2.json")
    private val explorationFile = File(context.filesDir, "exploration_v2.json")

    fun loadExploration(): ExplorationState = runCatching {
        if (explorationFile.exists()) json.decodeFromString<ExplorationState>(explorationFile.readText())
        else ExplorationState()
    }.getOrElse { ExplorationState() }

    fun saveExploration(state: ExplorationState) {
        runCatching { explorationFile.writeText(json.encodeToString(ExplorationState.serializer(), state)) }
    }

    fun loadCharacter(): CharacterState = runCatching {
        if (characterFile.exists()) json.decodeFromString<CharacterState>(characterFile.readText())
        else CharacterState.sirmamayPreset()
    }.getOrElse { CharacterState.sirmamayPreset() }

    fun saveCharacter(state: CharacterState) {
        runCatching { characterFile.writeText(json.encodeToString(CharacterState.serializer(), state)) }
    }

    fun loadHouseRules(): HouseRulesConfig = runCatching {
        if (houseRulesFile.exists()) json.decodeFromString<HouseRulesConfig>(houseRulesFile.readText())
        else HouseRulesConfig()
    }.getOrElse { HouseRulesConfig() }

    fun saveHouseRules(config: HouseRulesConfig) {
        runCatching { houseRulesFile.writeText(json.encodeToString(HouseRulesConfig.serializer(), config)) }
    }

    fun loadActiveCombat(): CombatState? = runCatching {
        if (activeCombatFile.exists()) json.decodeFromString<CombatState>(activeCombatFile.readText())
        else null
    }.getOrNull()

    fun saveActiveCombat(state: CombatState?) {
        runCatching {
            if (state == null) {
                if (activeCombatFile.exists()) activeCombatFile.delete()
            } else {
                val slim = state.copy(undoStack = emptyList())
                activeCombatFile.writeText(json.encodeToString(CombatState.serializer(), slim))
            }
        }
    }

fun loadTilesIndex(context: Context): List<TileEntry> {
    val jsonParser = Json { ignoreUnknownKeys = true }
    return runCatching {
        val raw = context.assets.open("map_tiles/tiles_index.json").bufferedReader().use { it.readText() }
        jsonParser.decodeFromString<TileIndexFile>(raw).tiles
    }.getOrElse {
        context.assets.list("map_tiles")
            .orEmpty()
            .filter { it.endsWith(".png", ignoreCase = true) }
            .sorted()
            .mapIndexed { idx, name ->
                TileEntry(roll = idx + 1, file = "map_tiles/", category = "tile")
            }
    }
}
}