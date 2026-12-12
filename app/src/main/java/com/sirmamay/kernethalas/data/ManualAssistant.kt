package com.sirmamay.kernethalas.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.Normalizer

data class ManualChunk(
    val page: Int,
    val text: String
)

data class ManualAnswer(
    val answer: String,
    val citedPages: List<Int>
)

object ManualAssistant {
    private const val PREFS_NAME = "ker_nethalas_ai_prefs"
    private const val KEY_API = "gemini_api_key"
    private const val MODEL_NAME = "gemini-3.6-flash"

    @Volatile
    private var cachedChunks: List<ManualChunk>? = null

    fun getApiKey(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_API, "")?.trim().orEmpty()
    }

    fun saveApiKey(context: Context, key: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_API, key.trim()).apply()
    }

    private fun loadChunks(context: Context): List<ManualChunk> {
        cachedChunks?.let { return it }
        val list = mutableListOf<ManualChunk>()
        try {
            val raw = context.assets.open("manual_chunks.json").bufferedReader().use { it.readText() }
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val page = obj.optInt("page", 0)
                val text = obj.optString("text", "").trim()
                if (page > 0 && text.isNotEmpty()) {
                    list.add(ManualChunk(page = page, text = text))
                }
            }
        } catch (_: Exception) {
            // Si falta el archivo o está dañado, devuelve lista vacía
        }
        cachedChunks = list
        return list
    }

    private fun normalize(text: String): String {
        val decomposed = Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
        return decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
    }

    private val stopWords = setOf(
        "el", "la", "los", "las", "un", "una", "unos", "unas", "de", "del", "al", "en",
        "y", "o", "que", "como", "cuando", "donde", "para", "por", "con", "sin", "sobre",
        "se", "su", "sus", "es", "son", "si", "no", "mas", "pero", "cual", "cuanto",
        "the", "and", "for", "with", "that", "this", "from", "what", "how", "when", "does", "are"
    )

    private val esToEnTerms: Map<String, List<String>> = mapOf(
        "sangrado" to listOf("bleeding"),
        "veneno" to listOf("poison", "poisoned"),
        "envenenado" to listOf("poisoned", "poison"),
        "cegado" to listOf("blinded"),
        "ciego" to listOf("blinded"),
        "ardiendo" to listOf("burning"),
        "fuego" to listOf("fire", "burning"),
        "aturdido" to listOf("dazed", "stunned"),
        "asustado" to listOf("frightened", "fear"),
        "miedo" to listOf("frightened", "fear"),
        "derribado" to listOf("prone"),
        "inmovilizado" to listOf("entangled", "restrained"),
        "enredado" to listOf("entangled"),
        "paralizado" to listOf("paralyzed"),
        "puerta" to listOf("door", "doors"),
        "puertas" to listOf("doors", "door"),
        "cerrada" to listOf("locked", "lock"),
        "cerradura" to listOf("lock", "lockpick", "thievery"),
        "ganzua" to listOf("lockpick", "thievery"),
        "ganzuas" to listOf("lockpick", "thievery"),
        "cofre" to listOf("container", "containers"),
        "cofres" to listOf("containers", "container"),
        "contenedor" to listOf("container", "containers"),
        "trampa" to listOf("trap", "traps"),
        "trampas" to listOf("traps", "trap"),
        "desactivar" to listOf("disarm", "dismantle"),
        "campamento" to listOf("camp", "resting"),
        "acampar" to listOf("camp", "resting"),
        "descansar" to listOf("rest", "resting", "camp"),
        "respiro" to listOf("breather"),
        "racion" to listOf("ration", "rations"),
        "raciones" to listOf("rations", "ration"),
        "barricada" to listOf("barricade"),
        "cocinar" to listOf("cooking"),
        "venda" to listOf("bandage", "bandages"),
        "vendas" to listOf("bandages", "bandage"),
        "antorcha" to listOf("torch", "lightsource"),
        "antorchas" to listOf("torches", "lightsource"),
        "luz" to listOf("lightsource", "torch", "lamp"),
        "lampara" to listOf("lamp", "lightsource"),
        "aceite" to listOf("oil", "lamp"),
        "rebuscar" to listOf("scavenge", "scavenging"),
        "botin" to listOf("spoils", "loot"),
        "tesoro" to listOf("spoils", "loot", "precious"),
        "pocion" to listOf("potion", "potions", "aging"),
        "pociones" to listOf("potions", "potion", "aging"),
        "agotamiento" to listOf("exhaustion"),
        "cordura" to listOf("sanity", "resolve"),
        "locura" to listOf("madness", "sanity"),
        "aguante" to listOf("toughness", "endurance"),
        "salud" to listOf("health", "healing", "wounds"),
        "muerte" to listOf("death", "forgiving"),
        "morir" to listOf("death", "health"),
        "eter" to listOf("aether", "sustained"),
        "armadura" to listOf("armor", "integrity"),
        "integridad" to listOf("integrity", "armor"),
        "escudo" to listOf("shield", "parry"),
        "arma" to listOf("weapon", "weapons"),
        "armas" to listOf("weapons", "weapon"),
        "dano" to listOf("damage"),
        "critico" to listOf("critical", "doubles"),
        "dobles" to listOf("doubles", "improvement"),
        "pifia" to listOf("fumble", "fumbles"),
        "iniciativa" to listOf("initiative", "surprise"),
        "sorpresa" to listOf("surprise", "stealth"),
        "sigilo" to listOf("stealth"),
        "esquivar" to listOf("dodge"),
        "parar" to listOf("parry", "defensive"),
        "reaccion" to listOf("reaction", "reactions"),
        "defensivo" to listOf("defensive"),
        "impacto" to listOf("hit", "location"),
        "debil" to listOf("weak", "spot"),
        "tension" to listOf("tension", "darkness"),
        "oscuridad" to listOf("darkness", "growing"),
        "guarida" to listOf("lair", "overseer"),
        "salida" to listOf("exit", "domain"),
        "dominio" to listOf("domain", "overseer"),
        "jefe" to listOf("overseer", "overseers"),
        "maestria" to listOf("mastery", "masteries"),
        "maestrias" to listOf("masteries", "mastery"),
        "amuleto" to listOf("amulet", "mastery"),
        "habilidad" to listOf("skill", "skills"),
        "habilidades" to listOf("skills", "improvement"),
        "nivel" to listOf("level", "leveling"),
        "experiencia" to listOf("experience", "leveling"),
        "comerciante" to listOf("trader", "traders"),
        "monedas" to listOf("coins", "currency"),
        "oro" to listOf("coins", "currency"),
        "mochila" to listOf("backpack", "encumbrance"),
        "carga" to listOf("encumbrance", "slots"),
        "cinturon" to listOf("belt", "quickslots"),
        "podredumbre" to listOf("rot"),
        "companero" to listOf("companion", "companions", "minion"),
        "cooperativo" to listOf("coop", "co-op")
    )

    private fun findRelevantChunks(chunks: List<ManualChunk>, query: String, limit: Int = 6): List<ManualChunk> {
        val baseTerms = normalize(query)
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 3 && it !in stopWords }
            .distinct()

        val terms = buildList {
            for (t in baseTerms) {
                add(t)
                esToEnTerms[t]?.let { addAll(it) }
            }
        }.distinct()

        if (terms.isEmpty()) return emptyList()

        return chunks
            .map { chunk ->
                val normText = normalize(chunk.text)
                var score = 0
                for (term in terms) {
                    var idx = normText.indexOf(term)
                    var hits = 0
                    while (idx >= 0 && hits < 5) {
                        hits++
                        idx = normText.indexOf(term, idx + term.length)
                    }
                    if (hits > 0) {
                        score += 3 + hits
                    }
                }
                chunk to score
            }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }

    suspend fun askManual(context: Context, question: String): Result<ManualAnswer> =
        withContext(Dispatchers.IO) {
            runCatching {
                val apiKey = getApiKey(context)
                require(apiKey.isNotBlank()) { "Configura tu API Key de Gemini primero." }

                val chunks = loadChunks(context)
                require(chunks.isNotEmpty()) { "No se encontró manual_chunks.json en assets." }

                val relevant = findRelevantChunks(chunks, question)
                if (relevant.isEmpty()) {
                    return@runCatching ManualAnswer(
                        answer = "No encontré fragmentos relevantes en el manual para esa pregunta. Intenta usar términos exactos del juego (en inglés o español).",
                        citedPages = emptyList()
                    )
                }

                val contextBlock = relevant.joinToString("\n\n---\n\n") { chunk ->
                    "[Página ${chunk.page}]\n${chunk.text}"
                }

                val prompt = """
                    Eres un asistente estricto de reglas para el juego de rol en solitario Ker Nethalas.
                    REGLAS OBLIGATORIAS:
                    1. Responde ÚNICAMENTE usando la información de los fragmentos del manual proporcionados abajo.
                    2. NO inventes reglas ni supongas mecánicas que no aparezcan en el texto.
                    3. Si la respuesta no está en los fragmentos, di claramente: "No aparece en los fragmentos encontrados del manual".
                    4. Responde en español, de forma clara y completa para consultar en mesa. NO uses formato Markdown (sin asteriscos ** ni #); usa viñetas simples con "•" y saltos de línea.
                    5. Cita siempre las páginas entre paréntesis, por ejemplo: (p. 42).

                    FRAGMENTOS DEL MANUAL:
                    $contextBlock

                    PREGUNTA DEL JUGADOR:
                    $question
                """.trimIndent()

                val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$MODEL_NAME:generateContent?key=$apiKey"
                val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    connectTimeout = 15000
                    readTimeout = 30000
                    doOutput = true
                }

                try {
                    val payload = JSONObject().apply {
                        put("contents", JSONArray().apply {
                            put(JSONObject().apply {
                                put("parts", JSONArray().apply {
                                    put(JSONObject().apply {
                                        put("text", prompt)
                                    })
                                })
                            })
                        })
                        put("generationConfig", JSONObject().apply {
                            put("temperature", 0.1)
                            put("maxOutputTokens", 2048)
                            put("thinkingConfig", JSONObject().apply {
                                put("thinkingLevel", "minimal")
                            })
                        })
                    }

                    conn.outputStream.use { out ->
                        out.write(payload.toString().toByteArray(Charsets.UTF_8))
                    }

                    val code = conn.responseCode
                    val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                    val responseBody = stream?.bufferedReader()?.use { it.readText() }.orEmpty()

                    if (code !in 200..299) {
                        val errMsg = runCatching {
                            JSONObject(responseBody).optJSONObject("error")?.optString("message")
                        }.getOrNull().orEmpty()
                        error("Error Gemini ($code): ${errMsg.ifBlank { "Revisa tu API Key o conexión." }}")
                    }

                    val json = JSONObject(responseBody)
                    val text = json.optJSONArray("candidates")
                        ?.optJSONObject(0)
                        ?.optJSONObject("content")
                        ?.optJSONArray("parts")
                        ?.optJSONObject(0)
                        ?.optString("text", "")
                        ?.trim()
                        .orEmpty()

                    require(text.isNotBlank()) { "Gemini devolvió una respuesta vacía." }

                    ManualAnswer(
                        answer = text,
                        citedPages = relevant.map { it.page }.distinct().sorted()
                    )
                } finally {
                    conn.disconnect()
                }
            }
        }
}