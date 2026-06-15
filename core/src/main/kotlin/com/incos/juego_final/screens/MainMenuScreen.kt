package com.incos.juego_final.screens

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener
import com.badlogic.gdx.utils.ScreenUtils
import com.incos.juego_final.JuegoFinal

class MainMenuScreen(game: JuegoFinal) : BaseScreen(game) {

    init {
        val table = Table()
        table.setFillParent(true)
        stage.addActor(table)

        val title = Label("JUEGO EDUCATIVO - SOUL CLONE", game.skin)
        table.add(title).padBottom(50f).row()

        val playButton = TextButton("JUGAR", game.skin)
        playButton.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) {
                // Ir directo al juego (Spawn)
                game.screen = GameScreen(game)
            }
        })
        table.add(playButton).width(200f).height(50f).padBottom(10f).row()

        val exitButton = TextButton("SALIR", game.skin)
        exitButton.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) {
                Gdx.app.exit()
            }
        })
        table.add(exitButton).width(200f).height(50f)
    }

    override fun render(delta: Float) {
        ScreenUtils.clear(Color.BLACK)
        super.render(delta)
    }
}
