package service

import entity.*
import kotlin.test.*
import org.junit.jupiter.api.Test

/** Test cased for [service.PlayerService] */
class PlayRegionTest {

    private lateinit var root: RootService
    private lateinit var testRefreshable: TestRefreshable
    // Players
    private lateinit var player1: Player
    private lateinit var player2: Player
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
        root.addRefreshable(testRefreshable)
        // initialize players
        player1 = Player(Color.RED, PlayerType.LOCAL, "Alex", mutableListOf(),
            mutableListOf(), null, mutableListOf())
        player2 = Player(Color.BLUE, PlayerType.LOCAL, "Bill", mutableListOf(),
            mutableListOf(), null, mutableListOf())
        // initialize region cards
        card1 = RegionCard(false, false, Biome.RED, listOf(Resource.MINERAL),
            null, 0,1, emptyList())
        card2 = RegionCard(false, false, Biome.BLUE, listOf(Resource.PLANT),
            null, 0,2, emptyList())
        card3 = RegionCard(false, false, Biome.GREEN, listOf(Resource.ANIMAL),
            null, 0,3, emptyList())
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

    /** Helper to set up starting hands for playRegion tests */
    private fun setupStartingHands() {
        root.playerService.selectStartingHand(listOf(
            player1 to listOf(card1, card2, card3),
            player2 to listOf(card4, card5, card6)
        ))
    }

    /**
     * Tests successful region card play with simultaneous reveal.
     * Verifies that cards are hidden until all players select, then revealed and sorted by duration.
     */
    @Test
    fun testPlayRegion() {
        val game = checkNotNull(root.currentGame) { "No game is currently running." }
        setupStartingHands()

        // ===== Alex plays card3 (duration=3), Bill plays card6 (duration=6) ====
        // Alex selection (still hidden) - after nextPlayer(), order is [Bill, Alex]
        root.playerService.playRegion(card3)
        assertEquals(card3, game.players[1].selectedCard)  // Alex is now at index 1

        // Bill selection triggers reveal + sort + memento
        root.playerService.playRegion(card6)
        assertEquals(listOf(card3), game.players[0].playedRegions)
        assertEquals(listOf(card6), game.players[1].playedRegions)
        assertNull(game.players[0].selectedCard)
        assertNull(game.players[1].selectedCard)

        // sorted by duration: Alex (3) < Bill (6)
        assertEquals("Alex", game.players[0].name)
        assertEquals("Bill", game.players[1].name)

        assertEquals(3, game.undoStack.size)
        assertTrue(game.redoStack.isEmpty())
    }

    /**
     * ERROR: a played card is not in any player's hand
     */
    @Test
    fun testPlayRegionCardNotInHand() {
        setupStartingHands()

        // card7 is not in any player's hand
        assertFailsWith<IllegalArgumentException> {
            root.playerService.playRegion(card7)
        }
    }

    /**
     * ERROR: a player cannot select a second card in the same round.
     */
    @Test
    fun testPlayRegionPlayerSelectsTwice() {
        val game = checkNotNull(root.currentGame) { "No game is currently running." }
        setupStartingHands()

        // manually set selectedCard to simulate player already selected
        game.players[0].selectedCard = card1

        // player tries to select again
        assertFailsWith<IllegalStateException> { root.playerService.playRegion(card2) }
    }

    /**
     * ERROR: a player with 8 played regions cannot play another card.
     */
    @Test
    fun testPlayRegionPlayerHas8Regions() {
        val game = checkNotNull(root.currentGame) { "No game is currently running." }

        // player has played 8 regionCards
        game.players[0].playedRegions.clear()
        game.players[0].playedRegions.addAll(listOf(card1, card2, card3, card4, card5, card6, card7, card8))
        val newCard = RegionCard(isNight = false, hasClue = false, biome = Biome.RED,
            resource = emptyList(), quest = null, id = 0, duration = 9, questRequirement = emptyList())
        game.players[0].hand.add(newCard)

        assertFailsWith<IllegalStateException> { root.playerService.playRegion(newCard) }
    }

    /**
     * REFRESHABLE: refreshables are only called after all players have selected their cards.
     */
    @Test
    fun testPlayRegionRefreshables() {
        setupStartingHands()
        testRefreshable.reset()

        // Alex selection - refreshables should NOT be called yet
        root.playerService.playRegion(card3)
        assertFalse(testRefreshable.refreshPlayRegionCalled)
        assertTrue(testRefreshable.refreshAfterNextPlayerCalled)

        // Bill selection triggers reveal - refreshables should be called
        root.playerService.playRegion(card6)
        assertTrue(testRefreshable.refreshPlayRegionCalled)
        assertTrue(testRefreshable.refreshAfterNextPlayerCalled)
    }
}



