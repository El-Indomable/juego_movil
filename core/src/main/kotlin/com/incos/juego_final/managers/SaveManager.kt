package com.incos.juego_final.managers

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.utils.Json
import com.incos.juego_final.models.GameProgress

class SaveManager {
    private val json = Json()
    private val saveFile = "save_data.json"

    fun saveProgress(progress: GameProgress) {
        try {
            val jsonString = json.toJson(progress)
            Gdx.files.local(saveFile).writeString(jsonString, false)
        } catch (e: Exception) {
            Gdx.app.error("SaveManager", "Error saving progress: ${e.message}")
        }
    }

    fun loadProgress(): GameProgress {
        try {
            val file = Gdx.files.local(saveFile)
            if (file.exists()) {
                return json.fromJson(GameProgress::class.java, file.readString())
            }
        } catch (e: Exception) {
            Gdx.app.error("SaveManager", "Error loading progress: ${e.message}")
        }
        return GameProgress() // Retorna progreso vacío si no existe
    }
}
