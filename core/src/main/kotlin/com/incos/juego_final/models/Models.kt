package com.incos.juego_final.models

import com.badlogic.gdx.math.Vector2

enum class Direction { NORTH, SOUTH, EAST, WEST }

enum class CharacterClass(val bonusName: String, val bonusValue: Float) {
    CIENTIFICO("+20% experiencia", 1.2f),
    MATEMATICO("+20% daño", 1.2f),
    HISTORIADOR("+20% monedas", 1.2f),
    PROGRAMADOR("+20% velocidad de ataque", 1.2f),
    LOZOOR("+30% velocidad", 1.3f),
    ELFO("+10% punteria", 1.1f),
    LIZARD("+15% defensa", 1.15f),
    WIZZARD("+25% daño magico", 1.25f)
}

data class Player(
    var hp: Int = 100,
    var maxHp: Int = 100,
    var shield: Int = 50,
    var energy: Int = 100,
    var damage: Int = 10,
    var speed: Float = 220f,
    var level: Int = 1,
    var experience: Int = 0,
    var coins: Int = 0,
    val position: Vector2 = Vector2(),
    var characterClass: CharacterClass? = null,
    val inventory: MutableList<Weapon> = mutableListOf(Weapon.pistolaBasica()),
    var currentWeaponIndex: Int = 0,
    var ammo: Int = 50
) {
    val currentWeapon: Weapon get() = inventory[currentWeaponIndex]
}

data class Enemy(
    var hp: Int,
    var maxHp: Int,
    var damage: Int,
    var speed: Float,
    val position: Vector2 = Vector2(),
    val type: EnemyType,
    var wakeUpTimer: Float = 0f,
    var lives: Int = 1,
    var fireTimer: Float = 0f,
    var specialAttackTimer: Float = 0f,
    var attackCooldown: Float = 0f
)

enum class EnemyType { BASICO, RAPIDO, TANQUE, JEFE }

data class Projectile(
    val position: Vector2 = Vector2(),
    val velocity: Vector2 = Vector2(),
    var damage: Int = 10,
    var active: Boolean = true
)

data class EnemyProjectile(
    val position: Vector2 = Vector2(),
    val velocity: Vector2 = Vector2(),
    var damage: Int = 10,
    var active: Boolean = true
)

data class Chest(
    val position: Vector2 = Vector2(),
    var opened: Boolean = false,
    val rewardCoins: Int = 50,
    val rewardExp: Int = 30
)

enum class PickupType { VIDA, MUNICION }

data class ItemPickup(
    val position: Vector2,
    val type: PickupType,
    var active: Boolean = true
)

data class ItemArma(
    val position: Vector2,
    val weapon: Weapon,
    var active: Boolean = true
)

enum class StationType { ARMA, PERSONAJE, MATERIA, DIFICULTAD }

data class Station(
    val position: Vector2,
    val type: StationType,
    val rewardWeapon: Weapon? = null,
    val rewardCharacter: CharacterClass? = null,
    var used: Boolean = false
)

data class Portal(
    val position: Vector2,
    var active: Boolean = false
)

data class Room(
    val id: String,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val gridX: Int,
    val gridY: Int,
    val connections: Set<Direction> = emptySet(),
    val enemies: MutableList<Enemy> = mutableListOf(),
    val chests: MutableList<Chest> = mutableListOf(),
    val pickups: MutableList<ItemPickup> = mutableListOf(),
    val stations: MutableList<Station> = mutableListOf(),
    val weaponDrops: MutableList<ItemArma> = mutableListOf(),
    val enemyProjectiles: MutableList<EnemyProjectile> = mutableListOf(),
    val obstacles: MutableList<Obstacle> = mutableListOf(),
    var portal: Portal? = null,
    var isActive: Boolean = false,
    var isVisited: Boolean = false,
    var isCleared: Boolean = false
)

data class Obstacle(
    val position: Vector2,
    val width: Float = 40f,
    val height: Float = 40f,
    val isDestructible: Boolean,
    var hp: Int = 3
)

data class GameProgress(
    var totalCoins: Int = 0,
    var highLevel: Int = 1,
    var gamesPlayed: Int = 0
)

enum class WeaponType { PISTOLA, ESCOPETA, RIFLE, LASER, CUERPO_A_CUERPO }

data class Weapon(
    val name: String,
    val type: WeaponType,
    val damage: Int,
    val range: Float,
    val fireRate: Float,
    val rarity: String,
    val maxAmmo: Int = 100,
    val hasAmmo: Boolean = true
) {
    companion object {
        fun pistolaBasica() = Weapon("Pistola Básica", WeaponType.PISTOLA, 10, 500f, 0.5f, "Común", 180)
        fun escopeta() = Weapon("Escopeta", WeaponType.ESCOPETA, 14, 300f, 1.0f, "Rara", 60)
        fun rifle() = Weapon("Rifle de Asalto", WeaponType.RIFLE, 15, 600f, 0.2f, "Épica", 170)
        fun laser() = Weapon("Láser", WeaponType.LASER, 30, 800f, 0.7f, "Legendaria", 50)
        fun espadaCaos() = Weapon("Espada del Caos", WeaponType.CUERPO_A_CUERPO, 25, 80f, 0.4f, "Legendaria", 0, false)
    }
}

data class Question(
    val categoria: String = "",
    val dificultad: String = "",
    val pregunta: String = "",
    val opciones: List<String> = emptyList(),
    val correcta: Int = 0
)
