package com.incos.juego_final.screens

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Vector2
import com.badlogic.gdx.scenes.scene2d.InputEvent
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.Table
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener
import com.badlogic.gdx.utils.ScreenUtils
import com.incos.juego_final.GameState
import com.incos.juego_final.JuegoFinal
import com.incos.juego_final.models.*
import com.incos.juego_final.systems.AutoAimSystem
import com.incos.juego_final.ui.VirtualJoystick
import com.incos.juego_final.ui.ShootButton

class GameScreen(game: JuegoFinal) : BaseScreen(game) {
    private val player: Player
    private val projectiles = mutableListOf<Projectile>()
    private val autoAimSystem = AutoAimSystem()

    private var dungeonRooms: MutableList<Room>
    private lateinit var currentRoom: Room

    private var fireTimer = 0f
    private val lastMoveDirection = Vector2(1f, 0f)
    private var bossBarrierActive = true

    // Timers
    private var powerUpActiveTimer = 0f
    private var powerUpCooldownTimer = 0f

    // UI
    private lateinit var hpLabel: Label
    private lateinit var expLabel: Label
    private lateinit var weaponLabel: Label
    private lateinit var ammoLabel: Label
    private lateinit var subjectLabel: Label
    private lateinit var moveJoystick: VirtualJoystick
    private lateinit var shootButton: ShootButton
    private lateinit var interactButton: TextButton
    private lateinit var powerUpButton: TextButton

    private var nearestInteractable: Any? = null

    init {
        if (GameState.player == null) {
            GameState.player = Player()
            GameState.player!!.characterClass = GameState.selectedCharacter
            GameState.player!!.ammo = GameState.player!!.currentWeapon.maxAmmo
        }
        player = GameState.player!!

        if (GameState.dungeonRooms.isEmpty()) {
            createDungeon()
        }
        dungeonRooms = GameState.dungeonRooms

        val lastPos = GameState.lastPlayerPosition
        val lastRid = GameState.lastRoomId

        if (lastPos != null && lastRid != null) {
            player.position.set(lastPos).add(lastMoveDirection.cpy().scl(-80f))
            currentRoom = dungeonRooms.find { it.id == lastRid } ?: dungeonRooms[0]
            GameState.lastPlayerPosition = null
        } else {
            currentRoom = dungeonRooms.find { it.id == "spawn" }!!
            player.position.set(currentRoom.x + currentRoom.width / 2f, currentRoom.y + currentRoom.height / 2f)
        }

        currentRoom.isVisited = true
        currentRoom.isActive = true

        setupUI()
    }

    private fun createDungeon() {
        val lvl = GameState.currentLevel
        val rw = 800f
        val rh = 600f
        val padding = 200f

        // 1. Spawn Room
        val spawn = Room("spawn", 0f, 0f, rw, rh, 0, 0, setOf(Direction.EAST))
        spawn.stations.add(Station(Vector2(150f, 450f), StationType.ARMA))
        spawn.stations.add(Station(Vector2(150f, 350f), StationType.PERSONAJE))
        spawn.stations.add(Station(Vector2(150f, 250f), StationType.MATERIA))
        spawn.stations.add(Station(Vector2(150f, 150f), StationType.DIFICULTAD))

        // 2. Room Central
        val centerConns = mutableSetOf(Direction.WEST, Direction.NORTH, Direction.SOUTH)
        if (lvl > 1) centerConns.add(Direction.EAST)
        val center = Room("center", rw + padding, 0f, rw, rh, 1, 0, centerConns)
        for (i in 0 until (3 + lvl)) center.enemies.add(spawnRandomEnemy(center))
        center.chests.add(Chest(Vector2(center.x + 100, center.y + 100)))

        // 3. Room Norte
        val northConns = mutableSetOf(Direction.SOUTH)
        if (lvl >= 4) northConns.add(Direction.WEST)
        val north = Room("north", rw + padding, rh + padding, rw, rh, 1, 1, northConns)
        for (i in 0 until (4 + lvl)) north.enemies.add(spawnRandomEnemy(north))
        north.pickups.add(ItemPickup(Vector2(north.x + 150f, north.y + 150f), PickupType.MUNICION))

        // 4. Room Sur (Sala del Jefe)
        val south = Room("south", rw + padding, -(rh + padding), rw, rh, 1, -1, setOf(Direction.NORTH))
        val bossHp = 1200 + (lvl * 300)
        // DAÑO DEL JEFE ESCALA CON EL NIVEL: 2 + lvl
        south.enemies.add(Enemy(bossHp, bossHp, 2 + lvl, 50f, Vector2(south.x + rw/2, south.y + rh/2), EnemyType.JEFE, lives = 20 + lvl))

        GameState.dungeonRooms.clear()
        GameState.dungeonRooms.addAll(listOf(spawn, center, north, south))

        // Expansión Nivel 2: Este
        if (lvl >= 2) {
            val eastConns = mutableSetOf(Direction.WEST)
            if (lvl >= 3) eastConns.add(Direction.NORTH)
            if (lvl >= 5) eastConns.add(Direction.SOUTH)
            val east = Room("east", (rw + padding) * 2, 0f, rw, rh, 2, 0, eastConns)
            for (i in 0 until (5 + lvl)) east.enemies.add(spawnRandomEnemy(east))
            GameState.dungeonRooms.add(east)
        }

        // Expansión Nivel 3: Noreste
        if (lvl >= 3) {
            val eastNorth = Room("east_north", (rw + padding) * 2, rh + padding, rw, rh, 2, 1, setOf(Direction.SOUTH))
            for (i in 0 until (3 + lvl)) eastNorth.enemies.add(spawnRandomEnemy(eastNorth))
            GameState.dungeonRooms.add(eastNorth)
        }

        // Expansión Nivel 4: Noroeste (Desde sala Norte)
        if (lvl >= 4) {
            val northWest = Room("north_west", 0f, rh + padding, rw, rh, 0, 1, setOf(Direction.EAST))
            for (i in 0 until (3 + lvl)) northWest.enemies.add(spawnRandomEnemy(northWest))
            northWest.chests.add(Chest(Vector2(northWest.x + 100, northWest.y + 100)))
            GameState.dungeonRooms.add(northWest)
        }

        // Expansión Nivel 5: Sureste (Desde sala Este)
        if (lvl >= 5) {
            val eastSouth = Room("east_south", (rw + padding) * 2, -(rh + padding), rw, rh, 2, -1, setOf(Direction.NORTH))
            for (i in 0 until (6 + lvl)) eastSouth.enemies.add(spawnRandomEnemy(eastSouth))
            GameState.dungeonRooms.add(eastSouth)
        }
    }

    private fun spawnRandomEnemy(room: Room): Enemy {
        val lvl = GameState.currentLevel
        val type = if (Math.random() > 0.8) EnemyType.RAPIDO else EnemyType.BASICO
        val hp = (if (type == EnemyType.BASICO) 50 else 30) + (lvl * 20)
        // DAÑO DE PEONES: 1 + lvl / 3
        val enemy = Enemy(hp, hp, 1 + (lvl / 3), if (type == EnemyType.BASICO) 100f else 180f, Vector2(), type)
        enemy.position.set(room.x + MathUtils.random(100f, room.width - 100f), room.y + MathUtils.random(100f, room.height - 100f))
        enemy.lives = if (type == EnemyType.BASICO) 3 else 2
        return enemy
    }

    private fun setupUI() {
        val hudTable = Table()
        hudTable.top().left()
        hudTable.setFillParent(true)
        stage.addActor(hudTable)

        hpLabel = Label("", game.skin)
        expLabel = Label("", game.skin)
        weaponLabel = Label("", game.skin)
        ammoLabel = Label("", game.skin)
        subjectLabel = Label("", game.skin)

        hudTable.add(hpLabel).pad(5f).padTop(50f).left().row()
        hudTable.add(expLabel).pad(5f).left().row()
        hudTable.add(weaponLabel).pad(5f).left().row()
        hudTable.add(ammoLabel).pad(5f).left().row()
        hudTable.add(subjectLabel).pad(5f).left()

        moveJoystick = VirtualJoystick(60f)
        moveJoystick.setPosition(50f, 50f)
        stage.addActor(moveJoystick)

        shootButton = ShootButton(50f)
        shootButton.setPosition(650f, 60f)
        stage.addActor(shootButton)

        interactButton = TextButton("ACCION", game.skin)
        interactButton.setSize(120f, 50f)
        interactButton.setPosition(640f, 180f)
        interactButton.isVisible = false
        interactButton.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) { handleInteraction() }
        })
        stage.addActor(interactButton)

        powerUpButton = TextButton("MEJORAR", game.skin)
        powerUpButton.setSize(120f, 50f)
        powerUpButton.setPosition(640f, 250f)
        powerUpButton.addListener(object : ClickListener() {
            override fun clicked(event: InputEvent?, x: Float, y: Float) {
                if (powerUpCooldownTimer <= 0 && powerUpActiveTimer <= 0) powerUpActiveTimer = 5f
            }
        })
        stage.addActor(powerUpButton)
    }

    private fun handleInteraction() {
        val obj = nearestInteractable ?: return
        when (obj) {
            is Station -> { GameState.lastPlayerPosition = player.position.cpy(); GameState.lastRoomId = currentRoom.id; game.screen = StationSelectionScreen(game, obj) }
            is ItemPickup -> { GameState.lastPlayerPosition = player.position.cpy(); GameState.lastRoomId = currentRoom.id; game.screen = QuestionScreen(game, targetPickup = obj, player = player) }
            is Chest -> { GameState.lastPlayerPosition = player.position.cpy(); GameState.lastRoomId = currentRoom.id; game.screen = QuestionScreen(game, targetChest = obj, player = player) }
            is Portal -> { goToNextLevel() }
        }
    }

    override fun render(delta: Float) {
        applyRewards()
        handleInput(delta)
        update(delta)

        camera.position.set(player.position.x, player.position.y, 0f)
        camera.update()

        ScreenUtils.clear(0.05f, 0.05f, 0.05f, 1f)

        game.shapeRenderer.projectionMatrix = camera.combined
        game.shapeRenderer.begin(com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType.Filled)

        dungeonRooms.forEach { room ->
            game.shapeRenderer.color = Color(0.12f, 0.12f, 0.12f, 1f)
            game.shapeRenderer.rect(room.x, room.y, room.width, room.height)
            drawRoomWalls(room)

            if (room.id == "center" && bossBarrierActive) {
                game.shapeRenderer.color = Color.RED
                game.shapeRenderer.rect(room.x + (room.width - 150f)/2f, room.y - 10f, 150f, 25f)
            }

            room.stations.forEach { s ->
                game.shapeRenderer.color = when (s.type) {
                    StationType.ARMA -> Color.BLUE
                    StationType.PERSONAJE -> Color.PURPLE
                    StationType.MATERIA -> Color.GREEN
                    StationType.DIFICULTAD -> Color.YELLOW
                }
                if (s.used && (s.type == StationType.ARMA || s.type == StationType.PERSONAJE)) game.shapeRenderer.color = Color.BROWN
                game.shapeRenderer.rect(s.position.x - 20f, s.position.y - 20f, 40f, 40f)
            }
            room.pickups.forEach { p ->
                game.shapeRenderer.color = if (p.active) Color.YELLOW else Color.DARK_GRAY
                game.shapeRenderer.rect(p.position.x - 10f, p.position.y - 10f, 20f, 20f)
            }
            room.weaponDrops.forEach { wd ->
                if (wd.active) {
                    game.shapeRenderer.color = Color.CYAN
                    game.shapeRenderer.rect(wd.position.x - 10f, wd.position.y - 10f, 20f, 10f)
                }
            }
            room.chests.forEach { c ->
                game.shapeRenderer.color = if (c.opened) Color.BROWN else Color.GOLD
                game.shapeRenderer.rect(c.position.x - 15f, c.position.y - 15f, 30f, 30f)
            }

            // Dibujar Portal si existe
            room.portal?.let { p ->
                if (p.active) {
                    game.shapeRenderer.color = Color.CYAN
                    game.shapeRenderer.circle(p.position.x, p.position.y, 40f)
                    game.shapeRenderer.color = Color.BLUE
                    game.shapeRenderer.circle(p.position.x, p.position.y, 20f + MathUtils.sin(Gdx.graphics.frameId / 10f) * 10f)
                }
            }

            room.enemies.forEach { e ->
                game.shapeRenderer.color = when(e.type) {
                    EnemyType.BASICO -> Color.RED
                    EnemyType.RAPIDO -> Color.ORANGE
                    else -> Color.PURPLE
                }
                game.shapeRenderer.rect(e.position.x - 15f, e.position.y - 15f, 30f, 30f)
                if (e.hp < e.maxHp) {
                    game.shapeRenderer.color = Color.RED
                    game.shapeRenderer.rect(e.position.x - 25f, e.position.y + 25f, 50f, 7f)
                    game.shapeRenderer.color = Color.GREEN
                    game.shapeRenderer.rect(e.position.x - 25f, e.position.y + 25f, 50f * (e.hp.toFloat() / e.maxHp), 7f)
                }
            }
        }

        projectiles.forEach { p ->
            game.shapeRenderer.color = if (powerUpActiveTimer > 0) Color.ORANGE else (if (player.currentWeapon.type == WeaponType.LASER) Color.RED else Color.YELLOW)
            game.shapeRenderer.circle(p.position.x, p.position.y, if (powerUpActiveTimer > 0) 6f else 4f)
        }

        currentRoom.enemyProjectiles.forEach { ep ->
            game.shapeRenderer.color = Color.RED
            game.shapeRenderer.circle(ep.position.x, ep.position.y, 6f)
        }

        game.shapeRenderer.color = Color.CYAN
        game.shapeRenderer.circle(player.position.x, player.position.y, 20f)

        if (autoAimSystem.hasTarget()) {
            game.shapeRenderer.set(com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType.Line)
            game.shapeRenderer.color = Color(1f, 1f, 1f, 0.2f)
            val target = autoAimSystem.getTarget()!!
            game.shapeRenderer.line(player.position.x, player.position.y, target.position.x, target.position.y)
            game.shapeRenderer.set(com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType.Filled)
        }
        game.shapeRenderer.end()

        // Etiquetas
        game.batch.projectionMatrix = camera.combined
        game.batch.begin()
        val font = game.skin.getFont("default-font")
        dungeonRooms.forEach { room ->
            room.chests.forEach { c -> if (!c.opened) font.draw(game.batch, "COFRE", c.position.x - 25f, c.position.y + 40f) }
            room.stations.forEach { s ->
                val label = when(s.type) {
                    StationType.ARMA -> "ARMA"
                    StationType.PERSONAJE -> "SKIN"
                    StationType.MATERIA -> "MATERIA"
                    StationType.DIFICULTAD -> "DIFICULTAD"
                }
                font.draw(game.batch, label, s.position.x - 30f, s.position.y + 45f)
            }
            room.pickups.forEach { p ->
                if (p.active) {
                    val label = if (p.type == PickupType.VIDA) "VIDA" else "MUNICION"
                    font.draw(game.batch, label, p.position.x - 20f, p.position.y + 35f)
                }
            }
            room.weaponDrops.forEach { wd ->
                if (wd.active) {
                    font.draw(game.batch, wd.weapon.name, wd.position.x - 30f, wd.position.y + 30f)
                }
            }
            room.portal?.let { p -> if (p.active) font.draw(game.batch, "SIGUIENTE NIVEL", p.position.x - 60f, p.position.y + 60f) }
        }
        game.batch.end()

        game.shapeRenderer.projectionMatrix = hudCamera.combined
        game.shapeRenderer.begin(com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType.Filled)
        drawHearts()
        moveJoystick.drawJoystick(game.shapeRenderer)
        shootButton.drawButton(game.shapeRenderer)
        drawMinimap()
        game.shapeRenderer.end()

        updateHUD()
        super.render(delta)
    }

    private fun updateHUD() {
        hpLabel.setText("HP: ${player.hp}/${player.maxHp} | Room: ${currentRoom.id} | LVL: ${GameState.currentLevel}")
        expLabel.setText("EXP: ${player.experience}/100 | Monedas: ${player.coins}")
        weaponLabel.setText("Arma: ${player.currentWeapon.name}")
        ammoLabel.setText("Municion: ${player.ammo}/${player.currentWeapon.maxAmmo}")
        val barrierText = if (bossBarrierActive) "BOSS: BLOQUEADO" else "BOSS: ABIERTO"
        subjectLabel.setText("Materia: ${GameState.selectedSubject} | $barrierText")
        if (player.ammo <= 0) ammoLabel.color = Color.RED else ammoLabel.color = Color.WHITE
        if (powerUpActiveTimer > 0) { powerUpButton.setText("¡POTENCIADO!"); powerUpButton.color = Color.CYAN }
        else if (powerUpCooldownTimer > 0) { powerUpButton.setText("${powerUpCooldownTimer.toInt()}s"); powerUpButton.color = Color.GRAY }
        else { powerUpButton.setText("MEJORAR"); powerUpButton.color = Color.ORANGE }
    }

    private fun drawHearts() {
        val totalHearts = player.maxHp / 20
        val fullHearts = player.hp / 20
        for (i in 0 until totalHearts) {
            game.shapeRenderer.color = if (i < fullHearts) Color.RED else Color.DARK_GRAY
            game.shapeRenderer.rect(20f + (i * 25f), 440f, 20f, 20f)
        }
    }

    private fun drawRoomWalls(room: Room) {
        val t = 20f
        val doorSize = 150f
        game.shapeRenderer.color = Color.DARK_GRAY
        if (room.connections.contains(Direction.NORTH)) {
            game.shapeRenderer.rect(room.x, room.y + room.height - t, (room.width - doorSize) / 2f, t)
            game.shapeRenderer.rect(room.x + (room.width + doorSize) / 2f, room.y + room.height - t, (room.width - doorSize) / 2f, t)
            game.shapeRenderer.rect(room.x + (room.width - doorSize) / 2f, room.y + room.height, doorSize, 200f)
        } else game.shapeRenderer.rect(room.x, room.y + room.height - t, room.width, t)
        if (room.connections.contains(Direction.SOUTH)) {
            game.shapeRenderer.rect(room.x, room.y, (room.width - doorSize) / 2f, t)
            game.shapeRenderer.rect(room.x + (room.width + doorSize) / 2f, room.y, (room.width - doorSize) / 2f, t)
        } else game.shapeRenderer.rect(room.x, room.y, room.width, t)
        if (room.connections.contains(Direction.EAST)) {
            game.shapeRenderer.rect(room.x + room.width - t, room.y, t, (room.height - doorSize) / 2f)
            game.shapeRenderer.rect(room.x + room.width - t, room.y + (room.height + doorSize) / 2f, t, (room.height - doorSize) / 2f)
            game.shapeRenderer.rect(room.x + room.width, room.y + (room.height - doorSize) / 2f, 200f, doorSize)
        } else game.shapeRenderer.rect(room.x + room.width - t, room.y, t, room.height)
        if (room.connections.contains(Direction.WEST)) {
            game.shapeRenderer.rect(room.x, room.y, t, (room.height - doorSize) / 2f)
            game.shapeRenderer.rect(room.x, room.y + (room.height + doorSize) / 2f, t, (room.height - doorSize) / 2f)
        } else game.shapeRenderer.rect(room.x, room.y, t, room.height)
    }

    private fun handleInput(delta: Float) {
        val moveDir = Vector2(0f, 0f)
        if (moveJoystick.direction.len() > 0.1f) {
            moveDir.set(moveJoystick.direction); lastMoveDirection.set(moveDir).nor()
        } else {
            if (Gdx.input.isKeyPressed(Input.Keys.W)) moveDir.y += 1f
            if (Gdx.input.isKeyPressed(Input.Keys.S)) moveDir.y -= 1f
            if (Gdx.input.isKeyPressed(Input.Keys.A)) moveDir.x -= 1f
            if (Gdx.input.isKeyPressed(Input.Keys.D)) moveDir.x += 1f
            if (moveDir.len() > 0) { moveDir.nor(); lastMoveDirection.set(moveDir) }
        }
        val t = 20f
        val nextPos = player.position.cpy().add(moveDir.scl(player.speed * delta))
        var canMove = true
        if (currentRoom.id == "center" && nextPos.y < currentRoom.y + t && bossBarrierActive) canMove = false
        if (nextPos.x < currentRoom.x + t || nextPos.x > currentRoom.x + currentRoom.width - t) {
            val isInDoorY = nextPos.y > currentRoom.y + (currentRoom.height - 150f)/2f && nextPos.y < currentRoom.y + (currentRoom.height + 150f)/2f
            if (!(isInDoorY && (currentRoom.connections.contains(Direction.EAST) || currentRoom.connections.contains(Direction.WEST)))) canMove = false
        }
        if (nextPos.y < currentRoom.y + t || nextPos.y > currentRoom.y + currentRoom.height - t) {
            val isInDoorX = nextPos.x > currentRoom.x + (currentRoom.width - 150f)/2f && nextPos.x < currentRoom.x + (currentRoom.width + 150f)/2f
            if (!(isInDoorX && (currentRoom.connections.contains(Direction.NORTH) || currentRoom.connections.contains(Direction.SOUTH)))) canMove = false
        }
        if (canMove) player.position.set(nextPos)
        fireTimer += delta
        val actualFireRate = if (player.characterClass == CharacterClass.PROGRAMADOR) player.currentWeapon.fireRate * 0.8f else player.currentWeapon.fireRate
        if ((shootButton.isPressed || Gdx.input.isKeyPressed(Input.Keys.SPACE)) && player.ammo > 0) {
            if (fireTimer >= actualFireRate) {
                val dir = if (autoAimSystem.hasTarget()) autoAimSystem.aimDirection else lastMoveDirection
                shoot(dir); player.ammo--; fireTimer = 0f
            }
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) game.screen = PauseScreen(game)
    }

    private fun shoot(direction: Vector2) {
        val weapon = player.currentWeapon
        val shootDir = direction.cpy().nor()
        var actualDamage = if (player.characterClass == CharacterClass.MATEMATICO) (weapon.damage * 1.2f).toInt() else weapon.damage
        if (powerUpActiveTimer > 0) actualDamage = (actualDamage * 1.5f).toInt()
        when (weapon.type) {
            WeaponType.ESCOPETA -> { for (i in -1..1) projectiles.add(Projectile(player.position.cpy(), shootDir.cpy().rotateDeg(i * 15f).scl(400f), actualDamage)) }
            WeaponType.LASER -> { projectiles.add(Projectile(player.position.cpy(), shootDir.scl(1000f), actualDamage)) }
            else -> { projectiles.add(Projectile(player.position.cpy(), shootDir.scl(450f), actualDamage)) }
        }
    }

    private fun update(delta: Float) {
        if (powerUpActiveTimer > 0) { powerUpActiveTimer -= delta; if (powerUpActiveTimer <= 0) powerUpCooldownTimer = 15f }
        else if (powerUpCooldownTimer > 0) powerUpCooldownTimer -= delta

        dungeonRooms.forEach { room ->
            if (player.position.x >= room.x && player.position.x <= room.x + room.width &&
                player.position.y >= room.y && player.position.y <= room.y + room.height) {
                if (currentRoom != room) { currentRoom = room; currentRoom.isVisited = true; currentRoom.isActive = true; projectiles.clear(); currentRoom.enemyProjectiles.clear(); GameState.lastRoomId = currentRoom.id }
            }
        }
        val anyPeonsLeft = dungeonRooms.any { it.id != "south" && it.id != "spawn" && it.enemies.isNotEmpty() }
        bossBarrierActive = anyPeonsLeft
        autoAimSystem.update(player, currentRoom.enemies)
        if (currentRoom.isActive) {
            currentRoom.enemies.forEach { enemy ->
                if (enemy.attackCooldown > 0) enemy.attackCooldown -= delta
                if (enemy.wakeUpTimer < 1.0f) enemy.wakeUpTimer += delta
                else {
                    val dir = player.position.cpy().sub(enemy.position).nor(); enemy.position.add(dir.scl(enemy.speed * delta)); enemy.fireTimer += delta
                    if (enemy.type == EnemyType.JEFE) {
                        enemy.specialAttackTimer += delta
                        if (enemy.specialAttackTimer >= 7.0f) {
                            for (i in 0 until 12) {
                                val bulletDir = Vector2(1f, 0f).rotateDeg(i * 30f).scl(250f)
                                currentRoom.enemyProjectiles.add(EnemyProjectile(enemy.position.cpy(), bulletDir, enemy.damage))
                            }
                            enemy.specialAttackTimer = 0f
                        } else if (enemy.fireTimer >= 2.0f) {
                            val bulletDir = player.position.cpy().sub(enemy.position).nor().scl(300f)
                            currentRoom.enemyProjectiles.add(EnemyProjectile(enemy.position.cpy(), bulletDir, enemy.damage))
                            enemy.fireTimer = 0f
                        }
                    } else if (enemy.lives > 2) {
                        if (enemy.fireTimer >= 2.0f && enemy.position.dst(player.position) < 400f) {
                            val bulletDir = player.position.cpy().sub(enemy.position).nor().scl(300f)
                            currentRoom.enemyProjectiles.add(EnemyProjectile(enemy.position.cpy(), bulletDir, enemy.damage))
                            enemy.fireTimer = 0f
                        }
                    }
                    if (enemy.position.dst(player.position) < 25f && enemy.attackCooldown <= 0) {
                        player.hp -= enemy.damage
                        enemy.attackCooldown = 2.0f
                        if (player.hp <= 0) game.screen = GameOverScreen(game)
                    }
                }
            }
        }
        val projIter = projectiles.iterator()
        while (projIter.hasNext()) {
            val p = projIter.next(); p.position.add(p.velocity.x * delta, p.velocity.y * delta)
            if (p.position.dst(player.position) > 1000f) { projIter.remove(); continue }
            val enemyIter = currentRoom.enemies.iterator()
            while (enemyIter.hasNext()) {
                val e = enemyIter.next()
                if (p.position.dst(e.position) < 20f) {
                    e.hp -= p.damage; projIter.remove()
                    if (e.hp <= 0) {
                        if (e.type == EnemyType.JEFE) {
                            currentRoom.portal = Portal(e.position.cpy(), true)
                            handleEnemyDeath(e)
                        } else handleEnemyDeath(e)
                        enemyIter.remove(); player.experience += if (player.characterClass == CharacterClass.CIENTIFICO) 18 else 15; player.coins += if (player.characterClass == CharacterClass.HISTORIADOR) 12 else 10; checkLevelUp(); GameState.enemiesDefeated++
                    }
                    break
                }
            }
        }
        val epIter = currentRoom.enemyProjectiles.iterator()
        while (epIter.hasNext()) {
            val ep = epIter.next(); ep.position.add(ep.velocity.x * delta, ep.velocity.y * delta)
            if (ep.position.dst(player.position) > 800f) { epIter.remove(); continue }
            if (ep.position.dst(player.position) < 20f) {
                player.hp -= ep.damage
                epIter.remove()
                if (player.hp <= 0) game.screen = GameOverScreen(game)
            }
        }
        nearestInteractable = null; interactButton.isVisible = false
        currentRoom.stations.forEach { s -> if (player.position.dst(s.position) < 50f) { nearestInteractable = s; interactButton.isVisible = true } }
        currentRoom.pickups.forEach { p -> if (p.active && player.position.dst(p.position) < 40f) { nearestInteractable = p; interactButton.isVisible = true } }
        currentRoom.chests.forEach { c -> if (!c.opened && player.position.dst(c.position) < 40f) { nearestInteractable = c; interactButton.isVisible = true } }
        currentRoom.portal?.let { p -> if (p.active && player.position.dst(p.position) < 60f) { nearestInteractable = p; interactButton.isVisible = true } }
        val wdIter = currentRoom.weaponDrops.iterator()
        while (wdIter.hasNext()) {
            val wd = wdIter.next()
            if (wd.active && player.position.dst(wd.position) < 40f) { player.currentWeapon = wd.weapon; player.ammo = wd.weapon.maxAmmo; wd.active = false; wdIter.remove() }
        }
    }

    private fun goToNextLevel() {
        if (GameState.currentLevel < 5) {
            GameState.currentLevel++
            projectiles.clear()
            createDungeon()
            val spawn = dungeonRooms.find { it.id == "spawn" }!!
            currentRoom = spawn
            player.position.set(spawn.x + spawn.width / 2f, spawn.y + spawn.height / 2f)
            Gdx.app.log("GameScreen", "Nivel ${GameState.currentLevel} iniciado!")
        } else {
            game.screen = VictoryScreen(game)
        }
    }

    private fun handleEnemyDeath(enemy: Enemy) {
        if (enemy.type == EnemyType.JEFE) {
            currentRoom.pickups.add(ItemPickup(enemy.position.cpy(), PickupType.MUNICION))
            currentRoom.weaponDrops.add(ItemArma(enemy.position.cpy().add(30f, 0f), Weapon.laser()))
        } else {
            if (enemy.lives > 2) currentRoom.weaponDrops.add(ItemArma(enemy.position.cpy(), Weapon.escopeta()))
            else if (Math.random() > 0.7) currentRoom.pickups.add(ItemPickup(enemy.position.cpy(), PickupType.MUNICION))
        }
    }

    private fun checkLevelUp() {
        if (player.experience >= 100) { player.level++; player.experience -= 100; player.damage += 2; player.maxHp += 5; player.hp = player.maxHp }
    }

    private fun drawMinimap() {
        val startX = 700f; val startY = 400f; val size = 25f; val gap = 10f
        dungeonRooms.forEach { room ->
            if (!room.isVisited) game.shapeRenderer.color = Color(0.2f, 0.2f, 0.2f, 0.5f)
            else if (room == currentRoom) game.shapeRenderer.color = Color.YELLOW
            else game.shapeRenderer.color = Color.GRAY
            val mx = startX + room.gridX * (size + gap); val my = startY + room.gridY * (size + gap)
            game.shapeRenderer.rect(mx, my, size, size)
            game.shapeRenderer.color = if (room.isVisited) Color.LIGHT_GRAY else Color.DARK_GRAY
            if (room.connections.contains(Direction.EAST)) game.shapeRenderer.rect(mx + size, my + size/2 - 2, gap, 4f)
            if (room.connections.contains(Direction.NORTH)) game.shapeRenderer.rect(mx + size/2 - 2, my + size, 4f, gap)
        }
    }

    private fun applyRewards() {
        GameState.pendingWeaponReward?.let { player.currentWeapon = it; player.ammo = it.maxAmmo; GameState.pendingWeaponReward = null }
        GameState.pendingCharacterReward?.let { player.characterClass = it; GameState.pendingCharacterReward = null }
    }
}
