package gui

import service.Refreshable
import tools.aqua.bgw.core.BoardGameApplication
import service.RootService

/**
 * Represents the main application for the SoPra board game.
 * The application initializes the [RootService] and displays the scenes.
 */
class FarawayApplication : BoardGameApplication("SoPra Game"), Refreshable {

    /**
     * The root service instance. This is used to call service methods and access the entity layer.
     */
    val root: RootService = RootService()

    /**
     * Instances of the needed menu scenes.
     */
    val mainMenuScene = MainMenuScene(this, root)

    val localLobbyScene = LocalLobbyScene(this, root)

    val hostGameScene = HostGameScene(this, root)

    val joinGameScene = JoinGameScene(this, root)

    val loadGameScene = LoadGameMenuScene(this, root)

    val gameScene = GameScene(this, root)

    val saveMenuScene = SaveMenuScene(this, root)

    val endGameScene = EndGameScene(this, root)

    val regionDrawDeckScene = RegionDrawDeckScene(this, root, gameScene)

    val sanctuaryDrawDeckScene = SanctuaryDrawDeckScene(this, root, gameScene)

    /**
     * Initializes the application by displaying [mainMenuScene].
     */
    init {
        root.addRefreshables(
            this,
            mainMenuScene,
            localLobbyScene,
            hostGameScene,
            joinGameScene,
            loadGameScene,
            saveMenuScene,
            gameScene,
            regionDrawDeckScene,
            sanctuaryDrawDeckScene,
            endGameScene
        )

        showGameScene(mainMenuScene)
    }

    override fun refreshAfterEndGame() {
        showGameScene(endGameScene)
    }

}

