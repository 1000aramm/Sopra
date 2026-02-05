package gui.components

import gui.FarawayApplication
import service.Refreshable
import service.RootService
import service.network.ConnectionState
import tools.aqua.bgw.components.ComponentView
import tools.aqua.bgw.components.layoutviews.Pane
import tools.aqua.bgw.components.uicomponents.Button
import tools.aqua.bgw.core.Alignment
import tools.aqua.bgw.core.Color
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.visual.ColorVisual

/**
 * Navigation pane used to switch between different game setup scenes.
 * Displays buttons for local play, hosting a game, joining a game,
 * and loading a saved game.
 *
 * @param app Reference to the main [FarawayApplication] used for scene navigation.
 * @param activeTab Identifier of the currently active tab.
 */
class NavigationPane(
    val app: FarawayApplication,
    val activeTab: String?,
    val root: RootService
): Pane<ComponentView>(
    posX = 210,
    posY = 350,
    width = 240,
    height = 330,
    visual = ColorVisual(
        color = Color(0xB1B1B1)
    )
), Refreshable {


    val localGame = Button(
        posX = 20,
        posY = 20,
        width = 200,
        height = 50,
        text = "Local Game",
        font = Font(
            size = 30,
            color = Color(0x000000),
            family = "Arial",
            fontWeight = Font.FontWeight.BOLD,
            fontStyle = Font.FontStyle.NORMAL
        ),
        alignment = Alignment.CENTER,
        isWrapText = false,
        visual = if(activeTab == "local") ColorVisual(Color(0xB2E0E3)) else ColorVisual(Color(0x666666))

    ).apply {

        if(activeTab != "local"){
            visual = ColorVisual(
                color = Color(0x666666)
            )
        }

        onMouseClicked = {
            if(activeTab != "local")
                app.showGameScene(app.localLobbyScene)
            else
                app.showGameScene(app.mainMenuScene)
        }
    }

    val hostGame = Button(
        posX = 20,
        posY = 100,
        width = 200,
        height = 50,
        text = "Host Game",
        font = Font(
            size = 30,
            color = Color(0x000000),
            family = "Arial",
            fontWeight = Font.FontWeight.BOLD,
            fontStyle = Font.FontStyle.NORMAL
        ),
        alignment = Alignment.CENTER,
        isWrapText = false,
        visual = ColorVisual(
            color = Color(0xB1E3B6)
        )
    ).apply {
        if(activeTab != "host"){
            visual = ColorVisual(
                color = Color(0x666666)
            )
        }

        onMouseClicked = {
            if(activeTab != "host")
                app.showGameScene(app.hostGameScene)
            else
                app.showGameScene(app.mainMenuScene)
        }
    }

    val joinGame = Button(
        posX = 20,
        posY = 180,
        width = 200,
        height = 50,
        text = "Join Game",
        font = Font(
            size = 30,
            color = Color(0x000000),
            family = "Arial",
            fontWeight = Font.FontWeight.BOLD,
            fontStyle = Font.FontStyle.NORMAL
        ),
        alignment = Alignment.CENTER,
        isWrapText = false,
        visual = ColorVisual(
            color = Color(0xB1B4E3)
        )
    ).apply {
        if(activeTab != "join"){
            visual = ColorVisual(
                color = Color(0x666666)
            )
        }

        onMouseClicked = {
            if(activeTab != "join")
                app.showGameScene(app.joinGameScene)
            else
                app.showGameScene(app.mainMenuScene)
        }
    }

    val loadGame = Button(
        posX = 20,
        posY = 260,
        width = 200,
        height = 50,
        text = "Load Game",
        font = Font(
            size = 30,
            color = Color(0x000000),
            family = "Arial",
            fontWeight = Font.FontWeight.BOLD,
            fontStyle = Font.FontStyle.NORMAL
        ),
        alignment = Alignment.CENTER,
        isWrapText = false,
        visual = ColorVisual(
            color = Color(0xE3B1B1)
        )
    ).apply {
        if(activeTab != "load"){
            visual = ColorVisual(
                color = Color(0x666666)
            )
        }

        onMouseClicked = {
            if(activeTab != "load")
                app.showGameScene(app.loadGameScene)
            else
                app.showGameScene(app.mainMenuScene)
        }
    }

    init {
        require( listOf("local","host","join","load",null).any { it == activeTab })

        addAll(
            localGame,
            hostGame,
            joinGame,
            loadGame
        )

        root.addRefreshables(this)
    }

    /**
     * updates so that if a game as been joined/hosted the other is disabled and a local game cannot be started
     */
    override fun refreshConnectionState(state: ConnectionState) {
        val isGameHostedOrJoined = state == ConnectionState.WAITING_FOR_GUESTS
                || state == ConnectionState.WAITING_FOR_HOST_CONFIRMATION

        localGame.isDisabled = isGameHostedOrJoined
        hostGame.isDisabled = isGameHostedOrJoined
        joinGame.isDisabled = isGameHostedOrJoined
        loadGame.isDisabled = isGameHostedOrJoined
    }
}