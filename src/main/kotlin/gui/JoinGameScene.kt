package gui

import edu.udo.cs.sopra.ntf.InitMessage
import entity.Player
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
import tools.aqua.bgw.core.Alignment
import tools.aqua.bgw.core.BoardGameScene
import tools.aqua.bgw.core.Color
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.visual.ColorVisual
import tools.aqua.bgw.visual.CompoundVisual
import tools.aqua.bgw.visual.ImageVisual

/**
 * The scene for inputting the lobby code and secret for joining an online game.
 *
 * @param app The main [FarawayApplication] containing all other scenes.
 * @param root The main [RootService] containing all other services.
 */
class JoinGameScene(
    private val app: FarawayApplication,
    private val root: RootService
): BoardGameScene(
    background = ImageVisual("backgroundWithLogo.png")
),  Refreshable {

    var joined: Boolean = false

    val allColors = entity.Color.entries.toMutableList()

    val navigationPane = NavigationPane(
        app = app,
        activeTab = "join",
        root
    )

    val contentPane = Pane<ComponentView>(
        posX = 660,
        posY = 240,
        width = 600,
        height = 660,
        visual = CompoundVisual(
            ColorVisual(
                color = Color(0xB79D9D)
            ).apply {
                transparency = 0.0
            },
            ColorVisual(
                color = Color(0xB4B4B4)
            )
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
    )

    val namePane = Pane<ComponentView>(
        posX = 0,
        posY = 100,
        width = 600,
        height = 50,
        visual = ColorVisual(
            color = Color(0xFFFFFF)
        ).apply {
            transparency = 0.0
        }
    )

    val networkPlayerPane = NetworkPlayerPane(
        colorList = allColors,
        playerName = null,
        playerType = PlayerType.LOCAL,
        posX = 30,
        posY = 0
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
            root.networkService.disconnect()
        }
    }


    val joinButton = Button(
        posX = 310,
        posY = 580,
        width = 240,
        height = 60,
        text = "Join",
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
            root.networkService.joinGame(
                secret = secretInput.text,
                name = networkPlayerPane.nameTextField.text,
                sessionID = sessionInput.text
            )
        }
    }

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

    init {
        waitingForPlayersPane.addAll(
            waitingForPlayersGIF, waitingForPlayersLabel
        )

        sessionPane.addAll(
            sessionHeadingLabel,
            sessionInput
        )

        namePane.addAll(
            networkPlayerPane
        )

        secretPane.addAll(
            secretHeadingLabel,
            secretInput
        )

        inputsPane.addAll(
            secretPane,
            namePane,
            sessionPane
        )

        contentPane.addAll(
            inputsPane,
            cancelButton,
            joinButton
        )

        addComponents(
            contentPane,
            navigationPane,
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

    override fun refreshConnectionState(state: ConnectionState) {
        when(state){
            ConnectionState.DISCONNECTED -> {
                joined = false
                joinButton.isVisible = true
                joinButton.isDisabled = false

                hideWaitingAnimation()
            }
            ConnectionState.WAITING_FOR_JOIN_CONFIRMATION -> {
                joinButton.isVisible = false
                joinButton.isDisabled = true

                waitingForPlayersLabel.text = "Waiting for Server"
                hideWaitingAnimation()
            }
            ConnectionState.WAITING_FOR_INIT -> {
                joined = true
                joinButton.isVisible = false
                joinButton.isDisabled = true

                waitingForPlayersLabel.text = "Waiting for Host to start"
                showWaitingAnimation()
            }
            else -> {}
        }
    }

    override fun refreshInitMessageReceived(initMessage: InitMessage){
        if(joined){
            root.gameSetupService.startNewJoinedGame(initMessage,
                Player(
                    color = networkPlayerPane.currentColor,
                    playerType = networkPlayerPane.playerType,
                    name = networkPlayerPane.nameTextField.text,
                    playedRegions = mutableListOf(),
                    hand = mutableListOf(),
                    selectedCard = null,
                    playedSanctuaries = mutableListOf(),
                )
            )
            app.showGameScene(app.gameScene)
        }
    }
}