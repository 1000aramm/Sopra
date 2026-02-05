package service.botServiceTest

import entity.*
import kotlin.test.*
import service.*

/**
 * Tests the selectSanctuary action of any bot
 */
class SelectSanctuaryTest {

    private lateinit var rootService: RootService
    private lateinit var botService: BotService

    private lateinit var simpleBot: Player
    private lateinit var complexBot: Player
    private lateinit var localPlayer: Player

    /**
     * Generates a [SanctuaryCard] object.
     * @param id unique for each card
     * @param hasClue determines if card enables drawing one more sanctuary
     */
    private fun sanctuaryCard(id: Int, hasClue: Boolean = false): SanctuaryCard =
        SanctuaryCard(
            isNight = false,
            hasClue = hasClue,
            biome = Biome.GRAY,
            resource = emptyList(),
            quest = null,
            id = id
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
     * This test checks if the simple bot successfully selects a sanctuary.
     */
    @Test
    fun testSimpleBotSelectsASanctuary() {
        val game = checkNotNull(rootService.currentGame)

        //for requirement in playerService
        game.sanctuaryDrawDeck.add(sanctuaryCard(1))

        val sanctuaries = game.sanctuaryDrawDeck.toList()
        botService.selectSanctuary(simpleBot, sanctuaries)

        assertTrue(simpleBot.playedSanctuaries.any { it.id == 1 })

    }

    /**
     * This test checks if a sanctuary with clue is preferred.
     */
    @Test
    fun testIfClueCardIsPreferred() {
        val game = checkNotNull(rootService.currentGame)
        game.sanctuaryDrawDeck.addAll(
            listOf(
                sanctuaryCard(99, hasClue = true),
                sanctuaryCard(1, hasClue = false)
            )
        )
        val sanctuaries = game.sanctuaryDrawDeck.toList()

        //for requirement in playerService selectSanctuary
        complexBot.playedSanctuaries.add(sanctuaryCard(33, hasClue = true))
        rootService.gameService.nextPlayer()

        botService.selectSanctuary(complexBot, sanctuaries)

        assertTrue(complexBot.playedSanctuaries.any { it.id == 99 })
    }

    /**
     * This test checks if selectSanctuary() throws an Exception if sanctuaries are empty.
     */
    @Test
    fun testWithEmptyListThrowsException() {

        assertFailsWith<IllegalArgumentException> {
            botService.selectSanctuary(simpleBot, emptyList())
        }
    }

    /**
     * This test provides that a local player could not call this function.
     */
    @Test
    fun testWithLocalPlayerThrowsException() {
        val game = checkNotNull(rootService.currentGame)

        //for requirement in playerService
        game.sanctuaryDrawDeck.add(sanctuaryCard(7))

        val sanctuaries = game.sanctuaryDrawDeck.toList()

        assertFailsWith<IllegalArgumentException> {
            botService.selectSanctuary(localPlayer, sanctuaries)
        }
    }
}
