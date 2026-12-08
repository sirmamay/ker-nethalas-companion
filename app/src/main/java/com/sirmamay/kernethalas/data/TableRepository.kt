package com.sirmamay.kernethalas.data

import android.content.Context
import com.sirmamay.kernethalas.model.ReferenceDatabase
import kotlinx.serialization.json.Json

class TableRepository(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true }

    fun loadDatabase(): ReferenceDatabase {
        return try {
            val raw = context.assets.open("tables.json").bufferedReader().use { it.readText() }
            json.decodeFromString(ReferenceDatabase.serializer(), raw)
        } catch (_: Exception) {
            ReferenceDatabase()
        }
    }
}