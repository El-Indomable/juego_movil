package com.incos.juego_final.screens

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener
import com.badlogic.gdx.utils.ScreenUtils
import com.incos.juego_final.GameState
import com.incos.juego_final.JuegoFinal

class PauseScreen(game: JuegoFinal) : BaseScreen(game) {
    init {
        val table = Table()
        table.setFillParent(true)
        stage.addActor(table)
        table.add(Label("JUEGO PAUSADO", game.skin)).padBottom(20f).row()

        val btn = TextButton("CONTINUAR", game.skin)
        btn.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) {
                game.screen = GameScreen(game)
            }
        })
        table.add(btn).width(200f).height(50f)
    }

    override fun render(delta: Float) {
        ScreenUtils.clear(0f, 0f, 0f, 0.5f)
        super.render(delta)
    }
}

class GameOverScreen(game: JuegoFinal) : BaseScreen(game) {
    init {
        val table = Table()
        table.setFillParent(true)
        stage.addActor(table)
        table.add(Label("GAME OVER", game.skin)).padBottom(20f).row()
        table.add(Label("Puntaje Final: ${GameState.score}", game.skin)).padBottom(20f).row()

        val btn = TextButton("REINTENTAR", game.skin)
        btn.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) {
                GameState.reset()
                game.screen = MainMenuScreen(game)
            }
        })
        table.add(btn).width(200f).height(50f)
    }

    override fun render(delta: Float) {
        ScreenUtils.clear(Color.RED)
        super.render(delta)
    }
}

class VictoryScreen(game: JuegoFinal) : BaseScreen(game) {
    init {
        val table = Table()
        table.setFillParent(true)
        stage.addActor(table)
        table.add(Label("VICTORIA!", game.skin)).padBottom(20f).row()

        val btn = TextButton("MENU PRINCIPAL", game.skin)
        btn.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) {
                GameState.reset()
                game.screen = MainMenuScreen(game)
            }
        })
        table.add(btn).width(200f).height(50f)
    }

    override fun render(delta: Float) {
        ScreenUtils.clear(Color.GOLD)
        super.render(delta)
    }
}

class StatisticsScreen(game: JuegoFinal) : BaseScreen(game) {
    override fun render(delta: Float) {
        ScreenUtils.clear(Color.NAVY)
        super.render(delta)
    }
}
