package com.incos.juego_final

import com.badlogic.gdx.math.Vector2
import com.incos.juego_final.models.CharacterClass
import com.incos.juego_final.models.Player
import com.incos.juego_final.models.Room
import com.incos.juego_final.models.Weapon

object GameState {
    var selectedSubject: String = "Matematicas"
    var selectedDifficulty: String = "Facil"
    var selectedCharacter: CharacterClass = CharacterClass.CIENTIFICO

    var score: Int = 0
    var enemiesDefeated: Int = 0
    var correctAnswers: Int = 0
    var currentLevel: Int = 1 // Control de los 5 niveles

    val answeredQuestions = mutableSetOf<String>()

    // Persistencia del Mundo
    var player: Player? = null
    var dungeonRooms = mutableListOf<Room>()
    var lastRoomId: String? = null
    var lastPlayerPosition: Vector2? = null

    var pendingWeaponReward: Weapon? = null
    var pendingCharacterReward: CharacterClass? = null

    fun reset() {
        score = 0
        enemiesDefeated = 0
        correctAnswers = 0
        currentLevel = 1
        answeredQuestions.clear()
        player = null
        dungeonRooms.clear()
        lastRoomId = null
        lastPlayerPosition = null
        pendingWeaponReward = null
        pendingCharacterReward = null
    }
}
