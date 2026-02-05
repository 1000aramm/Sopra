package service.botServiceTest

import entity.*
import kotlin.test.*
import service.*

/**
 * Tests the playRegion action of any bot
 */
class PlayRegionTest {

    private lateinit var rootService: RootService
    private lateinit var botService: BotService

    private lateinit var simpleBot: Player
    private lateinit var complexBot: Player
    private lateinit var localPlayer: Player

    /**
     * Generates a [RegionCard] object.
     * @param id unique for each card
     * @param duration determining if a sanctuary can be selected in round two
     */
    private fun regionCard(id: Int, duration: Int): RegionCard =
        RegionCard(
            isNight = false,
            hasClue = false,
            biome = Biome.RED,
            resource = emptyList(),
            quest = null,
            id = id,
            duration = duration,
            questRequirement = emptyList()
        )

    /**
     * Sets up the test environment before each test case.
     */
    @BeforeTest
    fun setup() {
        rootService = RootService()
        botService = rootService.botService

        simpleBot = Player(
            Color.GREEN, PlayerType.SIMPLE_BOT, "Simple",
            mutableListOf(), mutableListOf(),
            null, mutableListOf()
        )

        complexBot = Player(
            Color.RED, PlayerType.COMPLEX_BOT, "Complex",
            mutableListOf(), mutableListOf(),
            null, mutableListOf()
        )

        localPlayer = Player(
            Color.BLUE, PlayerType.LOCAL, "Local",
            mutableListOf(), mutableListOf(),
            null, mutableListOf()
        )

        simpleBot.hand.addAll(
            listOf(
                regionCard(1, 1),
                regionCard(2, 2), regionCard(3, 3)
            )
        )
        complexBot.hand.addAll(
            listOf(
                regionCard(10, 1),
                regionCard(11, 2), regionCard(12, 50)
            )
        )
        localPlayer.hand.addAll(
            listOf(
                regionCard(20, 1),
                regionCard(21, 2), regionCard(22, 3)
            )
        )

        rootService.currentGame = FarawayGame(
            sanctuaryDrawDeck = mutableListOf(),
            regionDrawDeck = mutableListOf(),
            selectionField = mutableListOf(),
            players = mutableListOf(simpleBot, complexBot, localPlayer),
            undoStack = mutableListOf(),
            redoStack = mutableListOf()
        )
    }

    /**
     * This test checks if simple bot selects a card.
     */
    @Test
    fun testSimpleBotSelectsACard() {
        assertNull(simpleBot.selectedCard)

        botService.playRegion(simpleBot)

        assertNotNull(simpleBot.selectedCard)
    }

    /**
     * This test checks if complex bot selects the highest duration.
     */
    @Test
    fun testComplexBotSelectsHighestDuration() {

        rootService.gameService.nextPlayer()
        botService.playRegion(complexBot)

        assertEquals(50, complexBot.selectedCard?.duration)
    }

    /**
     * This test checks if playRegion() throws an Exception if hand cards are less than 3.
     */
    @Test
    fun testWith2HandCardsThrowsException() {

        complexBot.hand.clear()
        complexBot.hand.addAll(
            listOf(
                regionCard(1, 1),
                regionCard(2, 2)
            )
        )

        assertFailsWith<IllegalArgumentException> {
            botService.playRegion(complexBot)
        }
    }
}
