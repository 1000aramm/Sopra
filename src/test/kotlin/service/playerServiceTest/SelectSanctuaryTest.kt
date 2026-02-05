package service.playerServiceTest

import entity.Biome
import entity.Color
import entity.FarawayGame
import entity.Player
import entity.PlayerType
import entity.RegionCard
import entity.SanctuaryCard
import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import service.PlayerService
import service.Refreshable
import service.RootService
import java.util.LinkedList

/**
 * Test class specifically for the Sanctuary selection logic within [service.PlayerService].
 */
class SelectSanctuaryTest {

    private lateinit var root: RootService
    private lateinit var playerService: PlayerService
    private lateinit var testRefreshable: TestRefreshable
    private lateinit var player: Player
    private lateinit var game: FarawayGame

    /**
     * Helper class to capture refresh calls for verification.
     */
    class TestRefreshable : Refreshable {
        var receivedSanctuaryCandidates: List<SanctuaryCard>? = null
        var playedSanctuary: SanctuaryCard? = null

        override fun refreshSelectSanctuary(sanctuaries: List<SanctuaryCard>) {
            receivedSanctuaryCandidates = sanctuaries
        }

        override fun refreshPlaySanctuary(sanctuary: SanctuaryCard) {
            playedSanctuary = sanctuary
        }
    }

    private fun createRegion(id: Int, duration: Int, hasClue: Boolean): RegionCard {
        return RegionCard(false, hasClue, Biome.RED, emptyList(), null, id, duration, emptyList())
    }

    private fun createSanctuary(id: Int, hasClue: Boolean): SanctuaryCard {
        return SanctuaryCard(false, hasClue, Biome.BLUE, emptyList(), null, id)
    }

    /**
     * Initializes the test environment before each test.
     * Sets up the [RootService], [PlayerService], and creates a default [FarawayGame] state with a test player.
     */
    @BeforeEach
    fun setUp() {
        root = RootService()
        // Initialize services if needed by constructor logic
        // PlayerService(root) = root.playerService
        playerService = PlayerService(root)
        testRefreshable = TestRefreshable()
        playerService.addRefreshable(testRefreshable)

        player = Player(Color.RED, PlayerType.LOCAL, "Test", mutableListOf(), mutableListOf(), null, mutableListOf())
        game = FarawayGame(
            sanctuaryDrawDeck = LinkedList(),
            regionDrawDeck = mutableListOf(),
            selectionField = mutableListOf(),
            players = mutableListOf(player),
            undoStack = mutableListOf(),
            redoStack = mutableListOf()
        )
        root.currentGame = game
    }

    /** Test that [PlayerService.countPlayerClues] accurately sums clues from played regions and sanctuaries. */
    @Test
    fun testCountPlayerCluesReturnsCorrectSum() {
        val r1 = createRegion(1, 10, true)
        val r2 = createRegion(2, 12, false)
        val s1 = createSanctuary(101, true)

        player.playedRegions.addAll(listOf(r1, r2))
        player.playedSanctuaries.add(s1)

        val result = playerService.countPlayerClues()

        Assertions.assertEquals(2, result)
    }

    /** Test that [PlayerService.calculateCandidatesForSanctuary]
     * sends correct amount of cards (clues + 1) to refreshables. */
    @Test
    fun testCalculateCandidatesDeterminesCorrectAmount() {
        player.playedRegions.add(createRegion(1, 10, true)) // 1 Clue -> Expect 2 cards

        val s1 = createSanctuary(1, false)
        val s2 = createSanctuary(2, false)
        val s3 = createSanctuary(3, false)
        game.sanctuaryDrawDeck.addAll(listOf(s1, s2, s3))

        playerService.calculateCandidatesForSanctuary()

        val candidates = checkNotNull(testRefreshable.receivedSanctuaryCandidates) {
            "Candidates should not be null"
        }
        Assertions.assertEquals(2, candidates.size)
        Assertions.assertFalse(candidates.contains(s1))
        Assertions.assertTrue(candidates.contains(s2))
        Assertions.assertTrue(candidates.contains(s3))
    }

    /** Test that [PlayerService.canSelectSanctuary] triggers selection when duration increases. */
    @Test
    fun testCanSelectSanctuaryWithIncreasingDuration() {
        player.playedRegions.add(createRegion(1, 10, false))
        player.playedRegions.add(createRegion(2, 20, false)) // 20 > 10

        val s1 = createSanctuary(1, false)
        game.sanctuaryDrawDeck.add(s1)

        playerService.canSelectSanctuary()

        val candidates = checkNotNull(testRefreshable.receivedSanctuaryCandidates) {
            "Candidates should not be null"
        }
        Assertions.assertTrue(candidates.isNotEmpty())
    }

    /** Test that [PlayerService.canSelectSanctuary] sends empty list when duration does not increase. */
    @Test
    fun testCanSelectSanctuaryWithDecreasingDuration() {
        player.playedRegions.add(createRegion(1, 20, false))
        player.playedRegions.add(createRegion(2, 10, false)) // 10 < 20

        playerService.canSelectSanctuary()

        val candidates = checkNotNull(testRefreshable.receivedSanctuaryCandidates) {
            "Candidates should not be null"
        }
        Assertions.assertTrue(candidates.isEmpty())
    }

    /** Test that [PlayerService.selectSanctuary] adds card to player,
     * removes from deck, and returns unselected cards. */
    @Test
    fun testSelectSanctuaryUpdatesStateCorrectly() {
        val sTarget = createSanctuary(1, false)
        val sUnselected = createSanctuary(2, false)
        val sRemaining = createSanctuary(3, false)

        // Setup deck: sRemaining, sUnselected, sTarget (so sTarget is in last 2)
        game.sanctuaryDrawDeck.addAll(listOf(sRemaining, sUnselected, sTarget))

        // Player has 0 clues, but logic counts 0+1 = 1 card if we don't force clues.
        // To test unselected returning to deck, player needs 1 clue to draw 2 cards.
        player.playedRegions.add(createRegion(99, 10, true))

        playerService.selectSanctuary(sTarget)

        // Verify player has card
        Assertions.assertTrue(player.playedSanctuaries.contains(sTarget))
        Assertions.assertEquals(1, player.playedSanctuaries.size)

        // Verify card removed from deck
        Assertions.assertFalse(game.sanctuaryDrawDeck.contains(sTarget))

        // Verify unselected returns to index 0
        Assertions.assertEquals(sUnselected, game.sanctuaryDrawDeck[0])
        Assertions.assertEquals(2, game.sanctuaryDrawDeck.size) // sUnselected + sRemaining

        Assertions.assertEquals(sTarget, testRefreshable.playedSanctuary)
    }

    /** Test that [PlayerService.selectSanctuary] throws exception for invalid card selection. */
    @Test
    fun testSelectSanctuaryThrowsOnInvalidCard() {
        val s1 = createSanctuary(1, false)
        val sInvalid = createSanctuary(99, false)
        game.sanctuaryDrawDeck.add(s1)

        assertThrows<IllegalArgumentException> {
            playerService.selectSanctuary(sInvalid)
        }
    }
}