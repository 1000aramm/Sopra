package gui

import entity.SanctuaryCard
import service.Refreshable
import service.RootService
import tools.aqua.bgw.components.gamecomponentviews.CardView
import tools.aqua.bgw.core.Alignment
import tools.aqua.bgw.core.BoardGameScene
import tools.aqua.bgw.core.Color
import tools.aqua.bgw.visual.ColorVisual
import tools.aqua.bgw.components.layoutviews.GridPane
import tools.aqua.bgw.components.uicomponents.Button
import tools.aqua.bgw.util.Font

/**
 * Scene displaying all sanctuary cards within the sanctuaryDrawDeck
 * and having a backButton navigating to the given scene
 *
 * @param app [FarawayApplication] used for navigating back to the backScene upon backButton click
 * @param root [RootService] used for calling actions within serviceLayer and accessing the currentGame
 * @param backScene [BoardGameScene] used for navigating back to this scene when backButton is clicked
 */
class SanctuaryDrawDeckScene(
    private val app: FarawayApplication,
    private val root: RootService,
    private val backScene: BoardGameScene
): BoardGameScene(1920, 1080), Refreshable {

    private val sanctuaryCardLoader = SanctuaryCardLoader()

    private val cardViews = mutableListOf<Pair<SanctuaryCard, CardView>>()

    val sanctuaryCardsGrid = GridPane<CardView>(
        posX = 960,
        posY = 500,
        columns = 10,
        rows = 5,
        spacing = 40,
        layoutFromCenter = true,
        visual = ColorVisual(
            color = Color(0xFFFFFF)
        ).apply {
            transparency = 0.0
        }
    ).apply {
        width = 960.0
        height = 960.0
    }

    val backToGameButton = Button(
        posX = 840,
        posY = 975,
        width = 240,
        height = 90,
        text = "Back",
        font = Font(
            size = 50,
            color = Color(0x000000),
            family = "Arial",
            fontWeight = Font.FontWeight.NORMAL,
            fontStyle = Font.FontStyle.NORMAL
        ),
        alignment = Alignment.CENTER,
        isWrapText = false,
        visual = ColorVisual(
            color = Color(0xDE7467)
        )
    ).apply{
        onMouseClicked = {
            app.showGameScene(backScene)
        }
    }

    init{
        addComponents(
            sanctuaryCardsGrid,
            backToGameButton
        )
    }

    /**
     * initializes all cardViews and displays them all in order
     */
    private fun initCards() {
        val sanctuaryDrawDeck = checkNotNull(root.currentGame).sanctuaryDrawDeck
        cardViews.clear()

        sanctuaryDrawDeck.forEach{
            cardViews.add(
                it to CardView(
                    posX = 0,
                    posY = 0,
                    height = 120,
                    width = 80,
                    front = sanctuaryCardLoader.getImageBySanctuaryCard(it),
                    back = sanctuaryCardLoader.getBackImageVisual()
                ).apply {
                    showFront()
                }
            )
        }
        displayCards()
    }

    /**
     * Removes all cards missing within the sanctuaryDrawDeck in [entity.FarawayGame]
     * and appends the upper views at the end until first View is representing first Card in sanctuaryDeck
     */
    private fun updateCards() {
        val sanctuaryDeck = checkNotNull(root.currentGame).sanctuaryDrawDeck

        val headInd = cardViews.indexOfFirst { it.first == sanctuaryDeck.first() }

        //turn the first headInd amount of cards to the back
        repeat(headInd) { cardViews.add(cardViews.removeFirst()) }

        displayCards()
    }

    /**
     * Fills sanctuaryCardsGrid from left to right, row by row
     * with all cardViews within the sanctuaryDrawDeck within currentGame in [root]
     */
    private fun displayCards() {
        for(i in 0..<sanctuaryCardsGrid.rows){
            for(j in 0..<sanctuaryCardsGrid.columns){
                sanctuaryCardsGrid.set(rowIndex = i, columnIndex = j, component = null)
            }
        }

        cardViews.forEachIndexed { i, pair ->
            sanctuaryCardsGrid.set(rowIndex = i / 10, columnIndex = i % 10, component = pair.second)
        }
    }

    /**
     * Updates the displayed cards after the sanctuary got selected from top x-cards of the sanctuaryDeck
     *
     * @param sanctuary the selected sanctuary
     */
    override fun refreshPlaySanctuary(sanctuary: SanctuaryCard) {
        cardViews.removeIf { it.first == sanctuary }
        updateCards()
    }

    /**
     * initializes the sanctuaryDeck after the gameState gets refreshed
     */
    override fun refreshGameState() {
        initCards()
    }

    /**
     * initializes the sanctuaryDeck after the game gets started
     */
    override fun refreshAfterStartGame() {
        initCards()
    }
}
