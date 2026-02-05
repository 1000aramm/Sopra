package service.playerServiceTest

import entity.Biome
import entity.Color
import entity.FarawayGame
import entity.Player
import entity.PlayerType
import entity.RegionCard
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import service.PlayerService
import service.Refreshable
import service.RootService
import java.util.LinkedList

/** Test class specifically for the [service.PlayerService.drawRegion] method. */
class DrawRegionTest {

    private lateinit var root: RootService
    private lateinit var playerService: PlayerService
    private lateinit var testRefreshable: TestRefreshable
    private lateinit var player1: Player
    private lateinit var player2: Player
    private lateinit var game: FarawayGame

    /**
     * Helper class to capture refresh calls.
     */
    class TestRefreshable : Refreshable {
        var refreshDrawRegionCalled = false

        override fun refreshDrawRegion() {
            refreshDrawRegionCalled = true
        }
    }

    /**
     * Helper function to quickly create a dummy [entity.RegionCard] with specific parameters.
     *
     * @param id The unique identifier for the card.
     * @param duration The duration value of the card.
     * @return A valid [entity.RegionCard] instance with default values for other properties.
     */
    private fun createRegion(id: Int, duration: Int): RegionCard {
        return RegionCard(
            isNight = false,
            hasClue = false,
            biome = Biome.RED,
            resource = emptyList(),
            quest = null,
            id = id,
            duration = duration,
            questRequirement = emptyList()
        )
    }

    /**
     * Initializes the necessary services and game state before each test execution.
     * Sets up a fresh [RootService], [PlayerService], two players, and an empty [FarawayGame].
     */
    @BeforeEach
    fun setUp() {
        root = RootService()
        playerService = PlayerService(root)

        testRefreshable = TestRefreshable()
        playerService.addRefreshable(testRefreshable)

        player1 = Player(
            Color.RED, PlayerType.LOCAL, "Player 1",
            mutableListOf(), mutableListOf(), null, mutableListOf()
        )

        // Second player to test turn rotation (nextPlayer)
        player2 = Player(
            Color.BLUE, PlayerType.LOCAL, "Player 2",
            mutableListOf(), mutableListOf(), null, mutableListOf()
        )

        game = FarawayGame(
            sanctuaryDrawDeck = LinkedList(),
            regionDrawDeck = mutableListOf(),
            selectionField = mutableListOf(),
            players = mutableListOf(player1, player2),
            undoStack = mutableListOf(),
            redoStack = mutableListOf()
        )
        root.currentGame = game
    }

    /**
     * Test that a player successfully adds a card to their hand, it is removed from the field,
     * and the GUI is refreshed.
     */
    @Test
    fun testDrawRegionSuccess() {
        val region = createRegion(1, 10)
        game.selectionField.add(region)

        Assertions.assertTrue(player1.hand.isEmpty())

        // Action
        playerService.drawRegion(region)

        // Verify Player State
        Assertions.assertEquals(1, player1.hand.size)
        Assertions.assertEquals(region, player1.hand[0])

        // Verify Game State
        Assertions.assertFalse(game.selectionField.contains(region))
        Assertions.assertTrue(testRefreshable.refreshDrawRegionCalled)
    }

    /**
     * Test that drawing a region triggers the [service.GameService.nextPlayer] logic.
     */
    @Test
    fun testDrawRegionRotatesPlayer() {
        val region = createRegion(1, 10)
        game.selectionField.add(region)

        // Before action: Make sure that player 1 is first
        Assertions.assertEquals("Player 1", game.players[0].name)

        // Action
        playerService.drawRegion(region)

        // After action: Player 1 moves to end, Player 2 becomes first (Standard Queue rotation)
        if (game.players.size > 1) {
            Assertions.assertNotEquals(
                "Player 1",
                game.players[0].name,
                "Current player should have changed after drawing"
            )
            Assertions.assertEquals("Player 2", game.players[0].name)
        }
    }

    /** Test that [IllegalArgumentException] is thrown if the selected card is not in the selection field. */
    @Test
    fun testDrawRegionThrowsIfCardNotInField() {
        val regionOnField = createRegion(1, 10)
        val regionCheating = createRegion(99, 10)

        // Only regionOnField is in the game
        game.selectionField.add(regionOnField)

        assertThrows<IllegalArgumentException> {
            playerService.drawRegion(regionCheating)
        }
    }

    /** Test that [IllegalStateException] is thrown if the player already has 3 cards (hand full). */
    @Test
    fun testDrawRegionThrowsIfHandFull() {
        val regionTarget = createRegion(10, 10)
        game.selectionField.add(regionTarget)

        player1.hand.add(createRegion(1, 1))
        player1.hand.add(createRegion(2, 1))
        player1.hand.add(createRegion(3, 1))

        assertThrows<IllegalStateException> {
            playerService.drawRegion(regionTarget)
        }
    }

    /**
     * Test logic for end of exploration phase.
     * If all players have drawn a card, the selection field should be refilled.
     */
    @Test
    fun testRefillLogicWhenPhaseEnds() {
        // Setup: Player 2 already has 3 cards (finished phase)
        player2.hand.add(createRegion(1, 1))
        player2.hand.add(createRegion(2, 1))
        player2.hand.add(createRegion(3, 1))

        // Setup: Player 1 has 2 cards (needs 1 more)
        player1.hand.add(createRegion(4, 1))
        player1.hand.add(createRegion(5, 1))

        // Add multiple cards to the deck.
        for (i in 100..105) {
            game.regionDrawDeck.add(createRegion(i, 5))
        }

        val targetRegion = createRegion(99, 10)
        game.selectionField.add(targetRegion)

        // Action: Player 1 draws the last needed card
        playerService.drawRegion(targetRegion)

        // Verify: Player 1 has 3 cards
        Assertions.assertEquals(3, player1.hand.size)

        // Verify: The deck size decreased because cards were moved to selection field
        Assertions.assertTrue(game.regionDrawDeck.size < 6, "Deck should be used to refill")
    }
}