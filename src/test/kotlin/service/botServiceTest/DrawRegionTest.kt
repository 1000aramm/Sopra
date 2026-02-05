package service

import entity.*
import entity.Quest.*
import kotlin.test.*

/**
 * Test class for [BotService.drawRegion()]
 */

class DrawRegionTest {

    private lateinit var rootService: RootService
    private lateinit var botService: BotService

    private val badCardForBeginning = RegionCard(
        isNight = false,
        hasClue = false,
        biome = Biome.RED,
        resource = listOf(Resource.ANIMAL, Resource.MINERAL),
        quest = NoQuest(0),
        id = 0,
        duration = 1,
        questRequirement = emptyList()
    )

    private val perfectCard = RegionCard(
        isNight = false,
        hasClue = false,
        biome = Biome.BLUE,
        resource = emptyList(),
        quest = ResourceQuest(listOf(Resource.PLANT, Resource.PLANT,
            Resource.MINERAL, Resource.MINERAL), 18),
        id = 63,
        duration = 64,
        questRequirement = listOf(Resource.PLANT, Resource.PLANT, Resource.MINERAL, Resource.MINERAL)
    )

    private val deckCards = mutableListOf(
        RegionCard(false, true, Biome.GREEN, emptyList(),
            ResourceQuest(listOf(Resource.ANIMAL,Resource.ANIMAL, Resource.ANIMAL, Resource.MINERAL),
                3 ), 57, 58,
            emptyList()),
        RegionCard(false, false, Biome.RED, listOf(Resource.ANIMAL, Resource.PLANT),
            null, 6, 7, emptyList())
    )

    @BeforeTest
    /**
    * Sets up the test environment before each test case.
    */
    fun setup() {
        rootService = RootService()
        botService = rootService.botService
    }

    /**
     * Test for simple bot.
     */
    @Test
    fun simpleBotDrawsRandomRegion() {
        val player1 = Player(
            color = Color.RED,
            playerType = PlayerType.SIMPLE_BOT,
            name = "Simple Bot",
            playedRegions = mutableListOf(),
            hand = mutableListOf(),
            selectedCard = null,
            playedSanctuaries = mutableListOf()
        )
        val neededResource1 = listOf(Resource.MINERAL, Resource.MINERAL,
            Resource.MINERAL, Resource.MINERAL, Resource.MINERAL)
        val neededResource2 = listOf(Resource.MINERAL, Resource.MINERAL, Resource.MINERAL, Resource.MINERAL)
        val startingCard1 = RegionCard(false, false, Biome.BLUE, emptyList(),
            ResourceQuest(neededResource1, 24), 67, 68,
            neededResource1)
        val startingCard2 = RegionCard(false, false, Biome.BLUE, emptyList(),
            ResourceQuest(neededResource2, 20), 65, 66,
            neededResource2)

        player1.hand.addAll(listOf(startingCard1, startingCard2))


        val player2 = Player(
            color = Color.BLUE,
            playerType = PlayerType.LOCAL,
            name = "Player 2",
            playedRegions = mutableListOf(),
            hand = mutableListOf(),
            selectedCard = null,
            playedSanctuaries = mutableListOf()
        )

        val game = FarawayGame(
            sanctuaryDrawDeck = mutableListOf(),
            regionDrawDeck = deckCards.toMutableList(),
            selectionField = mutableListOf(badCardForBeginning, perfectCard),
            players = mutableListOf(player1, player2),
            undoStack = mutableListOf(),
            redoStack = mutableListOf()
        )
        rootService.currentGame = game


        botService.drawRegion(player1)


        assertEquals(3, player1.hand.size, "Simple Bot should have drawn a card to get back to 3 hand cards")
        assertEquals(1, game.selectionField.size, "One card should be removed from the selection field")
    }

    /**
     * Test for complex bot.
     */
    @Test
    fun complexBotDrawsRegion() {
        val player1 = Player(
            color = Color.BLUE,
            playerType = PlayerType.COMPLEX_BOT,
            name = "Complex Bot",
            playedRegions = mutableListOf(),
            hand = mutableListOf(),
            selectedCard = null,
            playedSanctuaries = mutableListOf()
        )
        val neededResource1 = listOf(Resource.MINERAL, Resource.MINERAL,
            Resource.MINERAL, Resource.MINERAL, Resource.MINERAL)
        val neededResource2 = listOf(Resource.MINERAL,
            Resource.MINERAL, Resource.MINERAL, Resource.MINERAL)
        val startingCard1 = RegionCard(false, false, Biome.BLUE, emptyList(),
            ResourceQuest(neededResource1, 24), 67, 68,
            emptyList())
        val startingCard2 = RegionCard(false, false, Biome.BLUE, emptyList(),
            ResourceQuest(neededResource2, 20), 65, 66,
            emptyList())
        player1.hand.addAll(listOf(startingCard1, startingCard2))


        val player2 = Player(
            color = Color.RED,
            playerType = PlayerType.SIMPLE_BOT,
            name = "Player 2",
            playedRegions = mutableListOf(),
            hand = mutableListOf(),
            selectedCard = null,
            playedSanctuaries = mutableListOf()
        )

        val game = FarawayGame(
            sanctuaryDrawDeck = mutableListOf(),
            regionDrawDeck = deckCards.toMutableList(),
            selectionField = mutableListOf(badCardForBeginning, perfectCard),
            players = mutableListOf(player1, player2),
            undoStack = mutableListOf(),
            redoStack = mutableListOf()
        )
        rootService.currentGame = game

        botService.drawRegion(player1)
        checkNotNull(game)
        assertEquals(3, player1.hand.size, "Complex Bot should have 3 handcards")
        assertTrue(player1.hand.contains(perfectCard), "Complex Bot should have a perfect card")
        assertFalse(game.selectionField.contains(perfectCard), "The perfect card should be removed from the center")
    }


}