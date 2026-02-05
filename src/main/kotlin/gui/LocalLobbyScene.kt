package gui

import entity.PlayerType
import gui.components.NavigationPane
import gui.components.NetworkPlayerPane
import service.Refreshable
import service.RootService
import tools.aqua.bgw.components.ComponentView
import tools.aqua.bgw.components.StaticComponentView
import tools.aqua.bgw.components.layoutviews.Pane
import tools.aqua.bgw.components.uicomponents.Button
import tools.aqua.bgw.components.uicomponents.ToggleButton
import tools.aqua.bgw.core.BoardGameScene
import tools.aqua.bgw.core.Color
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.visual.ColorVisual
import tools.aqua.bgw.visual.ImageVisual

/**
 * Scene for setting up the players and the game rules.
 *
 * @param app The main [FarawayApplication] containing all other scenes.
 * @param root The main [RootService] containing all other services.
 */
class LocalLobbyScene(
    private val app: FarawayApplication,
    private val root: RootService
): BoardGameScene(
    background = ImageVisual("backgroundWithLogo.png")
), Refreshable {

    val allColors = entity.Color.entries.toMutableList()
    val players = mutableListOf<NetworkPlayerPane>()
    val playerListViews = mutableListOf<Pane<ComponentView>>()

    val navigationPane = NavigationPane(
        app = app,
        activeTab = "local",
        root
    )

    val contentPane = Pane<StaticComponentView<*>>(
        posX = 660,
        posY = 240,
        width = 600,
        height = 660,
        visual = ColorVisual(
            color = Color(0xB4B4B4)
        )
    )

    val startButton = Button(
        posX = 50,
        posY = 580,
        width = 240,
        height = 60,
        text = "Start Game",
        font = Font(
            size = 30,
            color = Color(0x000000),
            family = "Arial",
        ),
        visual = ColorVisual(
            color = Color(0xFFFFFF)
        )
    ).apply {
        onMouseClicked = {
            if(players.size > 1){
                if(startRandom.isSelected) players.shuffle()
                root.gameSetupService.startNewGame(
                    players = players.map { it.asPlayer() },
                    advanced = advancedMode.isSelected
                )
                app.showGameScene(app.gameScene)
            }
        }
    }

    val backButton = Button(
        posX = 310,
        posY = 580,
        width = 240,
        height = 60,
        text = "Back to Menu",
        font = Font(
            size = 30,
            color = Color(0x000000),
            family = "Arial",
        ),
        visual = ColorVisual(
            color = Color(0x666666)
        )
    ).apply {
        onMouseClicked = {
            app.showGameScene(app.mainMenuScene)
        }
    }

    val advancedMode = ToggleButton(
        posX = 50,
        posY = 500,
        width = 240,
        height = 60,
        text = "Advanced",
        font = Font(
            size = 28,
            color = Color(0x000000),
            family = "Arial",
        )
    )

    val startRandom = ToggleButton(
        posX = 310,
        posY = 500,
        width = 240,
        height = 60,
        text = "Start Random",
        font = Font(
            size = 28,
            color = Color(0x000000),
            family = "Arial",
        )
    )

    val addButton = Button(
        posX = 180,
        posY = playerListViews.size * 75.0 - 25.0,
        width = 240,
        height = 60,
        text = "Add Player",
        font = Font(
            size = 28,
            color = Color(0x000000),
            family = "Arial"
        )
    ).apply {
        onMouseClicked = {
            addPlayer()
        }
    }

    init {
        contentPane.addAll(
            startButton,
            backButton,
            advancedMode,
            startRandom,
            addButton
        )

        addComponents(
            navigationPane,
            contentPane
        )

        arrangePlayerList()
    }

    private fun addPlayer(){
        val playerPane = Pane<ComponentView>(
            posX = 0,
            posY = 0,
            width = 600,
            height = 60
        )
        val networkPlayerPane = NetworkPlayerPane(
            colorList = allColors,
            playerName = null,
            playerType = PlayerType.LOCAL,
            posX = 0,
            posY = 0
        ).apply {
            nameTextField.prompt = "Enter a name"
        }
        val xButton = Button(
            posX = 550,
            posY = 10,
            width = 40,
            height = 40,
            visual = ImageVisual(path = "icons/remove.png")
        ).apply {
            onMouseClicked = {
                playerPane.removeFromParent()
                allColors.add(networkPlayerPane.currentColor)
                playerListViews.remove(playerPane)
                players.remove(networkPlayerPane)

                arrangePlayerList()
            }
        }

        playerListViews.add(playerPane)
        playerPane.addAll(
            networkPlayerPane,
            xButton
        )
        players.add(networkPlayerPane)
        contentPane.add(playerPane)

        arrangePlayerList()
    }

    private fun arrangePlayerList(){
        for(index in 0..<playerListViews.size){
            playerListViews[index].posY = 25.0 + index * 75.0
        }
        if(playerListViews.size < 6){
            addButton.apply {
                posY = 25.0 + playerListViews.size * 75.0
                isVisible = true
                isDisabled = false
            }
        } else {
            addButton.apply {
                isVisible = false
                isDisabled = true
            }
        }
    }
}