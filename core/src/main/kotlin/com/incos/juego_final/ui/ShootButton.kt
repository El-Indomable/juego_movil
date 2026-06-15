package com.incos.juego_final.ui

import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.InputListener

class ShootButton(val radius: Float) : Actor() {
    var isPressed = false
        private set

    init {
        setSize(radius * 2, radius * 2)
        addListener(object : InputListener() {
            override fun touchDown(event: InputEvent?, x: Float, y: Float, pointer: Int, button: Int): Boolean {
                isPressed = true
                return true
            }

            override fun touchUp(event: InputEvent?, x: Float, y: Float, pointer: Int, button: Int) {
                isPressed = false
            }
        })
    }

    fun drawButton(renderer: ShapeRenderer) {
        val centerX = x + width / 2f
        val centerY = y + height / 2f

        renderer.set(ShapeRenderer.ShapeType.Filled)
        renderer.color = if (isPressed) Color.GRAY else Color(0.5f, 0.5f, 0.5f, 0.5f)
        renderer.circle(centerX, centerY, radius)

        // Borde
        renderer.set(ShapeRenderer.ShapeType.Line)
        renderer.color = Color.WHITE
        renderer.circle(centerX, centerY, radius)
        renderer.set(ShapeRenderer.ShapeType.Filled)
    }
}
