package gui

import service.Refreshable
import service.RootService
import tools.aqua.bgw.components.ComponentView
import tools.aqua.bgw.components.layoutviews.Pane
import tools.aqua.bgw.components.uicomponents.Button
import tools.aqua.bgw.components.uicomponents.Label
import tools.aqua.bgw.components.uicomponents.ListView
import tools.aqua.bgw.components.uicomponents.Orientation
import tools.aqua.bgw.components.uicomponents.SelectionMode
import tools.aqua.bgw.core.Alignment
import tools.aqua.bgw.core.BoardGameScene
import tools.aqua.bgw.core.Color
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.visual.ColorVisual
import kotlin.io.path.*
import gui.components.NavigationPane
import tools.aqua.bgw.visual.ImageVisual

/**
 * MenuScene to display all the files able to be loaded (within ./saves directory)
 *
 * @param app [FarawayApplication] is the parent which hides the menuScene once pressing on cancelButton
 * @param root [RootService] access point for the currentGame and all serviceFunctions
 */
class LoadGameMenuScene(
    private val app: FarawayApplication,
    private val root: RootService
): BoardGameScene(
    background = ImageVisual("backgroundWithLogo.png")
), Refreshable {

    val navigationPane = NavigationPane(
        app = app,
        activeTab = "load",
        root
    )

    val contentPane = Pane<ComponentView>(
        posX = 640,
        posY = 90,
        width = 640,
        height = 900,
        visual = ColorVisual(Color(0xB4B4B4))
    )

    val titleLabel = Label(
        posX = 0,
        posY = 0,
        width = 640,
        height = 50,
        text = "Load Game",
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

    var loadFiles = ListView(
        posX = 80,
        posY = 80,
        width = 480,
        height = 740,
        items = listOf<String>(),
        font = Font(
            size = 14,
            color = Color(0x000000),
            family = "Arial",
            fontWeight = Font.FontWeight.NORMAL,
            fontStyle = Font.FontStyle.NORMAL
        ),
        visual = ColorVisual(
            color = Color(0xD9D9D9)
        ),
        orientation = Orientation.VERTICAL,
        selectionMode = SelectionMode.SINGLE,
        selectionBackground = ColorVisual(
            Color(0x6969FF)
        )
    ).apply { clearSelection() }

    val cancelButton = Button(
        posX = 120,
        posY = 835,
        width = 120,
        height = 50,
        text = "Cancel",
        font = Font(
            size = 28,
            color = Color(0x000000),
            family = "Arial",
            fontWeight = Font.FontWeight.NORMAL,
            fontStyle = Font.FontStyle.NORMAL
        ),
        alignment = Alignment.CENTER,
        isWrapText = false,
        visual = ColorVisual(
            color = Color(0xFFFFFF)
        )
    ).apply {
        onMouseClicked = {
            app.showGameScene(app.mainMenuScene)
        }
    }

    val loadButton = Button(
        posX = 400,
        posY = 835,
        width = 120,
        height = 50,
        text = "Load",
        font = Font(
            size = 28,
            color = Color(0x000000),
            family = "Arial",
            fontWeight = Font.FontWeight.NORMAL,
            fontStyle = Font.FontStyle.NORMAL
        ),
        alignment = Alignment.CENTER,
        isWrapText = false,
        visual = ColorVisual(
            color = Color(0xFFFFFF)
        )
    ).apply{
        onMouseClicked = {
            val selectedFile = loadFiles.selectedItems.firstOrNull()
            if(selectedFile != null){
                loadFiles.clearSelection()
                root.gameService.load(selectedFile)
            }
            app.showGameScene(app.gameScene)
        }
    }

    init{
        contentPane.addAll(
            titleLabel,
            loadFiles,
            cancelButton,
            loadButton
        )
        updateLoadFileList()

        addComponents(
            navigationPane,
            contentPane
        )
        apply {
            onSceneShown = {
                updateLoadFileList()
            }
        }
    }


    /**
     * Creates a new ListView containing all saveFiles currently within the './saves' directory
     *
     * Due to items of ListView being a value,
     * a new object needs to be created everytime list gets updated/refreshed
     */
    private fun updateLoadFileList(){
        val files = Path("./saves").createDirectories().listDirectoryEntries().filter {
            it.isRegularFile() }.map { it.name }

        val newLoadFiles = ListView(
            posX = 80,
            posY = 80,
            width = 480,
            height = 740,
            items = files,
            font = Font(
                size = 14,
                color = Color(0x000000),
                family = "Arial",
                fontWeight = Font.FontWeight.NORMAL,
                fontStyle = Font.FontStyle.NORMAL
            ),
            visual = ColorVisual(
                color = Color(0xD9D9D9)
            ),
            orientation = Orientation.VERTICAL,
            selectionMode = SelectionMode.SINGLE,
            selectionBackground = ColorVisual(
                Color(0x6969FF)
            )
        ).apply { clearSelection() }

        loadFiles.removeFromParent()
        loadFiles = newLoadFiles
        contentPane.add(loadFiles)
    }
}