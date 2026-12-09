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

    private fun findRelevantChunks(chunks: List<ManualChunk>, query: String, limit: Int = 6): List<ManualChunk> {
        val terms = normalize(query)
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 3 && it !in stopWords }
            .distinct()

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