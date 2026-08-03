package com.incos.juego_final.screens

import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener
import com.badlogic.gdx.utils.ScreenUtils
import com.incos.juego_final.GameState
import com.incos.juego_final.JuegoFinal
import com.incos.juego_final.models.*

class StationSelectionScreen(game: JuegoFinal, private val station: Station) : BaseScreen(game) {

    init {
        val table = Table()
        table.setFillParent(true)
        table.center()
        stage.addActor(table)

        when (station.type) {
            StationType.ARMA -> {
                table.add(Label("CAMBIAR ARMA", game.skin)).padBottom(15f).row()
                val weapons = listOf(Weapon.rifle(), Weapon.escopeta(), Weapon.laser(), Weapon.pistolaBasica(), Weapon.espadaCaos())
                for (w in weapons) {
                    val btn = TextButton(w.name, game.skin)
                    btn.addListener(object : ClickListener() {
                        override fun clicked(event: InputEvent?, x: Float, y: Float) {
                            GameState.pendingWeaponReward = w
                            game.screen = QuestionScreen(game, targetStation = station)
                        }
                    })
                    table.add(btn).width(250f).height(40f).pad(3f).row()
                }
            }
            StationType.PERSONAJE -> {
                table.add(Label("SELECCIONA PERSONAJE", game.skin)).padBottom(15f).row()
                val characters = CharacterClass.entries
                for (c in characters) {
                    val btn = TextButton(c.name, game.skin)
                    btn.addListener(object : ClickListener() {
                        override fun clicked(event: InputEvent?, x: Float, y: Float) {
                            GameState.pendingCharacterReward = c
                            game.screen = QuestionScreen(game, targetStation = station)
                        }
                    })
                    table.add(btn).width(250f).height(40f).pad(3f).row()
                }
            }
            StationType.MATERIA -> {
                table.add(Label("SELECCIONA MATERIA", game.skin)).padBottom(15f).row()
                val subjects = listOf("Matematicas", "Fisica", "Quimica", "Biologia", "Historia", "Geografia", "Tecnologia")
                for (s in subjects) {
                    val btn = TextButton(s, game.skin)
                    btn.addListener(object : ClickListener() {
                        override fun clicked(event: InputEvent?, x: Float, y: Float) {
                            GameState.selectedSubject = s
                            game.screen = GameScreen(game)
                        }
                    })
                    table.add(btn).width(250f).height(40f).pad(3f).row()
                }
            }
            StationType.DIFICULTAD -> {
                table.add(Label("SELECCIONA DIFICULTAD", game.skin)).padBottom(15f).row()
                val diffs = listOf("Facil", "Medio", "Dificil")
                for (d in diffs) {
                    val btn = TextButton(d, game.skin)
                    btn.addListener(object : ClickListener() {
                        override fun clicked(event: InputEvent?, x: Float, y: Float) {
                            GameState.selectedDifficulty = d
                            game.screen = GameScreen(game)
                        }
                    })
                    table.add(btn).width(250f).height(40f).pad(3f).row()
                }
            }
        }

        val backBtn = TextButton("VOLVER", game.skin)
        backBtn.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) {
                game.screen = GameScreen(game)
            }
        })
        table.add(backBtn).width(120f).height(35f).padTop(15f)
    }

    override fun render(delta: Float) {
        ScreenUtils.clear(0.05f, 0.05f, 0.1f, 1f)
        super.render(delta)
    }
}
