package com.incos.juego_final.systems

import com.badlogic.gdx.math.Vector2
import com.incos.juego_final.models.Enemy
import com.incos.juego_final.models.Player

class AutoAimSystem {
    private var targetEnemy: Enemy? = null
    val aimDirection = Vector2(1f, 0f) // Dirección por defecto a la derecha

    fun update(player: Player, enemies: List<Enemy>) {
        targetEnemy = findNearestEnemy(player, enemies)

        targetEnemy?.let { enemy ->
            // Si el enemigo está fuera de rango del arma actual, dejamos de apuntar
            if (player.position.dst(enemy.position) > player.currentWeapon.range) {
                targetEnemy = null
                return@let
            }

            // Calcular dirección hacia el enemigo
            aimDirection.set(enemy.position).sub(player.position).nor()
        }
    }

    private fun findNearestEnemy(player: Player, enemies: List<Enemy>): Enemy? {
        var nearest: Enemy? = null
        var minDistance = Float.MAX_VALUE

        for (enemy in enemies) {
            val dist = player.position.dst(enemy.position)
            if (dist < minDistance && dist <= player.currentWeapon.range) {
                minDistance = dist
                nearest = enemy
            }
        }
        return nearest
    }

    fun hasTarget(): Boolean = targetEnemy != null
    fun getTarget(): Enemy? = targetEnemy
}
