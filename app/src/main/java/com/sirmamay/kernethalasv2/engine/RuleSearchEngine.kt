package com.sirmamay.kernethalasv2.engine

import com.sirmamay.kernethalasv2.model.*
import java.text.Normalizer

enum class SearchResultKind { CURATED_RULE, CONDITION, TRAIT, TABLE, MANUAL_EXCERPT }

data class RuleSearchResult(
    val kind: SearchResultKind,
    val id: String,
    val title: String,
    val subtitle: String,
    val body: String,
    val pages: List<Int> = emptyList(),
    val tableId: String? = null,
    val score: Int = 0
)

class RuleSearchEngine(
    private val rulesIndex: List<RuleIndexEntry>,
    private val references: ReferenceDatabase,
    private val manualChunks: List<ManualChunk>
) {
    private val esToEnSynonyms: Map<String, List<String>> = mapOf(
        "sangrado" to listOf("bleeding"),
        "veneno" to listOf("poison", "poisoned", "venomous"),
        "envenenado" to listOf("poisoned", "poison"),
        "cegado" to listOf("blinded"),
        "ardiendo" to listOf("burning", "fire"),
        "aturdido" to listOf("stunned", "dazed"),
        "asustado" to listOf("frightened", "fear"),
        "miedo" to listOf("frightened", "fear", "frightening", "horrifying"),
        "derribado" to listOf("prone"),
        "enredado" to listOf("entangled"),
        "paralizado" to listOf("paralyzed"),
        "armadura" to listOf("armor", "full suit", "helmet", "integrity"),
        "daño" to listOf("damage", "damage dealt", "vulnerable", "resistant"),
        "dano" to listOf("damage", "damage dealt", "vulnerable", "resistant"),
        "sagrado" to listOf("holy", "undead"),
        "muerto" to listOf("undead", "death"),
        "iniciativa" to listOf("initiative", "surprise", "awareness"),
        "reaccion" to listOf("reaction", "parry", "dodge"),
        "pifia" to listOf("fumble", "fumbles"),
        "critico" to listOf("critical", "doubles"),
        "puerta" to listOf("door", "doors", "locked", "lockpick"),
        "cofre" to listOf("container", "containers", "locked"),
        "trampa" to listOf("trap", "traps", "disarm"),
        "campamento" to listOf("camp", "resting", "barricade", "ration"),
        "respiro" to listOf("breather"),
        "agotamiento" to listOf("exhaustion"),
        "cordura" to listOf("sanity", "madness", "resolve"),
        "locura" to listOf("madness", "sanity"),
        "antorcha" to listOf("torch", "lightsource", "lamp"),
        "luz" to listOf("lightsource", "torch", "blinded"),
        "rebuscar" to listOf("scavenge", "scavenging"),
        "botin" to listOf("spoils", "loot", "valuable", "precious", "relic"),
        "pocion" to listOf("potion", "potions", "aging"),
        "inestable" to listOf("unstable", "overseer", "influence"),
        "tension" to listOf("tension", "growing darkness"),
        "comerciante" to listOf("trader", "traders", "sell")
    )

    private val stopWords = setOf(
        "el", "la", "los", "las", "un", "una", "de", "del", "al", "en", "y", "o",
        "que", "como", "cuando", "donde", "para", "por", "con", "sin", "se", "su", "es", "si", "no"
    )

    /** Obtiene reglas contextuales ("Push") para mostrar como chips tocables en cada paso del combate. */
    fun contextualRules(ruleIds: List<String>, traits: List<String> = emptyList(), conditions: List<String> = emptyList()): List<RuleSearchResult> {
        val out = mutableListOf<RuleSearchResult>()
        ruleIds.distinct().forEach { id ->
            rulesIndex.firstOrNull { it.id == id }?.let { r ->
                out.add(
                    RuleSearchResult(
                        kind = SearchResultKind.CURATED_RULE,
                        id = r.id,
                        title = r.title,
                        subtitle = "${r.category} · p. ${r.pages.joinToString(", ")}",
                        body = r.summary,
                        pages = r.pages,
                        tableId = r.tableId,
                        score = 100
                    )
                )
            }
        }
        traits.distinct().forEach { traitRaw ->
            val baseName = traitRaw.substringBefore("(").trim()
            references.creatureTraits.firstOrNull {
                it.name.substringBefore("(").trim().equals(baseName, ignoreCase = true)
            }?.let { tr ->
                out.add(
                    RuleSearchResult(
                        kind = SearchResultKind.TRAIT,
                        id = "trait_${normalize(tr.name)}",
                        title = "Rasgo: ${tr.name}",
                        subtitle = "Rasgo de criatura · p. 119",
                        body = tr.description,
                        pages = listOf(119),
                        score = 90
                    )
                )
            }
        }
        conditions.distinct().forEach { condRaw ->
            val clean = normalize(condRaw.substringBefore("(").trim())
            references.conditions.firstOrNull {
                normalize(it.id) == clean || normalize(it.name).startsWith(clean) || normalize(it.esName).startsWith(clean)
            }?.let { c ->
                out.add(
                    RuleSearchResult(
                        kind = SearchResultKind.CONDITION,
                        id = "cond_${c.id}",
                        title = "${c.name} / ${c.esName}",
                        subtitle = "Condición · ${c.pageRef}",
                        body = c.effect,
                        pages = parsePages(c.pageRef),
                        score = 90
                    )
                )
            }
        }
        return out
    }

    /** Búsqueda global offline (Pull): reglas curadas -> condiciones -> rasgos -> tablas -> extractos del manual. */
    fun search(rawQuery: String, maxResults: Int = 12): List<RuleSearchResult> {
        val normQuery = normalize(rawQuery)
        if (normQuery.length < 2) return emptyList()

        val baseTokens = normQuery.split(Regex("\\s+")).filter { it.length >= 2 && it !in stopWords }
        if (baseTokens.isEmpty()) return emptyList()

        val expandedTokens = (baseTokens + baseTokens.flatMap { esToEnSynonyms[it].orEmpty() }).distinct()
        val results = mutableListOf<RuleSearchResult>()

        // 1. Curated rules index (highest priority)
        for (rule in rulesIndex) {
            val haystack = normalize("${rule.title} ${rule.category} ${rule.keywords.joinToString(" ")} ${rule.summary}")
            val score = scoreMatch(haystack, normQuery, expandedTokens, titleNorm = normalize(rule.title))
            if (score > 0) {
                results.add(
                    RuleSearchResult(
                        kind = SearchResultKind.CURATED_RULE,
                        id = rule.id,
                        title = rule.title,
                        subtitle = "${rule.category} · p. ${rule.pages.joinToString(", ")}",
                        body = rule.summary,
                        pages = rule.pages,
                        tableId = rule.tableId,
                        score = score + 40
                    )
                )
            }
        }

        // 2. Conditions
        for (c in references.conditions) {
            val haystack = normalize("${c.name} ${c.esName} ${c.effect}")
            val score = scoreMatch(haystack, normQuery, expandedTokens, titleNorm = normalize("${c.name} ${c.esName}"))
            if (score > 0) {
                results.add(
                    RuleSearchResult(
                        kind = SearchResultKind.CONDITION,
                        id = "cond_${c.id}",
                        title = "${c.name} (${c.esName})",
                        subtitle = "Condición · ${c.pageRef}",
                        body = c.effect,
                        pages = parsePages(c.pageRef),
                        score = score + 35
                    )
                )
            }
        }

        // 3. Creature traits
        for (tr in references.creatureTraits) {
            val haystack = normalize("${tr.name} ${tr.description}")
            val score = scoreMatch(haystack, normQuery, expandedTokens, titleNorm = normalize(tr.name))
            if (score > 0) {
                results.add(
                    RuleSearchResult(
                        kind = SearchResultKind.TRAIT,
                        id = "trait_${normalize(tr.name)}",
                        title = "Rasgo: ${tr.name}",
                        subtitle = "Rasgo de criatura · p. 119",
                        body = tr.description,
                        pages = listOf(119),
                        score = score + 30
                    )
                )
            }
        }

        // 4. Reference tables
        for (t in references.tables) {
            val haystack = normalize("${t.name} ${t.id} ${t.dieType}")
            val score = scoreMatch(haystack, normQuery, expandedTokens, titleNorm = normalize(t.name))
            if (score > 0) {
                results.add(
                    RuleSearchResult(
                        kind = SearchResultKind.TABLE,
                        id = "table_${t.id}",
                        title = t.name,
                        subtitle = "Tabla ${t.dieType} · ${t.pageRef} (${t.entries.size} entradas)",
                        body = t.entries.take(3).joinToString(" | ") { "${it.rangeLabel}: ${it.title.ifBlank { it.effect.take(45) }}" },
                        pages = parsePages(t.pageRef),
                        tableId = t.id,
                        score = score + 25
                    )
                )
            }
        }

        // 5. Raw manual chunks fallback (grouped best per page)
        val bestByPage = mutableMapOf<Int, Pair<Int, String>>()
        for (chunk in manualChunks) {
            val normText = normalize(chunk.text)
            val hits = expandedTokens.count { normText.contains(it) }
            if (hits > 0) {
                val exactBonus = if (normText.contains(normQuery)) 15 else 0
                val s = hits * 8 + exactBonus
                val prev = bestByPage[chunk.page]
                if (prev == null || s > prev.first) {
                    bestByPage[chunk.page] = s to chunk.text
                }
            }
        }
        bestByPage.entries
            .sortedByDescending { it.value.first }
            .take(5)
            .forEach { (page, pair) ->
                results.add(
                    RuleSearchResult(
                        kind = SearchResultKind.MANUAL_EXCERPT,
                        id = "manual_p$page",
                        title = "Manual oficial — Página $page",
                        subtitle = "Extracto literal · p. $page",
                        body = pair.second.take(420),
                        pages = listOf(page),
                        score = pair.first
                    )
                )
            }

        return results.sortedByDescending { it.score }.take(maxResults)
    }

    fun getManualPageText(page: Int): String =
        manualChunks.filter { it.page == page }.joinToString("\n\n") { it.text }

    private fun scoreMatch(haystack: String, normQuery: String, tokens: List<String>, titleNorm: String): Int {
        var score = 0
        if (titleNorm.contains(normQuery)) score += 45
        else if (haystack.contains(normQuery)) score += 25
        for (tok in tokens) {
            if (titleNorm.contains(tok)) score += 18
            else if (haystack.contains(tok)) score += 8
        }
        return score
    }

    private fun normalize(text: String): String =
        Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .trim()

    private fun parsePages(pageRef: String): List<Int> =
        Regex("\\d+").findAll(pageRef).mapNotNull { it.value.toIntOrNull() }.toList()
}