package gui

import gui.components.PlayerGamePane
import service.Refreshable
import service.RootService
import tools.aqua.bgw.components.ComponentView
import tools.aqua.bgw.components.layoutviews.Pane
import tools.aqua.bgw.components.uicomponents.Button
import tools.aqua.bgw.components.uicomponents.Label
import tools.aqua.bgw.core.BoardGameScene
import tools.aqua.bgw.core.Color
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.visual.ColorVisual
import tools.aqua.bgw.visual.ImageVisual

/**
 * Scene that represents the end of a Faraway game.
 *
 * This scene is shown after the game has finished and all points
 * have been calculated. It displays the acquired points in each phase by each player
 * and highlights the winner of the game.
 *
 * @param app The main [FarawayApplication] containing all other scenes.
 * @param root The main [RootService] containing all other services.
 */
class EndGameScene(
    private val app: FarawayApplication,
    private val root: RootService
) : BoardGameScene(background = ImageVisual("background.png")), Refreshable {

    val resultPane = Pane<ComponentView>(
        posX = 1370,
        posY = 0,
        width = 550,
        height = 1080,
        visual = ImageVisual("panes/resultPane.png")
    )

    val backToMenu = Button(
        posX = 297,
        posY = 984,
        width = 227,
        height = 50,
        text = "Back to menu",
        font = Font(
            size = 30,
            color = Color.DARK_GRAY,
        ),
        visual = ColorVisual(Color.YELLOW).apply { transparency = 0.0}
    ).apply {
        onMouseClicked = {
            app.showGameScene(app.mainMenuScene)
            if(root.gameService.isNetworkGame()){
                root.networkService.disconnect()
            }
            root.currentGame = null
        }
    }

    /**
     * Calls [revealResults] on click.
     */
    val next = Button(
        posX = 31,
        posY = 984,
        width = 227,
        height = 50,
        text = "Next",
        font = Font(
            size = 30,
            color = Color.DARK_GRAY
        ),
        visual = ColorVisual(Color.YELLOW).apply { transparency = 0.0}
    ).apply {
        onMouseClicked = {
            revealResults()
        }
    }

    var row = 0

    val table = mutableListOf<MutableList<Label>>()

    val playerList = mutableListOf<PlayerGamePane>()

    val results = mutableListOf<List<Int>>()

    init {
        resultPane.addAll(backToMenu, next)
    }

    /**
     * Adds the filled [PlayerGamePane] from [GameScene] to this scene.
     * Calls root.gameService.calculatePoints() for each player
     * Creates Labels for each entry.
     */
    override fun refreshAfterEndGame() {
        prepareScene()
        val playerList = app.gameScene.playerList

        for (pane in playerList) {
            //pane.playedRegions.forEach { it.flip() }
            pane.playedRegions.width = 960.0
            pane.playedRegions.posX = 400.0
            pane.sanctuaryCards.width = 350.0
            if (pane.sanctuaryCards.components.size <=5) {
                pane.sanctuaryCards.isDisabled = true
            }
            pane.playedRegions.isDisabled = true
            pane.handCards.removeFromParent()
            table[playerList.indexOf(pane) + 1].first().text = pane.playerName.text
            app.gameScene.removeComponents(pane)
            addComponents(pane)
            results.add(root.gameService.calculatePoints(pane.player))
        }

        removeComponents(resultPane)
        addComponents(resultPane)
    }

    /**
     * Prepares the table for the results
     */
    private fun prepareScene() {
        val game = checkNotNull(root.currentGame)
        resultPane.removeAll { it is Label }
        table.clear()
        playerList.clear()
        results.clear()
        row = 0

        backToMenu.isDisabled = true
        next.isDisabled = false

        val firstColumn = mutableListOf<Label>()
        for (i in 10 downTo 0) {
            val label = Label(
                posX = 12,
                posY = 50 + i * 75,
                width = 75,
                height = 75,
                text = "$i"
            )
            when (i) {
                10 -> {
                    label.text = "Total"
                }

                9 -> {
                    label.text = "sanctuary"
                }

                0 -> {
                    label.text = "Player"
                }
            }
            firstColumn.add(label)
            resultPane.add(label)
        }
        table.add(firstColumn)

        for (player in game.players) {
            val playerColumn = mutableListOf<Label>()
            val playerName = Label(
                posX = 12 + (game.players.indexOf(player) + 1) * 75,
                posY = 50,
                width = 75,
                height = 75,
                text = ""
            )
            playerColumn.add(playerName)
            table.add(playerColumn)
            resultPane.add(playerName)
        }
    }

    /**
     * Reveals the next row of [Label] from the result table.
     */
    private fun revealResults() {
        if (row < 9) {
            for (i in 0..<results.size) {
                val label = Label(
                    posX = 12 + (i+1) * 75,
                    posY = 50 + (row + 1) * 75,
                    width = 75,
                    height = 75,
                    text = results[i][row].toString()
                )
                table[i + 1].add(label)
                resultPane.add(label)
            }
        } else {
            for (i in 0..<results.size) {
                val total = Label(
                    posX = 12 + (i+1) * 75,
                    posY = 50 + (row + 1) * 75,
                    width = 75,
                    height = 75,
                    text = results[i].sum().toString()
                )
                table[i + 1].add(total)
                resultPane.add(total)
            }
            next.isDisabled = true
            backToMenu.isDisabled = false
        }
        row++
    }
}
