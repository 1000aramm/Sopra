package service.botServiceTest

import entity.*
import kotlin.test.*
import service.*

/**
 * Tests the selectStartingHand action of any bot
 */
class SelectStartingHandTest {

    private lateinit var rootService: RootService
    private lateinit var botService: BotService
    private lateinit var testRefreshable: TestRefreshable

    private lateinit var simpleBot: Player
    private lateinit var complexBot: Player

    /**
     * Generates a [RegionCard] object.
     * @param id unique for each card
     * @param hasClue determines if card enables drawing one more sanctuary
     */
    private fun regionCard(id: Int, hasClue: Boolean = false): RegionCard =
        RegionCard(
            isNight = false,
            hasClue = hasClue,
            biome = Biome.RED,
            resource = emptyList(),
            quest = null,
            id = id,
            duration = 5,
            questRequirement = emptyList()
        )

    /**
     * Sets up the test environment before each test case.
     */
    @BeforeTest
    fun setup() {
        rootService = RootService()
        botService = rootService.botService
        testRefreshable = TestRefreshable()
        rootService.botService.addRefreshable(testRefreshable)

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

        rootService.currentGame = FarawayGame(
            sanctuaryDrawDeck = mutableListOf(),
            regionDrawDeck = mutableListOf(),
            selectionField = mutableListOf(),
            players = mutableListOf(simpleBot, complexBot),
            undoStack = mutableListOf(),
            redoStack = mutableListOf()
        )
    }

    /**
     * This test checks if a simple bot select 3 [regionCard]
     */
    @Test
    fun testSimpleBotSelect3Cards() {
        val startingCards = listOf(
            regionCard(1), regionCard(2),
            regionCard(3), regionCard(4), regionCard(5)
        )

        testRefreshable.reset()
        botService.selectStartingHand(simpleBot, startingCards)

        assertTrue { testRefreshable.refreshBotStartingHandCalled }
        assertEquals(3, testRefreshable.receivedBotStartingCards?.size)
    }

    /**
     * This test checks if a complex bot select 3 [regionCard]
     */
    @Test
    fun testComplexBotSelect3Cards() {
        val startingCards = listOf(
            regionCard(1), regionCard(2),
            regionCard(3), regionCard(4), regionCard(5)
        )

        testRefreshable.reset()
        botService.selectStartingHand(complexBot, startingCards)

        assertTrue { testRefreshable.refreshBotStartingHandCalled }
        assertEquals(3, testRefreshable.receivedBotStartingCards?.size)
    }

    /**
     * This test checks if the function throws an Exception when
     * only 2 startingCards are given.
     */
    @Test
    fun testWith2startingCardsThrowsException() {
        val startingCards = listOf(regionCard(1), regionCard(2))

        assertFailsWith<IllegalArgumentException> {
            botService.selectStartingHand(simpleBot, startingCards)
        }
    }
}
