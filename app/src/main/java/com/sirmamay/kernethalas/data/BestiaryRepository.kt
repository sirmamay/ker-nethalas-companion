package com.sirmamay.kernethalas.data

import android.content.Context
import com.sirmamay.kernethalas.model.BestiaryDatabase
import com.sirmamay.kernethalas.model.CreatureData
import kotlinx.serialization.json.Json

class BestiaryRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun loadCreatures(): Result<List<CreatureData>> = runCatching {
        val raw = context.assets.open("bestiary.json")
            .bufferedReader()
            .use { it.readText() }
        json.decodeFromString<BestiaryDatabase>(raw).creatures
    }
}