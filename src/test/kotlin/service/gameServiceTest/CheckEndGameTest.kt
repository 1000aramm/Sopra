package service

import entity.*
import kotlin.test.*

/** Test class specifically for the [GameService.checkEndGame] method. */
class CheckEndGameTest {

    private lateinit var root: RootService
    private lateinit var testRefreshable: TestRefreshable

    @BeforeTest
    /**
    * Sets up the test environment before each test case.
    */
    fun setUp() {
        root = RootService()
        testRefreshable = TestRefreshable()
        root.addRefreshable(testRefreshable)
    }

    /** HELPER: creates a RegionCard with specified duration. */
    private fun regionCardwithDuration(duration: Int)
            = RegionCard(isNight = false, hasClue = false, Biome.RED, emptyList(),
        null, 0, duration, emptyList())

    /** HELPER: creates a player with descending durations (no sanctuary needed). */
    private fun RegionCardCount(name: String, color: Color, regionCount: Int) = Player(
        color,
        PlayerType.LOCAL,
        name,
        (regionCount downTo 1).map { regionCardwithDuration(it) }.toMutableList(),
        mutableListOf(),
        null,
        mutableListOf()
    )

    /** returns false when players have not yet played 8 regions. */
    @Test
    fun testNo8RegionCards() {
        val player1 = RegionCardCount("Alice", Color.RED, 5)
        val player2 = RegionCardCount("Bob", Color.BLUE, 5)
        val player3 = RegionCardCount("Charlie", Color.GREEN, 5)
        val player4 = RegionCardCount("Diana", Color.YELLOW, 5)

        root.currentGame = FarawayGame(
            mutableListOf(), mutableListOf(), mutableListOf(),
            mutableListOf(player1, player2, player3, player4),
            mutableListOf(), mutableListOf()
        )

        assertFalse(root.gameService.checkEndGame())
        assertFalse(testRefreshable.refreshAfterEndGameCalled)
    }

    /** returns true when all players have 8 regions and no sanctuary selections pending. */
    @Test
    fun testYes8RegionCards() {       // created with descending duration
        val player1 = RegionCardCount("Alice", Color.RED, 8)
        val player2 = RegionCardCount("Bob", Color.BLUE, 8)
        val player3 = RegionCardCount("Charlie", Color.GREEN, 8)
        val player4 = RegionCardCount("Diana", Color.YELLOW, 8)

        root.currentGame = FarawayGame(
            mutableListOf(), mutableListOf(), mutableListOf(),
            mutableListOf(player1, player2, player3, player4),
            mutableListOf(), mutableListOf()
        )

        assertTrue(root.gameService.checkEndGame())
        assertTrue(testRefreshable.refreshAfterEndGameCalled)
    }

    /** ERROR: players have different numbers of played regions. */
    @Test
    fun testPlayersHaveDifferentRegionCounts() {
        val player1 = RegionCardCount("Alice", Color.RED, 6) // different count
        val player2 = RegionCardCount("Bob", Color.BLUE, 7)
        val player3 = RegionCardCount("Charlie", Color.GREEN, 7)
        val player4 = RegionCardCount("Diana", Color.YELLOW, 7)

        root.currentGame = FarawayGame(
            mutableListOf(), mutableListOf(), mutableListOf(),
            mutableListOf(player1, player2, player3, player4),
            mutableListOf(), mutableListOf()
        )

        assertFailsWith<IllegalArgumentException> {
            root.gameService.checkEndGame()
        }
    }
}