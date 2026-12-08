package com.sirmamay.kernethalas.data

import android.content.Context
import com.sirmamay.kernethalas.model.CharacterState
import kotlinx.serialization.json.Json
import java.io.File

class CharacterStorage(context: Context) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }
    private val saveFile = File(context.filesDir, "ker_nethalas_character.json")

    fun load(): CharacterState {
        return try {
            if (saveFile.exists()) {
                json.decodeFromString(CharacterState.serializer(), saveFile.readText())
            } else {
                CharacterState()
            }
        } catch (_: Exception) {
            CharacterState()
        }
    }

    fun save(state: CharacterState) {
        try {
            saveFile.writeText(json.encodeToString(CharacterState.serializer(), state))
        } catch (_: Exception) {
            // Manejo seguro si el almacenamiento falla momentáneamente
        }
    }
}