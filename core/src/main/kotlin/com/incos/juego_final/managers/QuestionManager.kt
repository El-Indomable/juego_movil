package com.incos.juego_final.managers

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.utils.Json
import com.incos.juego_final.GameState
import com.incos.juego_final.models.Question

class QuestionManager {
    private val json = Json()
    private var allQuestions = mutableListOf<Question>()

    fun loadQuestions(fileName: String) {
        try {
            val fileHandle = Gdx.files.internal(fileName)
            if (fileHandle.exists()) {
                val questionsArray = json.fromJson(Array<Question>::class.java, fileHandle.readString())
                allQuestions.clear()
                allQuestions.addAll(questionsArray)
            }
        } catch (e: Exception) {
            Gdx.app.error("QuestionManager", "Error cargando preguntas: ${e.message}")
        }
    }

    fun getQuestions(category: String?, difficulty: String): List<Question> {
        fun normalize(s: String) = s.lowercase()
            .replace("á", "a").replace("é", "e").replace("í", "i")
            .replace("ó", "o").replace("ú", "u")

        val normDiff = normalize(difficulty)

        // Si no hay categoría (materia) seleccionada, usamos todas las disponibles
        val basePool = if (category == null || category == "Aleatorio") {
            allQuestions
        } else {
            val normCat = normalize(category)
            allQuestions.filter { normalize(it.categoria) == normCat }
        }

        // Filtrar por las que no se han respondido
        val unvisited = basePool.filter { !GameState.answeredQuestions.contains(it.pregunta) }

        // Priorizar dificultad
        var filtered = unvisited.filter { normalize(it.dificultad) == normDiff }

        if (filtered.isEmpty()) filtered = unvisited
        if (filtered.isEmpty()) filtered = basePool

        return filtered.shuffled()
    }
}
