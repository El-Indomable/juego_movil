package com.incos.juego_final

import com.badlogic.gdx.Game
import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Color
import com.badlogic.gdx.graphics.Pixmap
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.badlogic.gdx.graphics.g2d.SpriteBatch
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator
import com.badlogic.gdx.graphics.glutils.ShapeRenderer
import com.badlogic.gdx.scenes.scene2d.ui.Label
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane
import com.badlogic.gdx.scenes.scene2d.ui.Skin
import com.badlogic.gdx.scenes.scene2d.ui.TextButton
import com.incos.juego_final.managers.QuestionManager
import com.incos.juego_final.screens.MainMenuScreen

class JuegoFinal : Game() {
    lateinit var batch: SpriteBatch
    lateinit var shapeRenderer: ShapeRenderer
    lateinit var questionManager: QuestionManager
    lateinit var skin: Skin

    override fun create() {
        batch = SpriteBatch()
        shapeRenderer = ShapeRenderer()
        shapeRenderer.setAutoShapeType(true)
        questionManager = QuestionManager()

        // Cargar preguntas con manejo de errores para evitar crash
        try {
            questionManager.loadQuestions("questions.json")
        } catch (e: Exception) {
            Gdx.app.error("JuegoFinal", "No se pudo cargar questions.json: ${e.message}")
        }

        setupSkin()

        // Iniciar con el menú principal
        setScreen(MainMenuScreen(this))
    }

    private fun setupSkin() {
        skin = Skin()

        // 1. Generar Fuente con FreeType
        val font: BitmapFont
        val fontFile = Gdx.files.internal("font.ttf")

        if (fontFile.exists()) {
            val generator = FreeTypeFontGenerator(fontFile)
            val parameter = FreeTypeFontGenerator.FreeTypeFontParameter()
            parameter.size = 24
            parameter.color = Color.WHITE
            parameter.borderWidth = 1f
            parameter.borderColor = Color.BLACK
            font = generator.generateFont(parameter)
            generator.dispose()
        } else {
            Gdx.app.log("JuegoFinal", "ADVERTENCIA: font.ttf no encontrado. Usando fuente por defecto.")
            font = BitmapFont()
        }

        skin.add("default-font", font)

        // 2. Crear texturas básicas para el Skin
        val pixmap = Pixmap(1, 1, Pixmap.Format.RGBA8888)
        pixmap.setColor(Color.WHITE)
        pixmap.fill()
        skin.add("white", Texture(pixmap))

        // 3. Estilos de UI
        val labelStyle = Label.LabelStyle()
        labelStyle.font = font
        labelStyle.fontColor = Color.WHITE
        skin.add("default", labelStyle)

        val textButtonStyle = TextButton.TextButtonStyle()
        textButtonStyle.up = skin.newDrawable("white", Color.DARK_GRAY)
        textButtonStyle.down = skin.newDrawable("white", Color.GRAY)
        textButtonStyle.over = skin.newDrawable("white", Color.LIGHT_GRAY)
        textButtonStyle.font = font
        textButtonStyle.fontColor = Color.WHITE
        skin.add("default", textButtonStyle)

        // Estilo ScrollPane explícito para evitar crash
        val scrollStyle = ScrollPane.ScrollPaneStyle()
        skin.add("default", scrollStyle)
    }

    override fun dispose() {
        batch.dispose()
        shapeRenderer.dispose()
        if (::skin.isInitialized) skin.dispose()
        screen?.dispose()
    }
}
