package service

import entity.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.test.*

/**
 * Test class for [GameSetupService.startNewGame]
 */
class StartNewGameTest {

    private lateinit var rootService: RootService
    lateinit var testRefreshable: TestRefreshable

    /**
     * Sets up a fresh RootService before each test.
     */
    @BeforeEach
    fun setup() {
        rootService = RootService()
        testRefreshable = TestRefreshable()
        rootService.addRefreshable(testRefreshable)
    }

    /**
     * helper function to create a list of players.
     */
    private fun createPlayers(count: Int): List<Player> {
        val colors = listOf(Color.RED, Color.BLUE, Color.GREEN, Color.YELLOW, Color.ORANGE, Color.PURPLE)
        return List(count) { index ->
            Player(
                color = colors[index % colors.size],
                playerType = PlayerType.LOCAL,
                name = "Player${index + 1}",
                playedRegions = mutableListOf(),
                hand = mutableListOf(),
                selectedCard = null,
                playedSanctuaries = mutableListOf()
            )
        }
    }

    /**
     * Tests that startNewGame successfully initializes a game with valid player count.
     */
    @Test
    fun testStartNewGameWithValidPlayerCount() {
        val players = createPlayers(3)

        rootService.gameSetupService.startNewGame(players, advanced = false)

        val game = rootService.currentGame
        assertNotNull(game)
        assertEquals(3, game.players.size)
        assertNotNull(game.regionDrawDeck)
        assertNotNull(game.sanctuaryDrawDeck)
    }

    /**
     * Tests that startNewGame works with minimum player count .
     */
    @Test
    fun testStartNewGameWithMinimumPlayers() {
        val players = createPlayers(2)

        rootService.gameSetupService.startNewGame(players, advanced = false)

        val game = rootService.currentGame
        assertNotNull(game)
        assertEquals(2, game.players.size)
    }

    /**
     * Tests that startNewGame works with maximum player count .
     */
    @Test
    fun testStartNewGameWithMaximumPlayers() {
        val players = createPlayers(6)

        rootService.gameSetupService.startNewGame(players, advanced = false)

        val game = rootService.currentGame
        assertNotNull(game)
        assertEquals(6, game.players.size)
    }

    /**
     * Tests that startNewGame throws exception with too few players .
     */
    @Test
    fun testStartNewGameThrowsWithTooFewPlayers() {
        val players = createPlayers(1)

        assertEquals(
            "Player count must be between 2 and 6, but was 1",
            assertThrows<IllegalArgumentException> {
                rootService.gameSetupService.startNewGame(players, advanced = false)
            }.message
        )
    }

    /**
     * Tests that startNewGame throws exception with too many players .
     */
    @Test
    fun testStartNewGameThrowsWithTooManyPlayers() {
        val players = createPlayers(7)

        assertEquals(
            "Player count must be between 2 and 6, but was 7",
            assertThrows<IllegalArgumentException> {
                rootService.gameSetupService.startNewGame(players, advanced = false)
            }.message
        )
    }

    /**
     * Tests that startNewGame throws exception with blank player name.
     */
    @Test
    fun testStartNewGameThrowsWithBlankPlayerName() {
        val players = listOf(
            Player(Color.RED, PlayerType.LOCAL, "Alice", mutableListOf(), mutableListOf(),
                null, mutableListOf()),
            Player(Color.BLUE, PlayerType.LOCAL, "", mutableListOf(), mutableListOf(),
                null, mutableListOf())
        )

        assertEquals(
            "All players must have a valid name",
            assertThrows<IllegalArgumentException> {
                rootService.gameSetupService.startNewGame(players, advanced = false)
            }.message
        )
    }


    /**
     * Tests that standard mode deals 3 cards to each player.
     */
    @Test
    fun testStandardModeDealThreeCards() {
        val players = createPlayers(3)

        rootService.gameSetupService.startNewGame(players, advanced = false)

        val game= rootService.currentGame
        checkNotNull(game)
        for (player in game.players) {
            assertEquals(3, player.hand.size, "Each player should have 3 cards in " +
                    "standard mode")
        }
        assertTrue(
            testRefreshable.refreshAfterStartGameCalled,
            "refreshAfterStartGame should be called in standard mode"
        )
    }

    /**
     * Tests that advanced mode calls the correct refreshable.
     */
    @Test
    fun testAdvancedModeTriggersRefreshSelectStartingCards() {
        val players = createPlayers(3)

        rootService.gameSetupService.startNewGame(players, advanced = true)

        assertTrue(
            testRefreshable.refreshSelectStartingCardsCalled,
            "refreshSelectStartingCards should be called in advanced mode"
        )

        assertFalse(
            testRefreshable.refreshAfterStartGameCalled,
            "refreshAfterStartGame must not be called in advanced mode"
        )
    }


    /**
     * Tests that region deck is created with correct size (68 cards).
     */
    @Test
    fun testRegionDeckCreatedCorrectly() {
        val players = createPlayers(2)

        rootService.gameSetupService.startNewGame(players, advanced = false)
        val game= rootService.currentGame
        checkNotNull(game)
        // 68 total - 3 in selection field - (2 players * 3 cards) = 59 remaining
        assertEquals(59, game.regionDrawDeck.size)
    }

    /**
     * Tests that sanctuary deck is created with correct size (45 cards).
     */
    @Test
    fun testSanctuaryDeckCreatedCorrectly() {
        val players = createPlayers(2)

        rootService.gameSetupService.startNewGame(players, advanced = false)

        val game= rootService.currentGame
        checkNotNull(game)
        assertEquals(45, game.sanctuaryDrawDeck.size)
    }

    /**
     * Tests that selection field is filled correctly.
     */
    @Test
    fun testSelectionFieldFilledCorrectly() {
        val players = createPlayers(3)

        rootService.gameSetupService.startNewGame(players, advanced = false)

        val game= rootService.currentGame
        checkNotNull(game)
        assertEquals(4, game.selectionField.size)
    }

}