package service


import edu.udo.cs.sopra.ntf.InitMessage
import entity.*
import entity.Quest.BiomeQuest
import entity.Quest.ResourceQuest
import entity.Quest.ClueQuest
import entity.Quest.BiomeSetQuest
import entity.Quest.NightQuest
import entity.Quest.NoQuest
import entity.FarawayGame
import entity.Player
import entity.RegionCard
import entity.SanctuaryCard
import service.network.ConnectionState

/**
 * Service class that manages setting-up/starting a Faraway game.
 *
 * @param rootService The [RootService] that provides access to the overall game state and the other services.
 *
 * @see RootService
 * @see AbstractRefreshingService
 */
class GameSetupService(private val rootService: RootService) : AbstractRefreshingService() {


    /**
     * Initializes and starts a new game of Faraway.
     *
     * @param players List of players in play order (must contain 2–6 players)
     * @param advanced true for advanced variant, false for standard variant
     *
     * @throws IllegalArgumentException if player count or player data is invalid
     * @throws IllegalStateException if a game is already in progress
     */
    fun startNewGame(players: List<Player>, advanced: Boolean) {
        require(players.size in 2..6) { "Player count must be between 2 and 6, but was ${players.size}" }
        require(players.all { it.name.isNotBlank() }) { "All players must have a valid name" }
        check(rootService.currentGame == null) { "Cannot start new game: a game is already in progress" }

        val game = FarawayGame(
            sanctuaryDrawDeck = createSanctuaryDrawDeck(),
            regionDrawDeck = createRegionDrawDeck(),
            selectionField = mutableListOf(),
            players = players.toMutableList(),
            undoStack = mutableListOf(),
            redoStack = mutableListOf()
        )

        println("[StartNewGameService] Game has been created")

        rootService.currentGame = game

        if (rootService.gameService.isNetworkGame()) {
            if (advanced) {
                startAdvancedNetworkGame(game)
            } else {
                startNormalNetworkGame(game, players)
            }
        } else {
            startLocalGame(game, players, advanced)
        }
    }

    private fun startAdvancedNetworkGame(game: FarawayGame) {
        val regionDrawDeckCopy: MutableList<RegionCard> = mutableListOf()
        regionDrawDeckCopy.addAll(game.regionDrawDeck)
        val messagePlayerList: MutableList<Pair<String, List<Int>>> = mutableListOf()

        for (player in game.players) {
            val tempPlayerHand: MutableList<Int> = mutableListOf()

            repeat(5) {
                tempPlayerHand.add(regionDrawDeckCopy.removeFirst().id)
            }
            println("[AdvancedGameNetworkSetup] Player " + player.name +
                    " has been given these card id's " + tempPlayerHand)
            messagePlayerList.add(Pair(player.name, tempPlayerHand))
        }

        val regionCardIdList = regionDrawDeckCopy.map { it.id }
        val sanctuaryCardIdList = game.sanctuaryDrawDeck.map { it.id }

        val message = InitMessage(
            messagePlayerList,
            regionCardIdList,
            sanctuaryCardIdList,
            true
        )

        val client = checkNotNull(rootService.networkService.client)
        client.sendGameActionMessage(message)

        game.regionDrawDeck.reverse()
        game.sanctuaryDrawDeck.reverse()

        // ConnectionState is set in GUI refreshable
        onAllRefreshables { refreshSelectStartingCards() }
    }

    private fun startNormalNetworkGame(game: FarawayGame, players: List<Player>) {
        repeat(3) {
            for (player in players) {
                player.hand.add(game.regionDrawDeck.removeLast())
            }
        }

        val messagePlayerList: MutableList<Pair<String, List<Int>>> = mutableListOf()
        for (i in 0..<game.players.size) {
            messagePlayerList.add(
                Pair(
                    game.players[i].name,
                    game.players[i].hand.map { it.id }
                )
            )
        }

        val message = InitMessage(
            messagePlayerList,
            game.regionDrawDeck.map { it.id },
            game.sanctuaryDrawDeck.map { it.id },
            false
        )

        val client = checkNotNull(rootService.networkService.client)
        client.sendGameActionMessage(message)

        game.regionDrawDeck.reverse()
        game.sanctuaryDrawDeck.reverse()

        if (game.players.first().playerType != PlayerType.NETWORK) {
            rootService.networkService.updateConnectionState(
                ConnectionState.PLAYING_SELECT_REGION_CARD
            )
        } else {
            rootService.networkService.updateConnectionState(
                ConnectionState.PLAYING_WAITING_FOR_OPPONENT_REGION_CARD
            )
        }

        rootService.gameService.refillSelectionField()
        onAllRefreshables { refreshAfterStartGame() }
    }

    private fun startLocalGame(game: FarawayGame, players: List<Player>, advanced: Boolean) {
        rootService.gameService.refillSelectionField()

        if (advanced) {
            onAllRefreshables { refreshSelectStartingCards() }
        } else {
            repeat(3) {
                for (player in players) {
                    player.hand.add(game.regionDrawDeck.removeLast())
                }
            }
            game.undoStack.add(Memento(game.clone()))
            onAllRefreshables { refreshAfterStartGame() }
        }
    }
    /**
* Initializes a network game for a client that joins an existing session.
    *
    * Reconstructs the complete game state from the received [InitMessage],
    * including draw stacks, players, and starting hands. The local player
    * instance is reused, while all other players are created as network players.
    *
    * @param initMessage Initialization message received from the host containing
    * all data required to rebuild the game state.
    * @param localPlayer The local player instance representing this client.
    *
    * @throws IllegalStateException if a game is already running
    * @throws IllegalStateException if the network client has not been initialized
    */
    fun startNewJoinedGame(initMessage: InitMessage, localPlayer: Player) {
        check(rootService.currentGame == null) { "Cannot start new game: a game is already in progress" }
        checkNotNull(rootService.networkService.client) { "client hasn't been initialised yet" }
        val regionCardMap = rootService.networkService.comparisonRegionDrawDeck.associateBy { it.id }
        val regionCardDrawStack: MutableList<RegionCard> =
            initMessage.drawStack.mapNotNull { id -> regionCardMap[id] } as MutableList<RegionCard>
        val sanctuaryCardMap = rootService.networkService.comparisonSanctuaryDrawDeck.associateBy { it.id }
        val sanctuaryCardDrawStack = initMessage.sanctuaryStack.mapNotNull { id -> sanctuaryCardMap[id] }
        val allPlayers: MutableList<Player> = mutableListOf()
        val allColorList: List<Color> = Color.entries
        for (i in 0..<initMessage.players.size) {
            if (initMessage.players[i].first == localPlayer.name) {
                if (initMessage.isAdvanced) {
                    allPlayers.add(Player(color = allColorList[i], playerType = localPlayer.playerType,
                            name = localPlayer.name,playedRegions = mutableListOf(),hand = mutableListOf(),
                            selectedCard = null,playedSanctuaries = mutableListOf())
                    ) } else {
                    allPlayers.add(Player(color = allColorList[i],playerType = localPlayer.playerType,
                            name = localPlayer.name,playedRegions = mutableListOf(),
                            hand = initMessage.players[i].second.map {
                                id -> regionCardMap[id] as RegionCard } as MutableList,
                            selectedCard = null,playedSanctuaries = mutableListOf())
                    ) } } else {
                if (initMessage.isAdvanced) {
                    allPlayers.add(Player(color = allColorList[i],playerType = PlayerType.NETWORK,
                            name = initMessage.players[i].first,playedRegions = mutableListOf(),hand = mutableListOf(),
                            selectedCard = null,playedSanctuaries = mutableListOf())
                    )
                } else {
                    allPlayers.add(Player(color = allColorList[i],playerType = PlayerType.NETWORK,
                            name = initMessage.players[i].first,playedRegions = mutableListOf(),
                            hand = initMessage.players[i].second.map {
                                id -> regionCardMap[id] as RegionCard } as MutableList,selectedCard = null,
                            playedSanctuaries = mutableListOf())
                    ) } } }
        for (player in initMessage.players) {
            println("[AdvancedGameNetworkSetup] Player " + player.first
                    + " has been given these card id's " + player.second) }
        if (initMessage.isAdvanced) {
            for (i in 0..<initMessage.players.size) {
                val handRegionCards: MutableList<RegionCard> =
                    initMessage.players[initMessage.players.size - i - 1].second.map {
                        id -> regionCardMap[id] as RegionCard }.toMutableList()
                repeat(handRegionCards.size) {
                    regionCardDrawStack.add(0, handRegionCards.removeLast()) } } }
        val game = FarawayGame(sanctuaryDrawDeck = sanctuaryCardDrawStack.reversed().toMutableList(),
            regionDrawDeck = regionCardDrawStack.reversed().toMutableList(), selectionField = mutableListOf(),
            players = allPlayers, undoStack = mutableListOf(), redoStack = mutableListOf())
        rootService.currentGame = game
        if (initMessage.isAdvanced) {
            onAllRefreshables { refreshSelectStartingCards() }
        } else {
            if (game.players.first().playerType != PlayerType.NETWORK) {
                rootService.networkService.updateConnectionState(ConnectionState.PLAYING_SELECT_REGION_CARD)
            } else {
                rootService.networkService.updateConnectionState(
                    ConnectionState.PLAYING_WAITING_FOR_OPPONENT_REGION_CARD) }
            rootService.gameService.refillSelectionField()
            onAllRefreshables { refreshAfterStartGame() } } }

    /**
     * creates a new sanctuary draw deck in a random order
     * */
    fun createSanctuaryDrawDeck(): MutableList<SanctuaryCard> {
        val deck = mutableListOf<SanctuaryCard>()

        // ID 68
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.GREEN,
                resource = emptyList(),
                quest = BiomeQuest(listOf(Biome.GREEN), 1),
                id = 68
            )
        )

        // ID 69
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.RED,
                resource = emptyList(),
                quest = BiomeQuest(listOf(Biome.RED), 1),
                id = 69
            )
        )

        // ID 70
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.BLUE,
                resource = emptyList(),
                quest = BiomeQuest(listOf(Biome.BLUE), 1),
                id = 70
            )
        )

        //ID 71
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.YELLOW,
                resource = emptyList(),
                quest = BiomeQuest(listOf(Biome.YELLOW), 1),
                id = 71
            )
        )

        //ID 72
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.GRAY,
                resource = emptyList(),
                quest = BiomeQuest(listOf(Biome.BLUE, Biome.YELLOW), 1),
                id = 72
            )
        )

        // ID 73
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.GRAY,
                resource = emptyList(),
                quest = BiomeQuest(listOf(Biome.GREEN, Biome.RED), 1),
                id = 73
            )
        )

        // ID 74
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.GRAY,
                resource = emptyList(),
                quest = BiomeQuest(listOf(Biome.YELLOW, Biome.RED), 1),
                id = 74
            )
        )

        //ID75
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.GRAY,
                resource = emptyList(),
                quest = BiomeQuest(listOf(Biome.GREEN, Biome.YELLOW), 1),
                id = 75
            )
        )

        //ID 76
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.GRAY,
                resource = emptyList(),
                quest = BiomeQuest(listOf(Biome.BLUE, Biome.GREEN), 1),
                id = 76
            )
        )

        //ID 77
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.GRAY,
                resource = emptyList(),
                quest = BiomeQuest(listOf(Biome.BLUE, Biome.RED), 1),
                id = 77
            )
        )

        //ID 78
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.BLUE,
                resource = listOf(Resource.ANIMAL),
                quest = NoQuest(0),
                id = 78
            )
        )

        // ID 79
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.BLUE,
                resource = listOf(Resource.MINERAL),
                quest = NoQuest(0),
                id = 79
            )
        )

        //ID 80
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.BLUE,
                resource = listOf(Resource.PLANT),
                quest = NoQuest(0),
                id = 80
            )
        )

        // ID 81
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.GREEN,
                resource = listOf(Resource.ANIMAL),
                quest = NoQuest(0),
                id = 81
            )
        )

        // ID 82
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.GREEN,
                resource = listOf(Resource.MINERAL),
                quest = NoQuest(0),
                id = 82
            )
        )

        // ID 83
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = true,
                biome = Biome.GREEN,
                resource = emptyList(),
                quest = NoQuest(0),
                id = 83
            )
        )

        // ID 84
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.RED,
                resource = listOf(Resource.ANIMAL),
                quest = NoQuest(0),
                id = 84
            )
        )

        // ID 85
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.RED,
                resource = listOf(Resource.PLANT),
                quest = NoQuest(0),
                id = 85
            )
        )

        // ID 86
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.RED,
                resource = listOf(Resource.MINERAL),
                quest = NoQuest(0),
                id = 86
            )
        )

        //ID 87
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.YELLOW,
                resource = listOf(Resource.MINERAL),
                quest = NoQuest(0),
                id = 87
            )
        )

        // ID 88
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = true,
                biome = Biome.YELLOW,
                resource = emptyList(),
                quest = NoQuest(0),
                id = 88
            )
        )

        //ID 89
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.YELLOW,
                resource = emptyList(),
                quest = BiomeSetQuest(4),
                id = 89
            )
        )

        //ID 90
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.YELLOW,
                resource = emptyList(),
                quest = ClueQuest(1),
                id = 90
            )
        )

        //ID 91
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.GRAY,
                resource = emptyList(),
                quest = NoQuest(5),
                id = 91
            )
        )

        //ID 92
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = true,
                biome = Biome.BLUE,
                resource = emptyList(),
                quest = NoQuest(0),
                id = 92
            )
        )

        //ID 93
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = true,
                biome = Biome.GRAY,
                resource = listOf(Resource.MINERAL),
                quest = NoQuest(0),
                id = 93
            )
        )

        // ID 94
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = true,
                biome = Biome.GRAY,
                resource = listOf(Resource.ANIMAL),
                quest = NoQuest(0),
                id = 94
            )
        )

        // ID 95
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = true,
                biome = Biome.GRAY,
                resource = listOf(Resource.PLANT),
                quest = NoQuest(0),
                id = 95
            )
        )

        // ID 96
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.GRAY,
                resource = emptyList(),
                quest = ResourceQuest(listOf(Resource.PLANT), 2),
                id = 96
            )
        )

        // ID 97
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.GRAY,
                resource = emptyList(),
                quest = ResourceQuest(listOf(Resource.MINERAL), 2),
                id = 97
            )
        )

        // ID 98
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.GRAY,
                resource = emptyList(),
                quest = ResourceQuest(listOf(Resource.ANIMAL), 2),
                id = 98
            )
        )

        // ID 99
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.GRAY,
                resource = emptyList(),
                quest = ClueQuest(2),
                id = 99
            )
        )

        //ID 100
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = true,
                biome = Biome.GRAY,
                resource = emptyList(),
                quest = BiomeSetQuest(4),
                id = 100
            )
        )

        // ID 101
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.GREEN,
                resource = emptyList(),
                quest = NightQuest(1),
                id = 101
            )
        )

        //ID 102
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.GRAY,
                resource = listOf(Resource.MINERAL),
                quest = NightQuest(1),
                id = 102
            )
        )

        //ID 103
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.GRAY,
                resource = listOf(Resource.ANIMAL),
                quest = ClueQuest(1),
                id = 103
            )
        )

        // ID 104
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.GRAY,
                resource = listOf(Resource.MINERAL),
                quest = ClueQuest(1),
                id = 104
            )
        )

        // ID 105
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.GRAY,
                resource = emptyList(),
                quest = ClueQuest(1),
                id = 105
            )
        )

        // ID 106
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.GRAY,
                resource = listOf(Resource.MINERAL),
                quest = ResourceQuest(listOf(Resource.MINERAL), 1),
                id = 106
            )
        )

        // ID 107
        deck.add(
            SanctuaryCard(
                isNight = false,
                hasClue = false,
                biome = Biome.GRAY,
                resource = listOf(Resource.ANIMAL),
                quest = ResourceQuest(listOf(Resource.ANIMAL), 1),
                id = 107
            )
        )

        // ID 108
        deck.add(
            SanctuaryCard(
                false,
                hasClue = false,
                biome = Biome.GRAY,
                resource = listOf(Resource.PLANT),
                quest = ResourceQuest(listOf(Resource.PLANT), 1),
                id = 108
            )
        )

        //ID 109
        deck.add(
            SanctuaryCard(
                true,
                hasClue = false,
                biome = Biome.RED,
                resource = emptyList(),
                quest = NoQuest(0),
                id = 109
            )
        )

        // ID 110
        deck.add(
            SanctuaryCard(
                true,
                hasClue = false,
                biome = Biome.GRAY,
                resource = listOf(Resource.MINERAL),
                quest = NoQuest(0),
                id = 110
            )
        )

        //ID 111
        deck.add(
            SanctuaryCard(
                true,
                hasClue = false,
                biome = Biome.GRAY,
                resource = listOf(Resource.ANIMAL),
                quest = NoQuest(0),
                id = 111
            )
        )

        //ID 112
        deck.add(
            SanctuaryCard(
                true,
                hasClue = false,
                biome = Biome.GRAY,
                resource = listOf(Resource.PLANT),
                quest = NoQuest(0),
                id = 112
            )
        )


        deck.shuffle()
        return deck
    }

    /**
     * creates a new region draw deck in a random order
     * */
    fun createRegionDrawDeck(): MutableList<RegionCard> {
        val deck = mutableListOf<RegionCard>()

        //ID 0
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = false,
                biome = Biome.RED,
                resource = listOf(Resource.MINERAL, Resource.ANIMAL),
                quest = null,
                duration = 1,
                questRequirement = emptyList(),
                id = 0
            )
        )
        // ID 1
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = false,
                biome = Biome.BLUE,
                resource = listOf(Resource.MINERAL, Resource.MINERAL),
                quest = null,
                duration = 2,
                questRequirement = emptyList(),
                id = 1
            )
        )
        // ID 2
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = false,
                biome = Biome.GREEN,
                resource = emptyList(),
                quest = NoQuest(4), // types=[]
                duration = 3,
                questRequirement = emptyList(),
                id = 2
            )
        )
        // ID 3
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = false,
                biome = Biome.RED,
                resource = listOf(Resource.MINERAL, Resource.PLANT),
                quest = null,
                duration = 4,
                questRequirement = emptyList(),
                id = 3
            )
        )
        // ID 4
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = false,
                biome = Biome.GREEN,
                resource = listOf(Resource.ANIMAL),
                quest = NoQuest(2), // types=[]
                duration = 5,
                questRequirement = emptyList(),
                id = 4
            )
        )
        // ID 5
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = true,
                biome = Biome.BLUE,
                resource = listOf(Resource.MINERAL),
                quest = null,
                duration = 6,
                questRequirement = emptyList(),
                id = 5
            )
        )
        // ID 6
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = false,
                biome = Biome.RED,
                resource = listOf(Resource.ANIMAL, Resource.PLANT),
                quest = null,
                duration = 7,
                questRequirement = emptyList(),
                id = 6
            )
        )
        // ID 7
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = true,
                biome = Biome.GREEN,
                resource = listOf(Resource.ANIMAL),
                quest = null,
                duration = 8,
                questRequirement = emptyList(),
                id = 7
            )
        )
        // ID 8
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = false,
                biome = Biome.BLUE,
                resource = emptyList(),
                quest = NoQuest(5), // types=[]
                duration = 9,
                questRequirement = emptyList(),
                id = 8
            )
        )
        // ID 9
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = false,
                biome = Biome.RED,
                resource = emptyList(),
                quest = NightQuest(3),
                duration = 10,
                questRequirement = emptyList(),
                id = 9
            )
        )
        // ID 10
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = false,
                biome = Biome.GREEN,
                resource = emptyList(),
                quest = ClueQuest(2),
                duration = 11,
                questRequirement = emptyList(),
                id = 10
            )
        )
        // ID 11
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = true,
                biome = Biome.YELLOW,
                resource = listOf(Resource.PLANT),
                quest = null,
                duration = 12,
                questRequirement = emptyList(),
                id = 11
            )
        )
        // ID 12
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = false,
                biome = Biome.BLUE,
                resource = emptyList(),
                quest = ResourceQuest(listOf(Resource.MINERAL), 2),
                duration = 13,
                questRequirement = emptyList(),
                id = 12
            )
        )
        // ID 13
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = false,
                biome = Biome.RED,
                resource = listOf(Resource.PLANT),
                quest = NightQuest(2),
                duration = 14,
                questRequirement = emptyList(),
                id = 13
            )
        )
        //ID 14
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = true,
                biome = Biome.GREEN,
                resource = emptyList(),
                quest = ResourceQuest(listOf(Resource.ANIMAL), 2),
                duration = 15,
                questRequirement = emptyList(),
                id = 14
            )
        )
        // ID 15
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = false,
                biome = Biome.RED,
                resource = listOf(Resource.ANIMAL),
                quest = ResourceQuest(listOf(Resource.ANIMAL), 2),
                duration = 16,
                questRequirement = emptyList(),
                id = 15
            )
        )
        //ID 16
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = false,
                biome = Biome.BLUE,
                resource = listOf(Resource.MINERAL),
                quest = ResourceQuest(listOf(Resource.MINERAL), 3),
                duration = 17,
                questRequirement = listOf(Resource.ANIMAL, Resource.ANIMAL),
                id = 16
            )
        )
        // ID 17
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = false,
                biome = Biome.GREEN,
                resource = listOf(Resource.ANIMAL),
                quest = BiomeSetQuest(10),
                duration = 18,
                questRequirement = emptyList(),
                id = 17
            )
        )
        // ID 18
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = false,
                biome = Biome.RED,
                resource = listOf(Resource.PLANT),
                quest = ResourceQuest(listOf(Resource.PLANT), 2),
                duration = 19,
                questRequirement = emptyList(),
                id = 18
            )
        )
        // ID 19
        deck.add(
            RegionCard(
                isNight = true,
                hasClue = true,
                biome = Biome.GREEN,
                resource = emptyList(),
                quest = NightQuest(2),
                duration = 20,
                questRequirement = listOf(Resource.MINERAL),
                id = 19
            )
        )
        // ID 20
        deck.add(
            RegionCard(
                isNight = true,
                hasClue = false,
                biome = Biome.BLUE,
                resource = emptyList(),
                quest = NoQuest(8),
                duration = 21,
                questRequirement = listOf(Resource.MINERAL, Resource.MINERAL),
                id = 20
            )
        )
        // ID 21
        deck.add(
            RegionCard(
                isNight = true,
                hasClue = true,
                biome = Biome.GREEN,
                resource = emptyList(),
                quest = ClueQuest(1),
                duration = 22,
                questRequirement = emptyList(),
                id = 21
            )
        )
        // ID 22
        deck.add(
            RegionCard(
                isNight = true,
                hasClue = false,
                biome = Biome.RED,
                resource = listOf(Resource.MINERAL, Resource.ANIMAL),
                quest = BiomeSetQuest(10),
                duration = 23,
                questRequirement = emptyList(),
                id = 22
            )
        )
        // ID 23
        deck.add(
            RegionCard(
                isNight = true,
                hasClue = false,
                biome = Biome.BLUE,
                resource = listOf(Resource.MINERAL),
                quest = NightQuest(2),
                duration = 24,
                questRequirement = listOf(Resource.ANIMAL),
                id = 23
            )
        )
        // ID 24
        deck.add(
            RegionCard(
                isNight = true,
                hasClue = false,
                biome = Biome.YELLOW,
                resource = emptyList(),
                quest = BiomeQuest(listOf(Biome.GREEN, Biome.YELLOW), 1),
                duration = 25,
                questRequirement = emptyList(),
                id = 24
            )
        )
        // ID 25
        deck.add(
            RegionCard(
                isNight = true,
                hasClue = false,
                biome = Biome.RED,
                resource = listOf(Resource.ANIMAL),
                quest = ResourceQuest(listOf(Resource.PLANT), 3),
                duration = 26,
                questRequirement = emptyList(),
                id = 25
            )
        )
        // ID 26
        deck.add(
            RegionCard(
                isNight = true,
                hasClue = false,
                biome = Biome.YELLOW,
                resource = emptyList(),
                quest = BiomeQuest(listOf(Biome.BLUE, Biome.YELLOW), 1),
                duration = 27,
                questRequirement = emptyList(),
                id = 26
            )
        )
        // ID 27
        deck.add(
            RegionCard(
                isNight = true,
                hasClue = false,
                biome = Biome.RED,
                resource = listOf(Resource.MINERAL),
                quest = ResourceQuest(listOf(Resource.ANIMAL), 3),
                duration = 28,
                questRequirement = emptyList(),
                id = 27
            )
        )
        //ID 28
        deck.add(
            RegionCard(
                isNight = true,
                hasClue = false,
                biome = Biome.YELLOW,
                resource = listOf(Resource.PLANT),
                quest = ResourceQuest(listOf(Resource.PLANT), 2),
                duration = 29,
                questRequirement = emptyList(),
                id = 28
            )
        )
        //ID 29
        deck.add(
            RegionCard(
                isNight = true,
                hasClue = false,
                biome = Biome.RED,
                resource = listOf(Resource.MINERAL),
                quest = ResourceQuest(listOf(Resource.MINERAL), 2),
                duration = 30,
                questRequirement = emptyList(),
                id = 29
            )
        )
        //ID 30
        deck.add(
            RegionCard(
                isNight = true,
                hasClue = false,
                biome = Biome.YELLOW,
                resource = emptyList(),
                quest = BiomeQuest(listOf(Biome.YELLOW, Biome.RED), 1),
                duration = 31,
                questRequirement = emptyList(),
                id = 30
            )
        )
        //ID 31
        deck.add(
            RegionCard(
                isNight = true,
                hasClue = false,
                biome = Biome.RED,
                resource = listOf(Resource.MINERAL, Resource.ANIMAL),
                quest = NoQuest(7),
                duration = 32,
                questRequirement = listOf(Resource.MINERAL, Resource.MINERAL, Resource.MINERAL),
                id = 31
            )
        )
        //ID 32
        deck.add(
            RegionCard(
                isNight = true,
                hasClue = true,
                biome = Biome.YELLOW,
                resource = emptyList(),
                quest = ResourceQuest(listOf(Resource.PLANT), 3),
                duration = 33,
                questRequirement = emptyList(),
                id = 32
            )
        )
        //ID 33
        deck.add(
            RegionCard(
                isNight = true,
                hasClue = false,
                biome = Biome.GREEN,
                resource = listOf(Resource.ANIMAL),
                quest = ResourceQuest(listOf(Resource.ANIMAL), 3),
                duration = 34,
                questRequirement = listOf(Resource.MINERAL, Resource.MINERAL),
                id = 33
            )
        )
        //ID 34
        deck.add(
            RegionCard(
                isNight = true,
                hasClue = false,
                biome = Biome.YELLOW,
                resource = listOf(Resource.ANIMAL),
                quest = BiomeSetQuest(10),
                duration = 35,
                questRequirement = emptyList(),
                id = 34
            )
        )
        //ID 35
        deck.add(
            RegionCard(
                isNight = true,
                hasClue = false,
                biome = Biome.RED,
                resource = emptyList(),
                quest = ResourceQuest(listOf(Resource.PLANT), 4),
                duration = 36,
                questRequirement = listOf(Resource.ANIMAL, Resource.ANIMAL),
                id = 35
            )
        )
        //ID 36
        deck.add(
            RegionCard(
                isNight = true,
                hasClue = false,
                biome = Biome.YELLOW,
                resource = emptyList(),
                quest = NightQuest(3),
                duration = 37,
                questRequirement = listOf(Resource.PLANT),
                id = 36
            )
        )
        //ID 37
        deck.add(
            RegionCard(
                isNight = true,
                hasClue = false,
                biome = Biome.GREEN,
                resource = listOf(Resource.MINERAL),
                quest = ClueQuest(3),
                duration = 38,
                questRequirement = listOf(Resource.ANIMAL, Resource.PLANT),
                id = 37
            )
        )
        //ID 38
        deck.add(
            RegionCard(
                isNight = true,
                hasClue = false,
                biome = Biome.RED,
                resource = listOf(Resource.MINERAL, Resource.PLANT),
                quest = NoQuest(9),
                duration = 39,
                questRequirement = listOf(Resource.ANIMAL, Resource.ANIMAL),
                id = 38
            )
        )
        //ID 39
        deck.add(
            RegionCard(
                isNight = true,
                hasClue = false,
                biome = Biome.BLUE,
                resource = emptyList(),
                quest = NightQuest(3),
                duration = 40,
                questRequirement = listOf(Resource.MINERAL, Resource.ANIMAL, Resource.PLANT),
                id = 39
            )
        )
        //ID 40
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = false,
                biome = Biome.GREEN,
                resource = listOf(Resource.PLANT),
                quest = NightQuest(4),
                duration = 41,
                questRequirement = listOf(Resource.MINERAL, Resource.MINERAL, Resource.ANIMAL),
                id = 40
            )
        )
        //ID 41
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = false,
                biome = Biome.YELLOW,
                resource = emptyList(),
                quest = BiomeQuest(listOf(Biome.GREEN, Biome.YELLOW), 2),
                duration = 42,
                questRequirement = listOf(Resource.MINERAL, Resource.ANIMAL),
                id = 41
            )
        )
        //ID 42
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = false,
                biome = Biome.BLUE,
                resource = listOf(Resource.MINERAL),
                quest = BiomeSetQuest(10),
                duration = 43,
                questRequirement = emptyList(),
                id = 42
            )
        )
        //ID 43
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = false,
                biome = Biome.YELLOW,
                resource = emptyList(),
                quest = BiomeQuest(listOf(Biome.BLUE, Biome.YELLOW), 2),
                duration = 44,
                questRequirement = listOf(Resource.MINERAL, Resource.PLANT),
                id = 43
            )
        )
        //ID 44
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = false,
                biome = Biome.GREEN,
                resource = listOf(Resource.MINERAL),
                quest = NoQuest(13),
                duration = 45,
                questRequirement = listOf(Resource.ANIMAL, Resource.ANIMAL, Resource.ANIMAL),
                id = 44
            )
        )
        //ID 45
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = true,
                biome = Biome.BLUE,
                resource = emptyList(),
                quest = NoQuest(10),
                duration = 46,
                questRequirement = listOf(Resource.MINERAL, Resource.MINERAL, Resource.ANIMAL),
                id = 45
            )
        )
        //ID 46
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = false,
                biome = Biome.YELLOW,
                resource = emptyList(),
                quest = BiomeQuest(listOf(Biome.YELLOW, Biome.RED), 2),
                duration = 47,
                questRequirement = listOf(Resource.ANIMAL, Resource.PLANT),
                id = 46
            )
        )
        // ID 47
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = false,
                biome = Biome.RED,
                resource = listOf(Resource.ANIMAL),
                quest = ResourceQuest(listOf(Resource.MINERAL), 3),
                duration = 48,
                questRequirement = emptyList(),
                id = 47
            )
        )
        //ID 48
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = true,
                biome = Biome.BLUE,
                resource = emptyList(),
                quest = NoQuest(12),
                duration = 49,
                questRequirement = listOf(Resource.MINERAL, Resource.MINERAL, Resource.PLANT),
                id = 48
            )
        )
        //ID 49
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = false,
                biome = Biome.YELLOW,
                resource = listOf(Resource.MINERAL),
                quest = BiomeQuest(listOf(Biome.GREEN), 4),
                duration = 50,
                questRequirement = listOf(Resource.PLANT, Resource.PLANT),
                id = 49
            )
        )
        //ID 50
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = false,
                biome = Biome.BLUE,
                resource = listOf(Resource.MINERAL),
                quest = NoQuest(14),
                duration = 51,
                questRequirement = listOf(
                    Resource.MINERAL, Resource.MINERAL, Resource.MINERAL, Resource.MINERAL
                ),
                id = 50
            )
        )
        //ID 51
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = false,
                biome = Biome.RED,
                resource = emptyList(),
                quest = ResourceQuest(listOf(Resource.ANIMAL), 4),
                duration = 52,
                questRequirement = listOf(
                    Resource.MINERAL, Resource.MINERAL, Resource.MINERAL
                ),
                id = 51
            )
        )
        //ID 52
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = false,
                biome = Biome.YELLOW,
                resource = listOf(Resource.ANIMAL),
                quest = BiomeQuest(listOf(Biome.RED), 4),
                duration = 53,
                questRequirement = listOf(Resource.PLANT, Resource.PLANT),
                id = 52
            )
        )
        //ID 53
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = false,
                biome = Biome.GREEN,
                resource = listOf(Resource.ANIMAL),
                quest = ClueQuest(4),
                duration = 54,
                questRequirement = listOf(Resource.PLANT, Resource.PLANT),
                id = 53
            )
        )
        //ID 54
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = true,
                biome = Biome.BLUE,
                resource = listOf(Resource.MINERAL),
                quest = ResourceQuest(listOf(Resource.MINERAL), 3),
                duration = 55,
                questRequirement = listOf(Resource.ANIMAL, Resource.PLANT, Resource.PLANT),
                id = 54
            )
        )
        //ID 55
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = false,
                biome = Biome.YELLOW,
                resource = listOf(Resource.PLANT),
                quest = BiomeQuest(listOf(Biome.BLUE), 4),
                duration = 56,
                questRequirement = listOf(Resource.MINERAL, Resource.ANIMAL, Resource.ANIMAL),
                id = 55
            )
        )
        //ID 56
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = false,
                biome = Biome.RED,
                resource = emptyList(),
                quest = ResourceQuest(listOf(Resource.MINERAL), 4),
                duration = 57,
                questRequirement = listOf(Resource.PLANT, Resource.PLANT, Resource.PLANT),
                id = 56
            )
        )
        //ID 57
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = true,
                biome = Biome.GREEN,
                resource = emptyList(),
                quest = ClueQuest(3),
                duration = 58,
                questRequirement = listOf(
                    Resource.ANIMAL, Resource.ANIMAL, Resource.ANIMAL
                ),
                id = 57
            )
        )
        //ID 58
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = true,
                biome = Biome.YELLOW,
                resource = emptyList(),
                quest = BiomeQuest(listOf(Biome.YELLOW, Biome.RED), 3),
                duration = 59,
                questRequirement = listOf(
                    Resource.MINERAL, Resource.ANIMAL, Resource.ANIMAL, Resource.ANIMAL
                ),
                id = 58
            )
        )
        //ID 59
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = true,
                biome = Biome.BLUE,
                resource = emptyList(),
                quest = NoQuest(16),
                duration = 60,
                questRequirement = listOf(
                    Resource.MINERAL, Resource.MINERAL, Resource.ANIMAL, Resource.ANIMAL
                ),
                id = 59
            )
        )
        //ID 60
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = false,
                biome = Biome.GREEN,
                resource = listOf(Resource.PLANT),
                quest = NoQuest(17),
                duration = 61,
                questRequirement = listOf(
                    Resource.ANIMAL, Resource.ANIMAL, Resource.ANIMAL, Resource.ANIMAL
                ),
                id = 60
            )
        )
        //ID 61
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = true,
                biome = Biome.YELLOW,
                resource = emptyList(),
                quest = BiomeQuest(listOf(Biome.BLUE, Biome.YELLOW), 3),
                duration = 62,
                questRequirement = listOf(Resource.PLANT, Resource.PLANT, Resource.PLANT),
                id = 61
            )
        )
        //ID 62
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = true,
                biome = Biome.GREEN,
                resource = emptyList(),
                quest = NoQuest(15),
                duration = 63,
                questRequirement = listOf(
                    Resource.ANIMAL, Resource.ANIMAL, Resource.PLANT
                ),
                id = 62
            )
        )
        //ID 63
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = true,
                biome = Biome.BLUE,
                resource = emptyList(),
                quest = NoQuest(18),
                duration = 64,
                questRequirement = listOf(
                    Resource.MINERAL, Resource.MINERAL, Resource.PLANT, Resource.PLANT
                ),
                id = 63
            )
        )
        //ID 64
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = true,
                biome = Biome.YELLOW,
                resource = emptyList(),
                quest = BiomeQuest(listOf(Biome.GREEN, Biome.YELLOW), 3),
                duration = 65,
                questRequirement = listOf(Resource.PLANT, Resource.PLANT, Resource.PLANT),
                id = 64
            )
        )
        //ID 65
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = false,
                biome = Biome.BLUE,
                resource = emptyList(),
                quest = NoQuest(20),
                duration = 66,
                questRequirement = listOf(
                    Resource.MINERAL, Resource.MINERAL, Resource.MINERAL, Resource.MINERAL
                ),
                id = 65
            )
        )
        //ID 66
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = true,
                biome = Biome.GREEN,
                resource = emptyList(),
                quest = NoQuest(19),
                duration = 67,
                questRequirement = listOf(
                    Resource.ANIMAL, Resource.ANIMAL, Resource.PLANT, Resource.PLANT
                ),
                id = 66
            )
        )
        //ID 67
        deck.add(
            RegionCard(
                isNight = false,
                hasClue = false,
                biome = Biome.BLUE,
                resource = emptyList(),
                quest = NoQuest(24),
                duration = 68,
                questRequirement = listOf(
                    Resource.MINERAL, Resource.MINERAL, Resource.MINERAL,
                    Resource.MINERAL, Resource.MINERAL
                ),
                id = 67
            )
        )
        deck.shuffle()
        return deck

    }

}