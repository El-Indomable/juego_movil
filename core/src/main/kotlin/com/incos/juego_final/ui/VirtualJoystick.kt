package com.incos.juego_final.ui

import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.scenes.scene2d.Actor
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.InputListener
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.glutils.ShapeRenderer

class VirtualJoystick(val radius: Float) : Actor() {
    val direction = Vector2(0f, 0f)
    val knobPosition = Vector2(0f, 0f)
    var isTouched = false
        private set

    init {
        setSize(radius * 2, radius * 2)
        addListener(object : InputListener() {
            override fun touchDown(event: InputEvent?, x: Float, y: Float, pointer: Int, button: Int): Boolean {
                isTouched = true
                updateKnob(x, y)
                return true
            }

            override fun touchDragged(event: InputEvent?, x: Float, y: Float, pointer: Int) {
                updateKnob(x, y)
            }

            override fun touchUp(event: InputEvent?, x: Float, y: Float, pointer: Int, button: Int) {
                isTouched = false
                knobPosition.set(0f, 0f)
                direction.set(0f, 0f)
            }
        })
    }

    private fun updateKnob(x: Float, y: Float) {
        val centerX = width / 2f
        val centerY = height / 2f

        direction.set(x - centerX, y - centerY)
        val length = direction.len()

        if (length > radius) {
            direction.scl(radius / length)
        }

        knobPosition.set(direction)

        if (length > 0) {
            direction.nor().scl(Math.min(length, radius) / radius)
        }
    }

    fun drawJoystick(renderer: ShapeRenderer) {
        val centerX = x + width / 2f
        val centerY = y + height / 2f

        renderer.set(ShapeRenderer.ShapeType.Filled)
        renderer.color = Color(0.5f, 0.5f, 0.5f, 0.5f)
        renderer.circle(centerX, centerY, radius)

        renderer.color = Color.LIGHT_GRAY
        renderer.circle(centerX + knobPosition.x, centerY + knobPosition.y, radius * 0.4f)
    }
}
