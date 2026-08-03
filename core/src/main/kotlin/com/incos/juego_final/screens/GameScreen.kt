package com.incos.juego_final.screens

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.Input
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.math.MathUtils
import com.badlogic.gdx.math.Rectangle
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

    private var dungeonRooms: MutableList<Room> = mutableListOf()
    private lateinit var currentRoom: Room

    private var fireTimer = 0f
    private val lastMoveDirection = Vector2(1f, 0f)
    private var bossBarrierActive = true

    // Timers
    private var stateTime = 0f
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
    private lateinit var switchWeaponButton: TextButton
    private lateinit var powerUpButton: TextButton

    private var nearestInteractable: Any? = null

    // Espada del Caos
    private var meleeSwingTimer = 0f
    private var isMeleeSwinging = false
    private var meleeDirection = 1f

    init {
        if (GameState.player == null) {
            GameState.player = Player()
            GameState.player!!.characterClass = GameState.selectedCharacter
            GameState.player!!.ammo = GameState.player!!.inventory[0].maxAmmo
        }
        player = GameState.player!!

        if (GameState.dungeonRooms.isEmpty()) createDungeon()
        dungeonRooms = GameState.dungeonRooms

        val lastPos = GameState.lastPlayerPosition
        val lastRid = GameState.lastRoomId

        if (lastPos != null && lastRid != null) {
            player.position.set(lastPos) // Eliminado el salto hacia atrás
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
        val rw = 800f; val rh = 600f; val padding = 250f

        // 1. Sala de Inicio
        val spawn = Room("spawn", 0f, 0f, rw, rh, 0, 0, mutableSetOf(Direction.EAST))
        spawn.stations.add(Station(Vector2(150f, 450f), StationType.ARMA))
        spawn.stations.add(Station(Vector2(150f, 350f), StationType.PERSONAJE))
        spawn.stations.add(Station(Vector2(150f, 250f), StationType.MATERIA))
        spawn.stations.add(Station(Vector2(150f, 150f), StationType.DIFICULTAD))
        spawn.chests.add(Chest(Vector2(rw - 150f, 450f)))
        spawn.chests.add(Chest(Vector2(rw - 150f, 150f)))

        val centerConns = mutableSetOf(Direction.WEST, Direction.NORTH, Direction.SOUTH)
        if (lvl >= 2) centerConns.add(Direction.EAST)
        val center = Room("center", rw + padding, 0f, rw, rh, 1, 0, centerConns)

        val north = Room("north", rw + padding, rh + padding, rw, rh, 1, 1, mutableSetOf(Direction.SOUTH))

        val south = Room("south", rw + padding, -(rh + padding), rw, rh, 1, -1, mutableSetOf(Direction.NORTH))

        val rooms = mutableListOf(spawn, center, north, south)

        if (lvl >= 2) {
            val east = Room("east", (rw + padding) * 2f, 0f, rw, rh, 2, 0, mutableSetOf(Direction.WEST))
            if (lvl >= 3) (east.connections as MutableSet).add(Direction.NORTH)
            if (lvl >= 4) (east.connections as MutableSet).add(Direction.SOUTH)
            rooms.add(east)
        }

        if (lvl >= 3) {
            val ne = Room("northeast", (rw + padding) * 2f, rh + padding, rw, rh, 2, 1, mutableSetOf(Direction.SOUTH))
            rooms.add(ne)
        }

        if (lvl >= 4) {
            val se = Room("southeast", (rw + padding) * 2f, -(rh + padding), rw, rh, 2, -1, mutableSetOf(Direction.NORTH))
            rooms.add(se)
        }

        if (lvl >= 5) {
            val west = Room("west", -(rw + padding), 0f, rw, rh, -1, 0, mutableSetOf(Direction.EAST))
            rooms.add(west)
            (spawn.connections as MutableSet).add(Direction.WEST)
        }

        GameState.dungeonRooms.clear()
        GameState.dungeonRooms.addAll(rooms)
        dungeonRooms = GameState.dungeonRooms

        dungeonRooms.forEach { r ->
            if (r.id != "spawn") {
                generateDenseObstacles(r)

                if (r.id == "south") {
                    val diff = GameState.selectedDifficulty
                    val hpMult = when(diff) { "Facil" -> 0.7f; "Medio" -> 1.0f; "Dificil" -> 1.5f; else -> 1.0f }
                    val dmgMult = when(diff) { "Facil" -> 0.6f; "Medio" -> 1.0f; "Dificil" -> 1.4f; else -> 1.0f }

                    val bossHp = ((1200 + (lvl * 300)) * hpMult).toInt()
                    val bossDmg = ((2 + lvl) * dmgMult).toInt().coerceAtLeast(1)

                    r.enemies.add(Enemy(bossHp, bossHp, bossDmg, 50f, Vector2(r.x + rw/2f - 80f, r.y + rh/2f), EnemyType.JEFE, lives = 20 + lvl))
                    if (lvl >= 3) {
                        r.enemies.add(Enemy(bossHp, bossHp, bossDmg, 50f, Vector2(r.x + rw/2f + 80f, r.y + rh/2f), EnemyType.JEFE, lives = 20 + lvl))
                    }
                    for (i in 0 until (2 + lvl)) r.enemies.add(spawnRandomEnemy(r))
                } else {
                    val enemyCount = when(r.id) {
                        "center" -> 3 + lvl
                        "north" -> 4 + lvl
                        "east" -> 5 + lvl
                        "west" -> 6 + lvl
                        "northeast", "southeast" -> 4 + lvl
                        else -> 0
                    }
                    for (i in 0 until enemyCount) r.enemies.add(spawnRandomEnemy(r))
                }

                if (r.id == "center") r.chests.add(Chest(Vector2(r.x + 100f, r.y + 100f)))
            }
        }
    }

    private fun generateDenseObstacles(room: Room) {
        val margin = 120f; val obsSize = 40f
        val patterns = listOf(
            listOf(Vector2(0f, 0f), Vector2(obsSize, 0f), Vector2(-obsSize, 0f), Vector2(0f, obsSize), Vector2(0f, -obsSize)),
            listOf(Vector2(0f, 0f), Vector2(obsSize, 0f), Vector2(0f, obsSize), Vector2(obsSize, obsSize)),
            listOf(Vector2(0f, 0f), Vector2(obsSize, 0f), Vector2(obsSize*2f, 0f))
        )
        val structureCount = if (room.id == "south") 4 else 6
        repeat(structureCount) {
            val startX = room.x + margin + MathUtils.random(0f, room.width - 2 * margin - 120f)
            val startY = room.y + margin + MathUtils.random(0f, room.height - 2 * margin - 120f)
            if (room.id == "south" && Vector2(startX, startY).dst(room.x + room.width/2f, room.y + room.height/2f) < 200f) return@repeat
            val isDest = MathUtils.randomBoolean(0.6f); val pattern = patterns.random()
            pattern.forEach { room.obstacles.add(Obstacle(Vector2(startX + it.x, startY + it.y), isDestructible = isDest)) }
        }
    }

    private fun spawnRandomEnemy(room: Room): Enemy {
        val lvl = GameState.currentLevel
        val diff = GameState.selectedDifficulty

        // Multiplicadores por dificultad
        val hpMult = when(diff) { "Facil" -> 0.7f; "Medio" -> 1.0f; "Dificil" -> 1.5f; else -> 1.0f }
        val dmgMult = when(diff) { "Facil" -> 0.6f; "Medio" -> 1.0f; "Dificil" -> 1.4f; else -> 1.0f }
        val speedMult = when(diff) { "Facil" -> 0.8f; "Medio" -> 1.0f; "Dificil" -> 1.2f; else -> 1.0f }

        val type = if (Math.random() > 0.8) EnemyType.RAPIDO else EnemyType.BASICO
        val hp = (((if (type == EnemyType.BASICO) 50 else 30) + (lvl * 25)) * hpMult).toInt()
        val dmg = ((1 + (lvl / 3)) * dmgMult).toInt().coerceAtLeast(1)
        val speed = (if (type == EnemyType.BASICO) 100f else 180f) * speedMult

        val enemy = Enemy(hp, hp, dmg, speed, Vector2(), type)
        var posFound = false; var attempts = 0
        while (!posFound && attempts < 30) {
            val rx = room.x + MathUtils.random(100f, room.width - 100f)
            val ry = room.y + MathUtils.random(100f, room.height - 100f)
            if (canMoveAt(rx, ry, r = room)) { enemy.position.set(rx, ry); posFound = true }
            attempts++
        }
        if (!posFound) enemy.position.set(room.x + room.width/2, room.y + room.height/2)
        enemy.lives = if (type == EnemyType.BASICO) 3 else 2
        return enemy
    }

    private fun setupUI() {
        val hudTable = Table().apply { top().left().setFillParent(true) }
        stage.addActor(hudTable)
        hpLabel = Label("", game.skin); expLabel = Label("", game.skin); weaponLabel = Label("", game.skin); ammoLabel = Label("", game.skin); subjectLabel = Label("", game.skin)
        hudTable.add(hpLabel).pad(5f).padTop(50f).left().row()
        hudTable.add(expLabel).pad(5f).left().row()
        hudTable.add(weaponLabel).pad(5f).left().row()
        hudTable.add(ammoLabel).pad(5f).left().row()
        hudTable.add(subjectLabel).pad(5f).left()

        moveJoystick = VirtualJoystick(60f).apply { setPosition(50f, 50f) }; stage.addActor(moveJoystick)
        shootButton = ShootButton(50f).apply { setPosition(650f, 60f) }; stage.addActor(shootButton)
        interactButton = TextButton("ACCION", game.skin).apply { setSize(120f, 50f); setPosition(640f, 180f); isVisible = false; addListener(object : ClickListener() { override fun clicked(event: InputEvent?, x: Float, y: Float) { handleInteraction() } }) }; stage.addActor(interactButton)
        switchWeaponButton = TextButton("CAMBIAR", game.skin).apply { setSize(120f, 50f); setPosition(500f, 60f); addListener(object : ClickListener() { override fun clicked(event: InputEvent?, x: Float, y: Float) { switchWeapon() } }) }; stage.addActor(switchWeaponButton)
        powerUpButton = TextButton("MEJORAR", game.skin).apply { setSize(140f, 50f); setPosition(640f, 250f); addListener(object : ClickListener() { override fun clicked(event: InputEvent?, x: Float, y: Float) { if (powerUpCooldownTimer <= 0 && powerUpActiveTimer <= 0) powerUpActiveTimer = 5f } }) }; stage.addActor(powerUpButton)
    }

    private fun switchWeapon() {
        player.currentWeaponIndex = (player.currentWeaponIndex + 1) % player.inventory.size
        player.ammo = if (player.currentWeapon.hasAmmo) player.currentWeapon.maxAmmo else 0
    }

    private fun handleInteraction() {
        val obj = nearestInteractable ?: return
        when (obj) {
            is Station -> { GameState.lastPlayerPosition = player.position.cpy(); GameState.lastRoomId = currentRoom.id; game.screen = StationSelectionScreen(game, obj) }
            is ItemPickup -> { GameState.lastPlayerPosition = player.position.cpy(); GameState.lastRoomId = currentRoom.id; game.screen = QuestionScreen(game, targetPickup = obj, player = player) }
            is Chest -> { GameState.lastPlayerPosition = player.position.cpy(); GameState.lastRoomId = currentRoom.id; game.screen = QuestionScreen(game, targetChest = obj, player = player) }
            is Portal -> { goToNextLevel() }
            is ItemArma -> { pickUpWeapon(obj) }
        }
    }

    private fun pickUpWeapon(item: ItemArma) {
        if (GameState.currentLevel >= 2 && player.inventory.size < 3) player.inventory.add(item.weapon)
        else player.inventory[player.currentWeaponIndex] = item.weapon
        player.ammo = if (item.weapon.hasAmmo) item.weapon.maxAmmo else 0
        currentRoom.weaponDrops.remove(item)
    }

    override fun render(delta: Float) {
        stateTime += delta; applyRewards(); handleInput(delta); update(delta)
        camera.position.set(player.position.x, player.position.y, 0f); camera.update()
        ScreenUtils.clear(0.05f, 0.05f, 0.05f, 1f)

        // 1. Dibujar Mundo
        game.batch.projectionMatrix = camera.combined
        game.batch.begin()
        dungeonRooms.forEach { room ->
            val tileSize = 32f
            var ix = room.x; while(ix < room.x + room.width) {
                var iy = room.y; while(iy < room.y + room.height) {
                    game.batch.draw(game.animationManager.floor, ix, iy, tileSize, tileSize)
                    iy += tileSize
                }
                ix += tileSize
            }
            val ds = 150f
            if (room.connections.contains(Direction.NORTH)) { ix = room.x+(room.width-ds)/2f; while(ix < room.x+(room.width+ds)/2f) { var iy = room.y+room.height; while(iy < room.y+room.height+250f) { game.batch.draw(game.animationManager.floor, ix, iy, tileSize, tileSize); iy += tileSize }; ix += tileSize } }
            if (room.connections.contains(Direction.SOUTH)) { ix = room.x+(room.width-ds)/2f; while(ix < room.x+(room.width+ds)/2f) { var iy = room.y-250f; while(iy < room.y) { game.batch.draw(game.animationManager.floor, ix, iy, tileSize, tileSize); iy += tileSize }; ix += tileSize } }
            if (room.connections.contains(Direction.EAST)) { var iy = room.y+(room.height-ds)/2f; while(iy < room.y+(room.height+ds)/2f) { ix = room.x+room.width; while(ix < room.x+room.width+250f) { game.batch.draw(game.animationManager.floor, ix, iy, tileSize, tileSize); ix += tileSize }; iy += tileSize } }
            if (room.connections.contains(Direction.WEST)) { var iy = room.y+(room.height-ds)/2f; while(iy < room.y+(room.height+ds)/2f) { ix = room.x-250f; while(ix < room.x) { game.batch.draw(game.animationManager.floor, ix, iy, tileSize, tileSize); ix += tileSize }; iy += tileSize } }
            drawRoomWallsSprites(room)
        }
        game.batch.end()

        game.shapeRenderer.projectionMatrix = camera.combined
        game.shapeRenderer.begin(com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType.Filled)
        dungeonRooms.forEach { room ->
            if (room.id == "center" && bossBarrierActive) { game.shapeRenderer.color = Color.RED; game.shapeRenderer.rect(room.x + (room.width - 150f)/2f, room.y - 10f, 150f, 25f) }
            room.weaponDrops.forEach { wd -> game.shapeRenderer.color = Color.CYAN; game.shapeRenderer.rect(wd.position.x - 10f, wd.position.y - 10f, 20f, 10f) }
            room.portal?.let { if (it.active) { game.shapeRenderer.color = Color.CYAN; game.shapeRenderer.circle(it.position.x, it.position.y, 40f); game.shapeRenderer.color = Color.BLUE; game.shapeRenderer.circle(it.position.x, it.position.y, 20f + MathUtils.sin(Gdx.graphics.frameId / 10f) * 10f) } }
        }

        if (isMeleeSwinging) {
            game.shapeRenderer.color = if (powerUpActiveTimer > 0) Color.CYAN else Color.WHITE
            val swingAngle = (meleeSwingTimer / 0.2f) * 180f - 90f
            val range = if (powerUpActiveTimer > 0) 100f else 60f
            game.shapeRenderer.rectLine(player.position.x, player.position.y, player.position.x + MathUtils.cosDeg(swingAngle)*range*meleeDirection, player.position.y + MathUtils.sinDeg(swingAngle)*range, if (powerUpActiveTimer > 0) 12f else 6f)
        }

        currentRoom.enemies.forEach { e ->
            if (e.hp < e.maxHp || e.type == EnemyType.JEFE) { game.shapeRenderer.color = Color.RED; game.shapeRenderer.rect(e.position.x - 20f, e.position.y + 25f, 40f, 5f); game.shapeRenderer.color = Color.GREEN; game.shapeRenderer.rect(e.position.x - 20f, e.position.y + 25f, 40f * (e.hp.toFloat() / e.maxHp), 5f) }
        }

        projectiles.forEach { p -> game.shapeRenderer.color = if (powerUpActiveTimer > 0) Color.ORANGE else Color.YELLOW; game.shapeRenderer.circle(p.position.x, p.position.y, if (powerUpActiveTimer > 0) 8f else 4f) }
        currentRoom.enemyProjectiles.forEach { ep -> game.shapeRenderer.color = Color.RED; game.shapeRenderer.circle(ep.position.x, ep.position.y, 6f) }
        game.shapeRenderer.end()

        game.batch.begin()
        val font = game.skin.getFont("default-font")
        dungeonRooms.forEach { r ->
            r.obstacles.forEach { obs ->
                val tex = if (obs.isDestructible) game.animationManager.crate else game.animationManager.column
                game.batch.draw(tex, obs.position.x - 20f, obs.position.y - 20f, 40f, 40f)
            }
            r.stations.forEach { s ->
                game.batch.color = when (s.type) { StationType.ARMA -> Color.BLUE; StationType.PERSONAJE -> Color.PURPLE; StationType.MATERIA -> Color.GREEN; StationType.DIFICULTAD -> Color.YELLOW }
                game.batch.draw(game.animationManager.chestNearlyOpen, s.position.x - 20f, s.position.y - 20f, 40f, 40f)
                game.batch.color = Color.WHITE
                font.draw(game.batch, s.type.name, s.position.x-30f, s.position.y+45f)
            }
            r.pickups.forEach { p ->
                if (p.active) {
                    val tex = if (p.type == PickupType.VIDA) game.animationManager.heartFull else game.animationManager.ammoSprite
                    game.batch.draw(tex, p.position.x - 15f, p.position.y - 15f, 30f, 30f)
                    font.draw(game.batch, if (p.type == PickupType.VIDA) "VIDA" else "MUNICION", p.position.x - 20f, p.position.y + 35f)
                }
            }
            r.weaponDrops.forEach { wd -> font.draw(game.batch, wd.weapon.name, wd.position.x-30f, wd.position.y+30f) }
            r.portal?.let { if (it.active) font.draw(game.batch, "PORTAL", it.position.x-30f, it.position.y+60f) }
            r.chests.forEach { c ->
                if (!c.opened) {
                    game.batch.draw(game.animationManager.chestClosed, c.position.x - 20f, c.position.y - 20f, 40f, 40f)
                } else {
                    val frame = game.animationManager.chestOpen.getKeyFrame(stateTime)
                    game.batch.draw(frame, c.position.x - 20f, c.position.y - 20f, 40f, 40f)
                }
            }
        }

        if (powerUpActiveTimer > 0 && (stateTime * 10).toInt() % 2 == 0) game.batch.color = Color.YELLOW else game.batch.color = Color.WHITE

        val pClass = player.characterClass ?: CharacterClass.PROGRAMADOR
        val pAnim = if (lastMoveDirection.len() > 0.1f) {
            game.animationManager.characterRunAnims[pClass] ?: game.animationManager.playerRun
        } else {
            game.animationManager.characterIdleAnims[pClass] ?: game.animationManager.playerIdle
        }
        val pFrame = pAnim.getKeyFrame(stateTime)

        val pFlip = lastMoveDirection.x < 0
        game.batch.draw(pFrame, player.position.x - 24f, player.position.y - 24f, 24f, 24f, 48f, 48f, if (pFlip) -1f else 1f, 1f, 0f)
        game.batch.color = Color.WHITE

        currentRoom.enemies.forEach { e ->
            if (e.type == EnemyType.JEFE) { val frame = game.animationManager.bossAnim.getKeyFrame(stateTime); game.batch.draw(frame, e.position.x - 40f, e.position.y - 40f, 80f, 80f) }
            else if (e.lives >= 2) { val frame = game.animationManager.toughMinionAnim.getKeyFrame(stateTime); game.batch.draw(frame, e.position.x - 20f, e.position.y - 20f, 40f, 40f) }
            else { val frame = game.animationManager.playerIdle.getKeyFrame(stateTime); game.batch.draw(frame, e.position.x-20, e.position.y-20, 40f, 40f) }
        }
        game.batch.end()

        game.shapeRenderer.projectionMatrix = hudCamera.combined; game.shapeRenderer.begin(com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType.Filled)
        moveJoystick.drawJoystick(game.shapeRenderer); shootButton.drawButton(game.shapeRenderer); drawMinimap(); game.shapeRenderer.end()

        game.batch.projectionMatrix = hudCamera.combined; game.batch.begin()
        drawHearts(); game.batch.end()

        updateHUD(); super.render(delta)
    }

    private fun drawRoomWallsSprites(r: Room) {
        val tw = 40f; val th = 40f; val ds = 150f
        var ix = r.x; while(ix < r.x + r.width) {
            if (!r.connections.contains(Direction.NORTH) || (ix < r.x + (r.width-ds)/2f || ix > r.x + (r.width+ds)/2f)) {
                game.batch.draw(game.animationManager.wallTop, ix, r.y + r.height - th, tw, th)
            } else {
                game.batch.draw(game.animationManager.wallSideLeft, r.x + (r.width-ds)/2f - tw, r.y + r.height, tw, 250f)
                game.batch.draw(game.animationManager.wallSideRight, r.x + (r.width+ds)/2f, r.y + r.height, tw, 250f)
                game.batch.draw(game.animationManager.doorOpen, r.x + (r.width - ds)/2f, r.y + r.height - th, ds, th)
            }
            if (!r.connections.contains(Direction.SOUTH) || (ix < r.x + (r.width-ds)/2f || ix > r.x + (r.width+ds)/2f)) {
                game.batch.draw(game.animationManager.wallMid, ix, r.y, tw, th)
            } else {
                game.batch.draw(game.animationManager.wallSideLeft, r.x + (r.width-ds)/2f - tw, r.y - 250f, tw, 250f)
                game.batch.draw(game.animationManager.wallSideRight, r.x + (r.width+ds)/2f, r.y - 250f, tw, 250f)
                game.batch.draw(game.animationManager.doorOpen, r.x + (r.width - ds)/2f, r.y, ds, th)
            }
            ix += tw
        }
        var iy = r.y; while(iy < r.y + r.height) {
            if (!r.connections.contains(Direction.WEST) || (iy < r.y + (r.height-ds)/2f || iy > r.y + (r.height+ds)/2f)) {
                game.batch.draw(game.animationManager.wallSideLeft, r.x, iy, tw, th)
            } else {
                game.batch.draw(game.animationManager.wallTop, r.x - 250f, r.y + (r.height+ds)/2f, 250f, th)
                game.batch.draw(game.animationManager.wallMid, r.x - 250f, r.y + (r.height-ds)/2f - th, 250f, th)
                game.batch.draw(game.animationManager.doorOpen, r.x, r.y + (r.height - ds)/2f, tw, ds)
            }
            if (!r.connections.contains(Direction.EAST) || (iy < r.y + (r.height-ds)/2f || iy > r.y + (r.height+ds)/2f)) {
                game.batch.draw(game.animationManager.wallSideRight, r.x + r.width - tw, iy, tw, th)
            } else {
                game.batch.draw(game.animationManager.wallTop, r.x + r.width, r.y + (r.height+ds)/2f, 250f, th)
                game.batch.draw(game.animationManager.wallMid, r.x + r.width, r.y + (r.height-ds)/2f - th, 250f, th)
                game.batch.draw(game.animationManager.doorOpen, r.x + r.width - tw, r.y + (r.height - ds)/2f, tw, ds)
            }
            iy += th
        }
    }

    private fun updateHUD() {
        hpLabel.setText("HP: ${player.hp}/${player.maxHp} | LVL: ${GameState.currentLevel}")
        expLabel.setText("EXP: ${player.experience}/100 | Monedas: ${player.coins}")
        weaponLabel.setText("Arma: ${player.currentWeapon.name}")
        ammoLabel.setText(if (player.currentWeapon.hasAmmo) "Municion: ${player.ammo}" else "INFINITA")
        if (powerUpActiveTimer > 0) { powerUpButton.setText("¡POTENCIADO!"); powerUpButton.label.setColor(Color.CYAN) }
        else if (powerUpCooldownTimer > 0) { powerUpButton.setText("${powerUpCooldownTimer.toInt()}s"); powerUpButton.label.setColor(Color.GRAY) }
        else { powerUpButton.setText("MEJORAR"); powerUpButton.label.setColor(Color.ORANGE) }
    }

    private fun drawHearts() {
        val totalHearts = player.maxHp / 20; val fullHearts = player.hp / 20
        for (i in 0 until totalHearts) {
            val tex = if (i < fullHearts) game.animationManager.heartFull else game.animationManager.heartEmpty
            game.batch.draw(tex, 20f + (i * 35f), 430f, 30f, 30f)
        }
    }

    private fun handleInput(delta: Float) {
        val moveDir = Vector2(0f, 0f)
        if (moveJoystick.direction.len() > 0.1f) { moveDir.set(moveJoystick.direction); lastMoveDirection.set(moveDir).nor() }
        else {
            if (Gdx.input.isKeyPressed(Input.Keys.W)) moveDir.y += 1f
            if (Gdx.input.isKeyPressed(Input.Keys.S)) moveDir.y -= 1f
            if (Gdx.input.isKeyPressed(Input.Keys.A)) moveDir.x -= 1f
            if (Gdx.input.isKeyPressed(Input.Keys.D)) moveDir.x += 1f
            if (moveDir.len() > 0) { moveDir.nor(); lastMoveDirection.set(moveDir) }
        }
        val displacement = moveDir.cpy().scl(player.speed * delta)
        val nextPosX = player.position.x + displacement.x
        if (canMoveAt(nextPosX, player.position.y)) player.position.x = nextPosX
        val nextPosY = player.position.y + displacement.y
        if (canMoveAt(player.position.x, nextPosY)) player.position.y = nextPosY
        fireTimer += delta; val weapon = player.currentWeapon; val fireRate = if (player.characterClass == CharacterClass.PROGRAMADOR) weapon.fireRate * 0.8f else weapon.fireRate
        if ((shootButton.isPressed || Gdx.input.isKeyPressed(Input.Keys.SPACE)) && fireTimer >= fireRate) {
            if (weapon.type == WeaponType.CUERPO_A_CUERPO) performMeleeAttack()
            else if (player.ammo > 0) { shoot(if (autoAimSystem.hasTarget()) autoAimSystem.aimDirection else lastMoveDirection); player.ammo--; fireTimer = 0f }
            fireTimer = 0f
        }
    }

    private fun canMoveAt(nx: Float, ny: Float, r: Room? = null): Boolean {
        val rect = Rectangle(nx - 20f, ny - 20f, 40f, 40f)
        val targetRoom = r ?: currentRoom
        for (obs in targetRoom.obstacles) { if (rect.overlaps(Rectangle(obs.position.x - 20f, obs.position.y - 20f, 40f, 40f))) return false }
        return isPointLegal(nx, ny) && isPointLegal(nx-18f, ny-18f) && isPointLegal(nx+18f, ny+18f)
    }

    private fun isPointLegal(px: Float, py: Float): Boolean {
        for (r in dungeonRooms) {
            if (px >= r.x + 20f && px <= r.x + r.width - 20f && py >= r.y + 20f && py <= r.y + r.height - 20f) {
                if (r.id == "center" && bossBarrierActive && py < r.y + 25f && px in (r.x + (r.width-150f)/2)..(r.x + (r.width+150f)/2)) return false
                return true
            }
            val ds = 150f
            if (r.connections.contains(Direction.NORTH) && px in (r.x+(r.width-ds)/2)..(r.x+(r.width+ds)/2) && py in (r.y+r.height-20)..(r.y+r.height+250)) return true
            if (r.connections.contains(Direction.SOUTH) && px in (r.x+(r.width-ds)/2)..(r.x+(r.width+ds)/2) && py in (r.y-250)..(r.y+20)) return true
            if (r.connections.contains(Direction.EAST) && px in (r.x+r.width-20)..(r.x+r.width+250) && py in (r.y+(r.height-ds)/2)..(r.y+(r.height+ds)/2)) return true
            if (r.connections.contains(Direction.WEST) && px in (r.x-250)..(r.x+20) && py in (r.y+(r.height-ds)/2)..(r.y+(r.height+ds)/2)) return true
        }
        return false
    }

    private fun performMeleeAttack() {
        isMeleeSwinging = true; meleeSwingTimer = 0.2f; meleeDirection *= -1
        val damage = if (powerUpActiveTimer > 0) (player.currentWeapon.damage * 2) else player.currentWeapon.damage
        val range = if (powerUpActiveTimer > 0) 100f else 60f
        val attackRect = Rectangle(player.position.x + (if (meleeDirection > 0) 0f else -range), player.position.y - 30f, range, 60f)
        val enemyIter = currentRoom.enemies.iterator(); while (enemyIter.hasNext()) { val e = enemyIter.next(); if (attackRect.overlaps(Rectangle(e.position.x-20f, e.position.y-20f, 40f, 40f))) { e.hp -= damage; if (e.hp <= 0) { if (e.type == EnemyType.JEFE) currentRoom.portal = Portal(e.position.cpy(), true); handleEnemyDeath(e); enemyIter.remove(); player.experience += 15; player.coins += 10; checkLevelUp(); GameState.enemiesDefeated++ } } }
        val obsIter = currentRoom.obstacles.iterator(); while (obsIter.hasNext()) { val o = obsIter.next(); if (o.isDestructible && attackRect.overlaps(Rectangle(o.position.x-20f, o.position.y-20f, 40f, 40f))) { o.hp--; if (o.hp <= 0) obsIter.remove() } }
    }

    private fun shoot(dir: Vector2) {
        val weapon = player.currentWeapon; val shootDir = dir.cpy().nor(); var dmg = weapon.damage; if (powerUpActiveTimer > 0) dmg = (dmg * 1.5f).toInt()
        when (weapon.type) {
            WeaponType.ESCOPETA -> { for (i in -1..1) projectiles.add(Projectile(player.position.cpy(), shootDir.cpy().rotateDeg(i * 15f).scl(400f), dmg)) }
            WeaponType.LASER -> { projectiles.add(Projectile(player.position.cpy(), shootDir.scl(1000f), dmg)) }
            else -> { projectiles.add(Projectile(player.position.cpy(), shootDir.scl(450f), dmg)) }
        }
    }

    private fun update(delta: Float) {
        if (meleeSwingTimer > 0) meleeSwingTimer -= delta else isMeleeSwinging = false
        if (powerUpActiveTimer > 0) { powerUpActiveTimer -= delta; if (powerUpActiveTimer <= 0) powerUpCooldownTimer = 15f } else if (powerUpCooldownTimer > 0) powerUpCooldownTimer -= delta
        dungeonRooms.forEach { r -> if (player.position.x in r.x..r.x+r.width && player.position.y in r.y..r.y+r.height) { if (currentRoom != r) { currentRoom = r; currentRoom.isVisited = true; currentRoom.isActive = true; projectiles.clear(); currentRoom.enemyProjectiles.clear(); GameState.lastRoomId = r.id } } }
        bossBarrierActive = dungeonRooms.any { it.id != "south" && it.id != "spawn" && it.enemies.isNotEmpty() }
        autoAimSystem.update(player, currentRoom.enemies)
        if (currentRoom.isActive) { currentRoom.enemies.forEach { enemy -> if (enemy.attackCooldown > 0) enemy.attackCooldown -= delta; if (enemy.wakeUpTimer < 1.0f) enemy.wakeUpTimer += delta else { val dir = player.position.cpy().sub(enemy.position).nor(); val moveX = dir.x * enemy.speed * delta; val moveY = dir.y * enemy.speed * delta; if (canMoveAt(enemy.position.x + moveX, enemy.position.y)) enemy.position.x += moveX; if (canMoveAt(enemy.position.x, enemy.position.y + moveY)) enemy.position.y += moveY; enemy.fireTimer += delta; if (enemy.type == EnemyType.JEFE) { enemy.specialAttackTimer += delta; if (enemy.specialAttackTimer >= 7.0f) { for (i in 0 until 12) currentRoom.enemyProjectiles.add(EnemyProjectile(enemy.position.cpy(), Vector2(1f, 0f).rotateDeg(i * 30f).scl(250f))); enemy.specialAttackTimer = 0f } else if (enemy.fireTimer >= 2.0f) { currentRoom.enemyProjectiles.add(EnemyProjectile(enemy.position.cpy(), player.position.cpy().sub(enemy.position).nor().scl(300f))); enemy.fireTimer = 0f } } else if (enemy.lives >= 2) { if (enemy.fireTimer >= 2.0f && enemy.position.dst(player.position) < 400f) { currentRoom.enemyProjectiles.add(EnemyProjectile(enemy.position.cpy(), player.position.cpy().sub(enemy.position).nor().scl(300f))); enemy.fireTimer = 0f } } ; if (enemy.position.dst(player.position) < 25f && enemy.attackCooldown <= 0) { player.hp -= enemy.damage; enemy.attackCooldown = 2.0f; if (player.hp <= 0) game.screen = GameOverScreen(game) } } } }
        val projIter = projectiles.iterator(); while (projIter.hasNext()) { val p = projIter.next(); p.position.add(p.velocity.cpy().scl(delta)); val hitObs = currentRoom.obstacles.find { Rectangle(p.position.x-4f, p.position.y-4f, 8f, 8f).overlaps(Rectangle(it.position.x-20f, it.position.y-20f, 40f, 40f)) }; if (hitObs != null) { if (hitObs.isDestructible) { hitObs.hp--; if (hitObs.hp <= 0) currentRoom.obstacles.remove(hitObs) }; projIter.remove(); continue }; val hitEnemy = currentRoom.enemies.find { p.position.dst(it.position) < 20f }; if (hitEnemy != null) { hitEnemy.hp -= p.damage; if (hitEnemy.hp <= 0) { if (hitEnemy.type == EnemyType.JEFE) currentRoom.portal = Portal(hitEnemy.position.cpy(), true); handleEnemyDeath(hitEnemy); currentRoom.enemies.remove(hitEnemy); player.experience += 15; player.coins += 10; checkLevelUp(); GameState.enemiesDefeated++ }; projIter.remove() } }
        val epIter = currentRoom.enemyProjectiles.iterator(); while (epIter.hasNext()) { val ep = epIter.next(); ep.position.add(ep.velocity.cpy().scl(delta)); if (ep.position.dst(player.position) < 20f) { player.hp -= 10; epIter.remove(); if (player.hp <= 0) game.screen = GameOverScreen(game); continue }; if (ep.position.dst(currentRoom.x + currentRoom.width/2f, currentRoom.y + currentRoom.height/2f) > 1000f) epIter.remove() }
        nearestInteractable = null; interactButton.isVisible = false
        currentRoom.stations.forEach { if (player.position.dst(it.position) < 50f) { nearestInteractable = it; interactButton.isVisible = true; interactButton.setText("ACCION") } }
        currentRoom.pickups.forEach { if (it.active && player.position.dst(it.position) < 50f) { nearestInteractable = it; interactButton.isVisible = true; interactButton.setText("ACCION") } }
        currentRoom.weaponDrops.forEach { if (player.position.dst(it.position) < 40f) { nearestInteractable = it; interactButton.isVisible = true; interactButton.setText("RECOGER") } }
        currentRoom.portal?.let { if (it.active && player.position.dst(it.position) < 60f) { nearestInteractable = it; interactButton.isVisible = true; interactButton.setText("ACCION") } }
        currentRoom.chests.forEach { if (!it.opened && player.position.dst(it.position) < 40f) { nearestInteractable = it; interactButton.isVisible = true; interactButton.setText("ACCION") } }
    }

    private fun goToNextLevel() {
        if (GameState.currentLevel < 5) { GameState.currentLevel++; projectiles.clear(); createDungeon(); val s = dungeonRooms.find { it.id == "spawn" }!!; currentRoom = s; player.position.set(s.x + s.width / 2f, s.y + s.height / 2f) }
        else game.screen = VictoryScreen(game)
    }

    private fun handleEnemyDeath(enemy: Enemy) {
        if (enemy.type == EnemyType.JEFE) currentRoom.weaponDrops.add(ItemArma(enemy.position.cpy(), Weapon.espadaCaos()))
        else { if (MathUtils.randomBoolean(0.3f)) currentRoom.pickups.add(ItemPickup(enemy.position.cpy(), PickupType.MUNICION)) }
    }

    private fun checkLevelUp() { if (player.experience >= 100) { player.level++; player.experience -= 100; player.damage += 2; player.maxHp += 5; player.hp = player.maxHp } }

    private fun drawMinimap() {
        val sx = 700f; val sy = 400f; val sz = 25f; val g = 10f
        dungeonRooms.forEach { r -> game.shapeRenderer.color = if (r == currentRoom) Color.YELLOW else (if (r.isVisited) Color.GRAY else Color(0.2f,0.2f,0.2f,0.5f)); game.shapeRenderer.rect(sx + r.gridX * (sz+g), sy + r.gridY * (sz+g), sz, sz) }
    }

    private fun applyRewards() {
        GameState.pendingWeaponReward?.let { if (GameState.currentLevel >= 2 && player.inventory.size < 3) player.inventory.add(it) else player.inventory[player.currentWeaponIndex] = it; player.ammo = if (it.hasAmmo) it.maxAmmo else 0; GameState.pendingWeaponReward = null }
        GameState.pendingCharacterReward?.let { player.characterClass = it; GameState.pendingCharacterReward = null }
    }
}
