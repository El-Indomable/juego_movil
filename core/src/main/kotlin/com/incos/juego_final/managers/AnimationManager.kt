package com.incos.juego_final.managers

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.Animation
import com.badlogic.gdx.graphics.g2d.TextureRegion
import com.badlogic.gdx.utils.Array as GdxArray
import com.badlogic.gdx.utils.GdxRuntimeException
import com.incos.juego_final.models.CharacterClass

class AnimationManager {
    private val allTextures = mutableListOf<Texture>()

    // Texturas de Mundo
    lateinit var floor: TextureRegion
    lateinit var wallMid: TextureRegion
    lateinit var wallTop: TextureRegion
    lateinit var wallSideLeft: TextureRegion
    lateinit var wallSideRight: TextureRegion
    lateinit var doorOpen: TextureRegion

    // Obstáculos
    lateinit var crate: TextureRegion
    lateinit var column: TextureRegion

    // Texturas de UI y Objetos
    lateinit var heartFull: TextureRegion
    lateinit var heartEmpty: TextureRegion
    lateinit var chestClosed: TextureRegion
    lateinit var chestNearlyOpen: TextureRegion
    lateinit var chestOpen: Animation<TextureRegion>
    lateinit var ammoSprite: TextureRegion

    // Animaciones Jugador
    lateinit var playerIdle: Animation<TextureRegion>
    lateinit var playerRun: Animation<TextureRegion>
    lateinit var swordSprite: TextureRegion

    // Animaciones Enemigos
    lateinit var slimeAnim: Animation<TextureRegion>
    lateinit var skeletonAnim: Animation<TextureRegion>
    lateinit var zombieAnim: Animation<TextureRegion>
    lateinit var bossAnim: Animation<TextureRegion>
    lateinit var toughMinionAnim: Animation<TextureRegion>

    // Mapas de animaciones para personajes
    val characterIdleAnims = mutableMapOf<CharacterClass, Animation<TextureRegion>>()
    val characterRunAnims = mutableMapOf<CharacterClass, Animation<TextureRegion>>()

    fun load() {
        val path = "0x72_DungeonTilesetII_v1.7/0x72_DungeonTilesetII_v1.7/frames/"

        // Mundo
        floor = findAndLoad("floor_1.png", path)
        wallMid = findAndLoad("wall_mid.png", path)
        wallTop = findAndLoad("wall_top_mid.png", path)
        wallSideLeft = try { findAndLoad("wall_left.png", path) } catch(e: Exception) { findAndLoad("wall_side_mid_left.png", path) }
        wallSideRight = try { findAndLoad("wall_right.png", path) } catch(e: Exception) { findAndLoad("wall_side_mid_right.png", path) }
        doorOpen = try { findAndLoad("doors_leaf_open.png", path) } catch(e: Exception) { floor }

        // Obstáculos
        crate = findAndLoad("crate.png", path)
        column = findAndLoad("column.png", path)

        // UI
        heartFull = findAndLoad("ui_heart_full.png", path)
        heartEmpty = findAndLoad("ui_heart_empty.png", path)

        // Priorizar la nueva imagen 'munic.png' enviada por el usuario
        ammoSprite = try {
            findAndLoad("munic.png", path)
        } catch(e: Exception) {
            try { findAndLoad("municion.png", path) } catch(e2: Exception) { crate }
        }

        // Cofres
        chestClosed = findAndLoad("chest_full_open_anim_f0.png", path)
        chestNearlyOpen = try { findAndLoad("chest_empty_open_anim_f1.png", path) } catch(e: Exception) { findAndLoad("chest_full_open_anim_f1.png", path) }

        val chestFrames = GdxArray<TextureRegion>()
        for (i in 0..2) {
            try { chestFrames.add(findAndLoad("chest_full_open_anim_f$i.png", path)) } catch(e: Exception) {}
        }
        chestOpen = Animation(0.1f, chestFrames, Animation.PlayMode.NORMAL)

        // Jugador
        val pFrames = GdxArray<TextureRegion>()
        for (i in 0..3) {
            try { pFrames.add(findAndLoad("knight_m_idle_anim_f$i.png", path)) } catch(e: Exception) {}
        }
        playerIdle = Animation(0.15f, pFrames, Animation.PlayMode.LOOP)
        playerRun = playerIdle
        swordSprite = findAndLoad("weapon_anime_sword.png", path)

        // Jefe
        val bFrames = GdxArray<TextureRegion>()
        for (i in 0..3) {
            try { bFrames.add(findAndLoad("big_demon_run_anim_f$i.png", path)) } catch(e: Exception) {}
        }
        if (bFrames.size > 0) bossAnim = Animation(0.15f, bFrames, Animation.PlayMode.LOOP)

        // Enemigos
        val tFrames = GdxArray<TextureRegion>()
        for (i in 0..3) {
            try { tFrames.add(findAndLoad("chort_idle_anim_f$i.png", path)) } catch(e: Exception) {}
        }
        toughMinionAnim = if (tFrames.size > 0) Animation(0.15f, tFrames, Animation.PlayMode.LOOP) else playerIdle

        // 1. Cargar LOZOOR (desde folder 'personaje')
        val lozoorIdle = GdxArray<TextureRegion>()
        for (i in 0..3) {
            val name = String.format("personaje/sprite_%02d.png", i)
            if (Gdx.files.internal(name).exists()) {
                val tex = Texture(Gdx.files.internal(name))
                allTextures.add(tex)
                lozoorIdle.add(TextureRegion(tex))
            }
        }
        val lozoorRun = GdxArray<TextureRegion>()
        for (i in 4..7) {
            val name = String.format("personaje/sprite_%02d.png", i)
            if (Gdx.files.internal(name).exists()) {
                val tex = Texture(Gdx.files.internal(name))
                allTextures.add(tex)
                lozoorRun.add(TextureRegion(tex))
            }
        }
        if (lozoorIdle.size > 0) {
            characterIdleAnims[CharacterClass.LOZOOR] = Animation(0.15f, lozoorIdle, Animation.PlayMode.LOOP)
            characterRunAnims[CharacterClass.LOZOOR] = Animation(0.15f, if(lozoorRun.size > 0) lozoorRun else lozoorIdle, Animation.PlayMode.LOOP)
        }

        // 2. Cargar Caballero Original
        characterIdleAnims[CharacterClass.PROGRAMADOR] = playerIdle // Reutilizamos el knight para las clases base
        characterRunAnims[CharacterClass.PROGRAMADOR] = playerRun
        characterIdleAnims[CharacterClass.CIENTIFICO] = playerIdle
        characterRunAnims[CharacterClass.CIENTIFICO] = playerRun
        characterIdleAnims[CharacterClass.MATEMATICO] = playerIdle
        characterRunAnims[CharacterClass.MATEMATICO] = playerRun
        characterIdleAnims[CharacterClass.HISTORIADOR] = playerIdle
        characterRunAnims[CharacterClass.HISTORIADOR] = playerRun

        // 3. Cargar nuevos personajes del tileset
        loadCharacterFromTileset(CharacterClass.ELFO, "elf_m", path)
        loadCharacterFromTileset(CharacterClass.LIZARD, "lizard_m", path)
        loadCharacterFromTileset(CharacterClass.WIZZARD, "wizzard_m", path)

        // Fallback Slime/Skeleton si Tileset existe
        if (Gdx.files.internal("0x72_DungeonTilesetII_v1.7.png").exists()) {
            val texture = Texture(Gdx.files.internal("0x72_DungeonTilesetII_v1.7.png"))
            allTextures.add(texture)
            val frames = TextureRegion.split(texture, 16, 16)
            slimeAnim = createAnim(frames, 9, 1, 4, 0.2f)
            skeletonAnim = createAnim(frames, 10, 1, 4, 0.15f)
            zombieAnim = createAnim(frames, 11, 1, 4, 0.15f)
        } else {
            slimeAnim = playerIdle; skeletonAnim = playerIdle; zombieAnim = playerIdle
        }
    }

    private fun findAndLoad(name: String, path: String): TextureRegion {
        val options = listOf(path + name, name)
        for (opt in options) {
            if (Gdx.files.internal(opt).exists()) {
                val tex = Texture(Gdx.files.internal(opt))
                allTextures.add(tex)
                return TextureRegion(tex)
            }
        }
        throw GdxRuntimeException("FATAL: No se encontró el archivo $name en $path ni en la raíz.")
    }

    private fun createAnim(frames: Array<Array<TextureRegion>>, r: Int, c: Int, count: Int, dur: Float): Animation<TextureRegion> {
        val a = GdxArray<TextureRegion>()
        for (i in 0 until count) a.add(frames[r][c + i])
        return Animation(dur, a, Animation.PlayMode.LOOP)
    }

    fun dispose() {
        allTextures.forEach { it.dispose() }
    }

    private fun loadCharacterFromTileset(type: CharacterClass, prefix: String, path: String) {
        val idle = GdxArray<TextureRegion>()
        val run = GdxArray<TextureRegion>()
        for (i in 0..3) {
            try { idle.add(findAndLoad("${prefix}_idle_anim_f$i.png", path)) } catch(e: Exception) {}
            try { run.add(findAndLoad("${prefix}_run_anim_f$i.png", path)) } catch(e: Exception) {}
        }
        if (idle.size > 0) characterIdleAnims[type] = Animation(0.15f, idle, Animation.PlayMode.LOOP)
        if (run.size > 0) characterRunAnims[type] = Animation(0.15f, run, Animation.PlayMode.LOOP)
    }
}
