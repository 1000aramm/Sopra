package gui

import service.Refreshable
import service.RootService
import tools.aqua.bgw.components.uicomponents.Label
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.visual.ColorVisual
import tools.aqua.bgw.components.uicomponents.TextField
import tools.aqua.bgw.components.uicomponents.TextArea
import tools.aqua.bgw.components.uicomponents.Button
import tools.aqua.bgw.core.Alignment
import tools.aqua.bgw.core.Color
import tools.aqua.bgw.core.MenuScene
import java.io.File

/**
 * Scene to save the current game state to a file.
 * 
 * @param rootService [RootService] to access other services and functionalities.
 */
class SaveMenuScene(
    private val app: FarawayApplication,
    private val rootService: RootService
): MenuScene(
    width = 640,
    height = 900,
    background = ColorVisual(
        Color(0xBAECFA)
    ).apply { transparency = 0.5 }
), Refreshable {

    var hasSavedRecently: Boolean = false

    val saveTitleLabel = Label(
        posX = 0,
        posY = 15,
        width = 640,
        height = 50,
        text = "Save Game",
        font = Font(
            size = 40,
            color = Color(0x000000),
            family = "Arial",
            fontWeight = Font.FontWeight.NORMAL,
            fontStyle = Font.FontStyle.NORMAL
        ),
        alignment = Alignment.CENTER,
        isWrapText = false,
        visual = ColorVisual(
            color = Color(0xFFFFFF)
        ).apply {
            transparency = 0.0
        }
    )
    val fileNameLabel = Label(
        posX = 40,
        posY = 85,
        width = 150,
        height = 40,
        text = "File name:",
        font = Font(
            size = 25,
            color = Color(0x000000),
            family = "Arial",
            fontWeight = Font.FontWeight.NORMAL,
            fontStyle = Font.FontStyle.NORMAL
        ),
        alignment = Alignment.CENTER,
        isWrapText = false,
        visual = ColorVisual(
            color = Color(0xFFFFFF)
        ).apply {
            transparency = 0.0
        }
    )
    val saveNameField = TextField(
        posX = 190,
        posY = 85,
        width = 410,
        height = 40,
        text = "",
        prompt = "",
        font = Font(
            size = 14,
            color = Color(0x000000),
            family = "Arial",
            fontWeight = Font.FontWeight.NORMAL,
            fontStyle = Font.FontStyle.NORMAL
        ),
        visual = ColorVisual(
            color = Color(0xD9D9D9)
        )
    )
    val saveFilesArea = TextArea(
        posX = 40,
        posY = 150,
        width = 560,
        height = 645,
        text = "",
        prompt = "",
        font = Font(
            size = 14,
            color = Color(0x000000),
            family = "Arial",
            fontWeight = Font.FontWeight.NORMAL,
            fontStyle = Font.FontStyle.NORMAL
        ),
        visual = ColorVisual(
            color = Color(0xD9D9D9)
        )
    ).apply{
        isDisabled = true
    }
    val cancelButton = Button(
        posX = 40,
        posY = 820,
        width = 265,
        height = 60,
        text = "Cancel",
        font = Font(
            size = 40,
            color = Color(0x000000),
            family = "Arial",
            fontWeight = Font.FontWeight.NORMAL,
            fontStyle = Font.FontStyle.NORMAL
        ),
        alignment = Alignment.CENTER,
        isWrapText = false,
        visual = ColorVisual(
            color = Color(0xD9D9D9)
        )
    ).apply{
        onMouseClicked = {
            app.hideMenuScene()
            hasSavedRecently = false
            showSaveButton()

            fillSaveFilesArea()
        }
    }
    val saveButton = Button(
        posX = 335,
        posY = 820,
        width = 270,
        height = 60,
        text = "Save",
        font = Font(
            size = 40,
            color = Color(0x000000),
            family = "Arial",
            fontWeight = Font.FontWeight.NORMAL,
            fontStyle = Font.FontStyle.NORMAL
        ),
        alignment = Alignment.CENTER,
        isWrapText = false,
        visual = ColorVisual(
            color = Color(0xD9D9D9)
        )
    ).apply{
        onMouseClicked = {
            saveGame()
            if(hasSavedRecently){
                showExitButton()
            } else {
                showSaveButton()
            }
            fillSaveFilesArea()
        }
    }
    val exitButton = Button(
        posX = 335,
        posY = 820,
        width = 270,
        height = 60,
        text = "Exit",
        font = Font(
            size = 40,
            color = Color(0x000000),
            family = "Arial",
            fontWeight = Font.FontWeight.NORMAL,
            fontStyle = Font.FontStyle.NORMAL
        ),
        alignment = Alignment.CENTER,
        isWrapText = false,
        visual = ColorVisual(
            color = Color(0xE3B1B1)
        )
    ).apply{
        onMouseClicked = {
            Runtime.getRuntime().halt(0)
        }
    }

    init{
        addComponents(
            saveTitleLabel,
            fileNameLabel,
            saveNameField,
            saveFilesArea,
            cancelButton,
            saveButton,
            exitButton
        )
        hasSavedRecently = false

        showSaveButton()

        fillSaveFilesArea()
    }

    /**
     * Saves the game with the name provided in the text field.
     */
    private fun saveGame(){
        val fileName = saveNameField.text

        if(fileName.isNotEmpty() && fileName != "Please enter a valid file name."){
            rootService.gameService.save(fileName)
            saveNameField.text = ""
            hasSavedRecently = true
        } else {
            saveNameField.text = "Please enter a valid file name."
        }
    }

    /**
     * enables the exitButton and disables the saveButton
     */
    private fun showExitButton(){
        saveButton.apply { isDisabled = true; isVisible = false }
        exitButton.apply { isDisabled = false; isVisible = true }
    }

    /**
     * enables the saveButton and disables the exitButton
     */
    private fun showSaveButton(){
        saveButton.apply { isDisabled = false; isVisible = true }
        exitButton.apply { isDisabled = true; isVisible = false }

    }

    /**
     * Sets the text attribute of saveFilesArea by scanning through the save's directory.
     *
     * @return MutableList of filenames in the directory, or empty list if directory doesn't exist.
     */
    fun fillSaveFilesArea(){
        val directory = File("${File("").absolutePath}/saves")
        saveFilesArea.text = if (directory.exists() && directory.isDirectory) {
            directory.listFiles()?.filter { it.isFile }?.joinToString("\n") { it.name } ?: ""
        } else {
            ""
        }
    }
}