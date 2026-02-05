package service

import entity.*
import service.*
import kotlin.test.*
import org.junit.jupiter.api.Test

/** Test class specifically for the [GameService.nextPlayer] method. */
class NextPlayerTest {

    private lateinit var root: RootService
    private lateinit var testRefreshable: TestRefreshable
    private lateinit var player1: Player
    private lateinit var player2: Player
    private lateinit var player3: Player

    @BeforeTest
    /**
    * Sets up the test environment before each test case.
    */
    fun setUp() {
        root = RootService()
        testRefreshable = TestRefreshable()
        root.addRefreshable(testRefreshable)

        player1 = Player(Color.RED, PlayerType.LOCAL, "Alex", mutableListOf(),
            mutableListOf(),
            null, mutableListOf())
        player2 = Player(Color.BLUE, PlayerType.LOCAL, "Bob", mutableListOf(),
            mutableListOf(),
            null, mutableListOf())
        player3 = Player(Color.GREEN, PlayerType.LOCAL, "Crop", mutableListOf(),
            mutableListOf(),
            null, mutableListOf())

        root.currentGame = FarawayGame(
            sanctuaryDrawDeck = mutableListOf(),
            regionDrawDeck = mutableListOf(),
            selectionField = mutableListOf(),
            players = mutableListOf(player1, player2, player3),
            undoStack = mutableListOf(),
            redoStack = mutableListOf()
        )

    }

    /** Test that nextPlayer rotates players correctly. */
    @Test
    fun testNextPlayerRotatesOrder() {
        val game = checkNotNull(root.currentGame) { "No game is running" }
        val players = game.players

        root.gameService.nextPlayer()
        assertEquals(player2, players[0])
        assertEquals(player3, players[1])
        assertEquals(player1, players[2])

        root.gameService.nextPlayer()
        assertEquals(player3, players[0])
        assertEquals(player1, players[1])
        assertEquals(player2, players[2])

        assertTrue(testRefreshable.refreshAfterNextPlayerCalled)
    }
}

