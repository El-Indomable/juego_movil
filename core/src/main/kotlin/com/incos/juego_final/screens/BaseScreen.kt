package com.incos.juego_final.screens

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Screen
import com.badlogic.gdx.graphics.OrthographicCamera
import com.badlogic.gdx.scenes.scene2d.Stage
import com.badlogic.gdx.utils.viewport.FitViewport
import com.badlogic.gdx.utils.viewport.Viewport
import com.incos.juego_final.JuegoFinal

abstract class BaseScreen(val game: JuegoFinal) : Screen {
    // Cámara y Viewport para el MUNDO (sigue al jugador)
    protected val camera: OrthographicCamera = OrthographicCamera()
    protected val viewport: Viewport = FitViewport(800f, 480f, camera)

    // Cámara y Viewport para el HUD (fijo en pantalla)
    protected val hudCamera: OrthographicCamera = OrthographicCamera()
    protected val hudViewport: Viewport = FitViewport(800f, 480f, hudCamera)

    // El Stage siempre usa el Viewport del HUD para que los botones no se muevan
    protected val stage: Stage = Stage(hudViewport, game.batch)

    override fun show() {
        Gdx.input.inputProcessor = stage
    }

    override fun resize(width: Int, height: Int) {
        viewport.update(width, height, false) // El mundo no necesariamente se centra
        hudViewport.update(width, height, true) // El HUD siempre se centra
    }

    override fun render(delta: Float) {
        stage.act(delta)
        stage.draw()
    }

    override fun pause() {}
    override fun resume() {}
    override fun hide() {
        Gdx.input.inputProcessor = null
    }

    override fun dispose() {
        stage.dispose()
    }
}
