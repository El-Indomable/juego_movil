package com.incos.juego_final.screens

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener
import com.badlogic.gdx.utils.Align
import com.badlogic.gdx.utils.ScreenUtils
import com.incos.juego_final.GameState
import com.incos.juego_final.JuegoFinal
import com.incos.juego_final.models.*

class QuestionScreen(
    game: JuegoFinal,
    private val targetChest: Chest? = null,
    private val targetPickup: ItemPickup? = null,
    private val targetStation: Station? = null,
    private val player: Player? = null
) : BaseScreen(game) {
    private var currentQuestion: Question? = null
    private lateinit var rootTable: Table

    init {
        val questions = game.questionManager.getQuestions(GameState.selectedSubject, GameState.selectedDifficulty)

        rootTable = Table()
        rootTable.setFillParent(true)
        stage.addActor(rootTable)

        if (questions.isNotEmpty()) {
            currentQuestion = questions.first()
            setupQuestionUI()
        } else {
            rootTable.add(Label("SIN PREGUNTAS PARA: ${GameState.selectedSubject}", game.skin)).row()
            val btn = TextButton("VOLVER", game.skin)
            btn.addListener(object : ClickListener() {
                override fun clicked(event: InputEvent?, x: Float, y: Float) {
                    game.screen = GameScreen(game)
                }
            })
            rootTable.add(btn).padTop(20f)
        }
    }

    private fun setupQuestionUI() {
        rootTable.clear()
        val q = currentQuestion ?: return

        val questionLabel = Label(q.pregunta, game.skin)
        questionLabel.wrap = true
        questionLabel.setAlignment(Align.center)
        rootTable.add(questionLabel).width(600f).padBottom(40f).row()

        for (i in q.opciones.indices) {
            val btn = TextButton("${i + 1}. ${q.opciones[i]}", game.skin)
            btn.addListener(object : ClickListener() {
                override fun clicked(event: InputEvent?, x: Float, y: Float) {
                    if (i == q.correcta) {
                        // Guardar que esta pregunta ya se respondió
                        GameState.answeredQuestions.add(q.pregunta)
                        handleCorrectAnswer()
                        showFeedback("Respondiste bien Choquito", Color.GREEN)
                    } else {
                        GameState.pendingWeaponReward = null
                        GameState.pendingCharacterReward = null
                        showFeedback("Estas mal Choquito..", Color.RED)
                    }
                }
            })
            rootTable.add(btn).width(500f).height(50f).padBottom(10f).row()
        }
    }

    private fun showFeedback(message: String, color: Color) {
        rootTable.clear()
        val label = Label(message, game.skin)
        label.color = color
        rootTable.add(label).padBottom(40f).row()

        val continueBtn = TextButton("CONTINUAR", game.skin)
        continueBtn.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) {
                game.screen = GameScreen(game)
            }
        })
        rootTable.add(continueBtn).width(200f).height(60f)
    }

    private fun handleCorrectAnswer() {
        GameState.correctAnswers++
        GameState.score += 20
        targetChest?.opened = true
        targetPickup?.let {
            it.active = false
            GameState.player?.let { p ->
                if (it.type == PickupType.VIDA) p.hp = Math.min(p.maxHp, p.hp + 50)
                else p.ammo = Math.min(p.currentWeapon.maxAmmo, p.ammo + 150)
            }
        }
        targetStation?.let { it.used = true }
    }

    override fun render(delta: Float) {
        ScreenUtils.clear(Color.DARK_GRAY)
        super.render(delta)
    }
}
