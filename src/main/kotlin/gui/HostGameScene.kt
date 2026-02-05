package gui

import entity.PlayerType
import gui.components.NavigationPane
import gui.components.NetworkPlayerPane
import service.Refreshable
import service.RootService
import service.network.ConnectionState
import tools.aqua.bgw.components.ComponentView
import tools.aqua.bgw.components.layoutviews.Pane
import tools.aqua.bgw.components.uicomponents.Button
import tools.aqua.bgw.components.uicomponents.Label
import tools.aqua.bgw.components.uicomponents.TextField
import tools.aqua.bgw.components.uicomponents.ToggleButton
import tools.aqua.bgw.core.Alignment
import tools.aqua.bgw.core.BoardGameScene
import tools.aqua.bgw.core.Color
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.visual.ColorVisual
import tools.aqua.bgw.visual.ImageVisual

/**
 * The scene for inputting the lobby code and secret for hosting an online game.
 *
 * @param app The main [FarawayApplication] containing all other scenes.
 * @param root The main [RootService] containing all other services.
 */
class HostGameScene(
    private val app: FarawayApplication,
    private val root: RootService
): BoardGameScene(
    background = ImageVisual("backgroundWithLogo.png")
), Refreshable {

    var hosting = false

    val allColors = entity.Color.entries.toMutableList()
    val remotePlayers = mutableListOf<NetworkPlayerPane>()

    val navigationPane = NavigationPane(
        app = app,
        activeTab = "host",
        root
    )

    val contentPane = Pane<ComponentView>(
        posX = 660,
        posY = 240,
        width = 600,
        height = 660,
        visual = ColorVisual(
            color = Color(0xB4B4B4)
        )
    )

    val inputsPane = Pane<ComponentView>(
        posX = 0,
        posY = 0,
        width = 600,
        height = 560,
        visual = ColorVisual(
            color = Color(0xFFFFFF)
        ).apply {
            transparency = 0.0
        }
    ).apply { isVisible = true }

    val localPlayerPane = NetworkPlayerPane(
        colorList = allColors,
        playerName = null,
        playerType = PlayerType.LOCAL,
        posX = 30,
        posY = 100
    )

    val secretPane = Pane<ComponentView>(
        posX = 0,
        posY = 225,
        width = 600,
        height = 50,
        visual = ColorVisual(
            color = Color(0xFFFFFF)
        ).apply {
            transparency = 0.0
        }
    )

    val sessionPane = Pane<ComponentView>(
        posX = 0,
        posY = 350,
        width = 600,
        height = 50,
        visual = ColorVisual(
            color = Color(0xFFFFFF)
        ).apply {
            transparency = 0.0
        }
    )

    val secretHeadingLabel = Label(
        posX = 0,
        posY = 0,
        width = 290,
        height = 50,
        text = "SECRET:",
        font = Font(
            size = 30,
            color = Color(0x000000),
            family = "Arial",
            fontWeight = Font.FontWeight.NORMAL,
            fontStyle = Font.FontStyle.NORMAL
        ),
        alignment = Alignment.CENTER_RIGHT,
        isWrapText = false,
        visual = ColorVisual(
            color = Color(0xFFFFFF)
        ).apply {
            transparency = 0.0
        }
    )

    val secretInput = TextField(
        posX = 300,
        posY = 0,
        width = 250,
        height = 50,
        text = "SoFarAway",
        prompt = "Enter Secret",
        font = Font(
            size = 30,
            color = Color(0x000000),
            family = "Arial",
            fontWeight = Font.FontWeight.NORMAL,
            fontStyle = Font.FontStyle.NORMAL
        ),
        visual = ColorVisual(
            color = Color(0xF0F0F0)
        )
    )



    val sessionHeadingLabel = Label(
        posX = 0,
        posY = 0,
        width = 290,
        height = 50,
        text = "SESSION ID:",
        font = Font(
            size = 30,
            color = Color(0x000000),
            family = "Arial",
            fontWeight = Font.FontWeight.NORMAL,
            fontStyle = Font.FontStyle.NORMAL
        ),
        alignment = Alignment.CENTER_RIGHT,
        isWrapText = false,
        visual = ColorVisual(
            color = Color(0xFFFFFF)
        ).apply {
            transparency = 0.0
        }
    )

    val sessionInput = TextField(
        posX = 300,
        posY = 0,
        width = 250,
        height = 50,
        prompt = "Enter sessionID",
        font = Font(
            size = 30,
            color = Color(0x000000),
            family = "Arial",
            fontWeight = Font.FontWeight.NORMAL,
            fontStyle = Font.FontStyle.NORMAL
        ),
        visual = ColorVisual(
            color = Color(0xF0F0F0)
        )
    )


    val networkPlayerListPane = Pane<ComponentView>(
        posX = 0,
        posY = 0,
        width = 600,
        height = 560,
        visual = ColorVisual(
            color = Color(0xFFFFFF)
        ).apply {
            transparency = 0.0
        }
    ).apply {
        isVisible = false
    }

    val isAdvanced = ToggleButton(
        posX = 300,
        posY = 510,
        width = 300,
        height = 50,
        text = "Advanced Mode",
        font = Font(
            size = 30,
            color = Color(0x000000),
            family = "Arial",
            fontWeight = Font.FontWeight.NORMAL,
            fontStyle = Font.FontStyle.NORMAL
        ),
        alignment = Alignment.CENTER,
        isWrapText = false,
        isSelected = false,
        visual = ColorVisual(
            color = Color(0xFFFFFF)
        ).apply {
            transparency = 0.0
        }
    )

    val waitingForPlayersPane = Pane<ComponentView>(
        posX = 680,
        posY = 730,
        width = 270,
        height = 80,
        visual = ColorVisual(
            color = Color(0xFFFFFF)
        ).apply {
            transparency = 0.0
        }
    )

    val waitingForPlayersGIF = Pane<ComponentView>(
        posX = 0,
        posY = 0,
        width = 80,
        height = 80,
        visual = ImageVisual(
            path = "gifs/hiking_loading_img.gif"
        )
    )

    val waitingForPlayersLabel = Label(
        posX = 80,
        posY = 0,
        width = 190,
        height = 80,
        text = "waiting for other players...",
        font = Font(
            size = 24,
            color = Color(0x000000),
            family = "Arial",
            fontWeight = Font.FontWeight.NORMAL,
            fontStyle = Font.FontStyle.NORMAL
        ),
        alignment = Alignment.CENTER_LEFT,
        isWrapText = true,
        visual = ColorVisual(
            color = Color(0xFFFFFF)
        ).apply {
            transparency = 0.0
        }
    )

    val cancelButton = Button(
        posX = 50,
        posY = 580,
        width = 240,
        height = 60,
        text = "Cancel",
        font = Font(
            size = 30,
            color = Color(0x000000),
            family = "Arial",
            fontWeight = Font.FontWeight.NORMAL,
            fontStyle = Font.FontStyle.NORMAL
        ),
        alignment = Alignment.CENTER,
        isWrapText = false,
        visual = ColorVisual(
            color = Color(0x666666)
        )
    ).apply {
        onMouseClicked = {
            if (root.networkService.connectionState != ConnectionState.DISCONNECTED){
                root.networkService.disconnect()
            }
        }
    }

    val hostButton = Button(
        posX = 310,
        posY = 580,
        width = 240,
        height = 60,
        text = "Host",
        font = Font(
            size = 30,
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
            if(
                localPlayerPane.nameTextField.text != ""
                && secretInput.text != ""
                && sessionInput.text != ""
            ) {
                hosting = true

                try{
                    root.networkService.hostGame(
                        secret = secretInput.text,
                        hostName = localPlayerPane.nameTextField.text,
                        sessionID = sessionInput.text
                    )
                } catch (_: IllegalStateException){
                    println("Couldn't connect to server. session still there")
                }
            }
        }
    }

    val startGameButton = Button(
        posX = 310,
        posY = 580,
        width = 240,
        height = 60,
        text = "Start Game",
        font = Font(
            size = 30,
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
        isVisible = false
        isDisabled = true
        onMouseClicked = {
            if(remotePlayers.size in 2..6){
                root.networkService.startNewHostedGame(
                    playerList = remotePlayers.map { it.asPlayer() },
                    isAdvanced = isAdvanced.isSelected,
                )
                app.showGameScene(app.gameScene)
            }
        }
    }

    init {
        sessionPane.addAll(
            sessionHeadingLabel,
            sessionInput
        )

        secretPane.addAll(
            secretHeadingLabel,
            secretInput
        )

        inputsPane.addAll(
            localPlayerPane,
            secretPane,
            sessionPane
        )

        networkPlayerListPane.addAll(
            isAdvanced
        )


        contentPane.addAll(
            inputsPane,
            networkPlayerListPane,
            cancelButton,
            hostButton,
            startGameButton
        )

        waitingForPlayersPane.addAll(
            waitingForPlayersGIF,
            waitingForPlayersLabel
        )

        addComponents(
            navigationPane,
            contentPane
        )
    }

    /**
     * displays a waiting animation
     */
    private fun showWaitingAnimation(){
        if(waitingForPlayersPane.parent != null){
            waitingForPlayersPane.removeFromParent()
        }
        addComponents(waitingForPlayersPane)
    }

    /**
     * hides the waiting animation
     */
    private fun hideWaitingAnimation(){
        if(waitingForPlayersPane.parent != null){
            waitingForPlayersPane.removeFromParent()
        }
    }


    /**
     * called upon a new connectionState change
     */
    override fun refreshConnectionState(state: ConnectionState) {
        if(ConnectionState.DISCONNECTED == state){

            hosting = false
            hostButton.apply { isVisible = true; isDisabled = false }
            startGameButton.apply { isVisible = false; isDisabled = true }


            inputsPane.apply { isVisible = true; isDisabled = false }
            networkPlayerListPane.apply { isVisible = false; isDisabled = true }

            localPlayerPane.apply {
                removeFromParent()
                posY = 100.0
                unlock()
                inputsPane.add(this)
            }

            networkPlayerListPane.clear()

            hideWaitingAnimation()

        } else if(ConnectionState.WAITING_FOR_HOST_CONFIRMATION == state){
            hostButton.apply {isVisible = false; isDisabled = true }
            startGameButton.apply { isVisible = false; isDisabled = true }

            inputsPane.apply { isVisible = false; isDisabled = true }
            networkPlayerListPane.apply { isVisible = false; isDisabled = true }

            waitingForPlayersLabel.text = "waiting for server connection..."
            showWaitingAnimation()

        } else if(ConnectionState.WAITING_FOR_GUESTS == state){
            hosting = true
            hostButton.apply { isVisible = false; isDisabled = true }
            startGameButton.apply { isVisible = true; isDisabled = false }

            inputsPane.apply { isVisible = false; isDisabled = false }
            networkPlayerListPane.apply { isVisible = true; isDisabled = false }

            localPlayerPane.apply {
                removeFromParent()
                posY = 30.0
                lock()
            }
            remotePlayers.add(
                localPlayerPane
            )
            networkPlayerListPane.add(
                localPlayerPane
            )

            waitingForPlayersLabel.text = "waiting for other players..."
            showWaitingAnimation()
        }
    }

    /**
     * called upon a player joining the user's hosted game
     *
     * @param playerName name of the joined player
     */
    override fun refreshPlayerJoinedMessageReceived(playerName: String) {
        if(hosting) {
            val lastAddedPlayer = remotePlayers.last()

            val newPlayer = NetworkPlayerPane(
                colorList = allColors,
                playerName = playerName,
                playerType = PlayerType.NETWORK,
                posX = 30,
                posY = lastAddedPlayer.posY + lastAddedPlayer.height + 10.0
            )

            println("[GUI] Network Player has been added to remotePlayers")
            remotePlayers.add(
                newPlayer
            )

            println("[GUI] Network Player has been added to networkPlayerListPane")
            networkPlayerListPane.add(
                newPlayer
            )
        }

    }

    /**
     * called upon player has left a lobby
     */
    override fun refreshPlayerLeftMessageReceived(playerName: String) {

        println("[GUI] Network Player has been removed")
        remotePlayers.remove(remotePlayers.find { it.playerName == playerName })
    }

}