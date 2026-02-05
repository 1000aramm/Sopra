package gui

import entity.RegionCard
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
 * Scene displaying all region cards within the regionDrawDeck
 * and having a backButton navigating to the given scene upon click
 *
 * @param app [FarawayApplication] used for navigating back to the backScene upon backButton click
 * @param root [RootService] used for calling actions within serviceLayer and accessing the currentGame
 * @param backScene [BoardGameScene] used for navigating back to this scene when backButton is clicked
 */
class RegionDrawDeckScene(
    private val app: FarawayApplication,
    private val root: RootService,
    private val backScene: BoardGameScene
): BoardGameScene(1920, 1080), Refreshable {

    private val regionCardLoader = RegionCardLoader()

    private var cardViews = mutableListOf<CardView>()

    val regionCardsGrid = GridPane<CardView>(
        posX = 960,
        posY = 500,
        columns = 10,
        rows = 7,
        spacing = 10,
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
            regionCardsGrid,
            backToGameButton
        )
    }

    /**
     * initializes all cardViews and displays them all in order
     */
    private fun initCards() {
        val regionDeck = checkNotNull(root.currentGame).regionDrawDeck
        cardViews = regionDeck.map {
            CardView(
                posX = 0,
                posY = 0,
                height = 120,
                width = 120,
                front = regionCardLoader.getImageByRegionCard(it),
                back = regionCardLoader.getBackImage()
            ).apply {
                showFront()
            }
        }.toMutableList()
        displayCards()
    }

    /**
     * Removes all cards missing within the regionDrawDeck in [entity.FarawayGame]
     * and displays the remaining cardViews in order
     */
    private fun updateCards() {
        val regionDrawDeckSize = checkNotNull(root.currentGame).regionDrawDeck.size
        // require(regionDrawDeckSize <= cardViews.size)
        while(cardViews.size > regionDrawDeckSize){
            cardViews.removeFirst()
        }
        displayCards()
    }

    /**
     * Fills regionCardsGrid from left to right, row by row
     * with all cardViews within the regionDrawDeck within [root].currentGame
     */
    private fun displayCards() {
        for(i in 0..<regionCardsGrid.rows){
            for(j in 0..<regionCardsGrid.columns){
                regionCardsGrid.set(rowIndex = i, columnIndex = j, component = null)
            }
        }

        cardViews.forEachIndexed{ i, view ->
            regionCardsGrid.set(rowIndex = i / 10, columnIndex = i % 10, component = view)
        }
    }

    override fun refreshDrawRegion() {
        updateCards()
    }

    override fun refreshGameState() {
        initCards()
    }

    override fun refreshAfterStartGame() {
        initCards()
    }

    override fun refreshSelectStartingHand(startingCards: List<RegionCard>) {
        initCards()
    }
}
