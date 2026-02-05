package service

import entity.*
import service.*
import kotlin.test.*
import org.junit.jupiter.api.Test


/** Test cased for [PlayerService] */
class SelectStartingHandTest {

    private lateinit var root: RootService
    private lateinit var testRefreshable: TestRefreshable
    // Players
    private lateinit var player1: Player
    private lateinit var player2: Player
    private lateinit var unknownPlayer: Player
    // Region cards
    private lateinit var card1: RegionCard
    private lateinit var card2: RegionCard
    private lateinit var card3: RegionCard
    private lateinit var card4: RegionCard
    private lateinit var card5: RegionCard
    private lateinit var card6: RegionCard
    private lateinit var card7: RegionCard
    private lateinit var card8: RegionCard


    @BeforeTest
    /**
    * Sets up the test environment before each test case.
    */
    fun setUp() {
        root = RootService()
        testRefreshable = TestRefreshable()
        root.playerService.addRefreshable(testRefreshable)
        // initialize players
        player1 = Player(Color.RED, PlayerType.LOCAL, "Alex", mutableListOf(),
            mutableListOf(), null, mutableListOf())
        player2 = Player(Color.BLUE, PlayerType.LOCAL, "Bill", mutableListOf(),
            mutableListOf(), null, mutableListOf())
        unknownPlayer = Player(Color.GREEN, PlayerType.LOCAL, "Unknown", mutableListOf(),
            mutableListOf(), null, mutableListOf())
        // initialize region cards
        card1 = RegionCard(false, false, Biome.RED, listOf(Resource.MINERAL),
            null, 0,1, emptyList())
        card2 = RegionCard(false, false, Biome.BLUE, listOf(Resource.PLANT),
            null,0, 2, emptyList())
        card3 = RegionCard(false, false, Biome.GREEN, listOf(Resource.ANIMAL),
            null,0, 3, emptyList())
        card4 = RegionCard(false, false, Biome.YELLOW, listOf(Resource.MINERAL),
            null, 0,4, emptyList())
        card5 = RegionCard(false, false, Biome.RED, listOf(Resource.PLANT),
            null, 0,5, emptyList())
        card6 = RegionCard(false, false, Biome.BLUE, listOf(Resource.ANIMAL),
            null, 0,6, emptyList())
        card7 = RegionCard(false, true, Biome.GREEN,
            listOf(Resource.MINERAL, Resource.MINERAL),
            null, 0,7, emptyList())
        card8 = RegionCard(true, false, Biome.YELLOW,
            listOf(Resource.PLANT, Resource.ANIMAL),
            null, 0,8, emptyList())
        // set up the game with 2 players and 8 cards
        root.currentGame = FarawayGame(
            sanctuaryDrawDeck = mutableListOf(),
            regionDrawDeck = mutableListOf(card1, card2, card3, card4, card5, card6, card7, card8),
            selectionField = mutableListOf(),
            players = mutableListOf(player1, player2),
            undoStack = mutableListOf(),
            redoStack = mutableListOf()
        )
    }

    /** Test success with selected Card to each player and they are deleted from draw deck */
    @Test
    fun testSelectStartingHandSuccessful() {
        val game = checkNotNull(root.currentGame) { "No game is currently running." }

        val selections = listOf(
            player1 to listOf(card1, card2, card3),
            player2 to listOf(card4, card5, card6)
        )
        root.playerService.selectStartingHand(selections)

        assertTrue(game.players[0].hand.containsAll(listOf(card1, card2, card3)))
        assertTrue(game.players[1].hand.containsAll(listOf(card4, card5, card6)))
        assertTrue(game.regionDrawDeck.containsAll(listOf(card7, card8)))
    }

    /** ERROR: when player count is invalid (not 2-6) */
    @Test
    fun testSelectStartingHandInvalidPlayerCount() {
        // Setup game with only 1 player
        root.currentGame = FarawayGame(
            sanctuaryDrawDeck = mutableListOf(),
            regionDrawDeck = mutableListOf(card1, card2, card3),
            selectionField = mutableListOf(),
            players = mutableListOf(player1),
            undoStack = mutableListOf(),
            redoStack = mutableListOf()
        )

        assertFailsWith<IllegalArgumentException> {
            root.playerService.selectStartingHand(
                listOf(player1 to listOf(card1, card2, card3))
            )
        }
    }

    /** ERROR: when region card count is invalid (not 3 cards per player) */
    @Test
    fun testSelectStartingHandInvalidCardCount() {
        // Player1 gets 2 cards, Player2 gets 3 cards (invalid)
        assertFailsWith<IllegalArgumentException> {
            root.playerService.selectStartingHand(
                listOf(
                    player1 to listOf(card1, card2),
                    player2 to listOf(card3, card4, card5)
                )
            )
        }
    }

    /** ERROR: when duplicate region cards are selected */
    @Test
    fun testSelectStartingHandDuplicateCards() {
        // card1 is selected by both players (invalid)
        assertFailsWith<IllegalArgumentException> {
            root.playerService.selectStartingHand(
                listOf(
                    player1 to listOf(card1, card2, card3),
                    player2 to listOf(card1, card4, card6)
                )
            )
        }
    }

    /** ERROR: when player is not in the game */
    @Test
    fun testSelectStartingHandPlayerNotInGame() {
        // unknownPlayer is not in the game
        assertFailsWith<IllegalArgumentException> {
            root.playerService.selectStartingHand(
                listOf(
                    player1 to listOf(card1, card2, card3),
                    unknownPlayer to listOf(card4, card5, card6)
                )
            )
        }
    }

    /** REFRESHABLE: is called after starting hand selection */
    @Test
    fun testSelectStartingHandRefreshableCalled() {
        testRefreshable.reset()
        assertFalse(testRefreshable.refreshAfterStartGameCalled)

        root.playerService.selectStartingHand(
            listOf(
                player1 to listOf(card1, card2, card3),
                player2 to listOf(card4, card5, card6)
            )
        )

        assertTrue(testRefreshable.refreshAfterStartGameCalled)
    }
}