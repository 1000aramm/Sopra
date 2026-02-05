package gui

import edu.udo.cs.sopra.ntf.SelectedStartingHandMessage
import entity.FarawayGame
import entity.Player
import entity.PlayerType
import entity.RegionCard
import entity.SanctuaryCard
import gui.components.PlayerGamePane
import service.Refreshable
import service.RootService
import service.network.ConnectionState
import tools.aqua.bgw.animation.Animation
import tools.aqua.bgw.animation.DelayAnimation
import tools.aqua.bgw.animation.MovementAnimation
import tools.aqua.bgw.animation.SequentialAnimation
import tools.aqua.bgw.components.ComponentView
import tools.aqua.bgw.components.container.CardStack
import tools.aqua.bgw.components.container.LinearLayout
import tools.aqua.bgw.components.gamecomponentviews.CardView
import tools.aqua.bgw.components.layoutviews.Pane
import tools.aqua.bgw.components.uicomponents.Button
import tools.aqua.bgw.components.uicomponents.Label
import tools.aqua.bgw.components.uicomponents.Orientation
import tools.aqua.bgw.components.uicomponents.RadioButton
import tools.aqua.bgw.components.uicomponents.ToggleGroup
import tools.aqua.bgw.core.Alignment
import tools.aqua.bgw.core.BoardGameScene
import tools.aqua.bgw.core.Color
import tools.aqua.bgw.util.BidirectionalMap
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.visual.ColorVisual
import tools.aqua.bgw.visual.ImageVisual

/**
 * Main gameplay scene of the Faraway application.
 *
 * This scene represents the active game board during a running game.
 * It is responsible for displaying the current game state and allowing
 * players to interact with it by selecting and playing cards according
 * to the game rules.
 *
 * @param app The main [FarawayApplication] containing all other scenes.
 * @param root The main [RootService] containing all other services.
 * */
class GameScene(
    private val app: FarawayApplication,
    private val root: RootService
) : BoardGameScene(
    background = ImageVisual("background.png")
), Refreshable {

    /**
     * Pane that contains all Components that are not part of the players.
     */
    val boardPane = Pane<ComponentView>(
        posX = 1546,
        posY = 0,
        width = 374,
        height = 1080,
        visual = ImageVisual("panes/boardPane.png")
    )

    /**
     * Switch to [SaveMenuScene] when clicked
     */
    val save = Button(
        posX = 252,
        posY = 12,
        width = 110,
        height = 45
    ).apply {
        this.opacity = 0.0
        onMouseClicked = {
            app.saveMenuScene.fillSaveFilesArea()
            app.showMenuScene(app.saveMenuScene)
        }
    }

    /**
     * Calls [service.GameService.redo] when pressed
     */
    val redo = Button(
        posX = 132,
        posY = 12,
        width = 110,
        height = 45
    ).apply {
        this.opacity = 0.0
        onMouseClicked = {
            val game = checkNotNull(root.currentGame)
            if (game.redoStack.isNotEmpty()){
                root.gameService.redo()
            }
        }
    }

    /**
     * Calls [service.GameService.undo] when pressed
     */
    val undo = Button(
        posX = 12,
        posY = 12,
        width = 110,
        height = 45
    ).apply {
        this.opacity = 0.0
        onMouseClicked = {
            root.gameService.undo()
        }
    }

    // The simulation Speed for Animations and Bot waiting times?
    var simulationSpeed = 1.0

    // ToggleGroup so only one simulation speed is active at once.
    val simulationSpeedGroup = ToggleGroup()

    // Normal speed.
    val slowSpeed = RadioButton(
        posX = 62,
        posY = 148,
        width = 10,
        height = 10,
        alignment = Alignment.TOP_LEFT,
        toggleGroup = simulationSpeedGroup,
    ).apply {
        onSelected = {
            simulationSpeed = 1.0
        }
    }

    // Faster.
    val normalSpeed = RadioButton(
        posX = 184,
        posY = 148,
        width = 10,
        height = 10,
        alignment = Alignment.TOP_LEFT,
        toggleGroup = simulationSpeedGroup,
    ).apply {
        onSelected = {
            simulationSpeed = 1.5
        }
    }

    // Fastest.
    val fastSpeed = RadioButton(
        posX = 304,
        posY = 148,
        width = 10,
        height = 10,
        alignment = Alignment.TOP_LEFT,
        toggleGroup = simulationSpeedGroup,
    ).apply {
        onSelected = {
            simulationSpeed = 2.0
        }
    }

    /**
     * Holds all sanctuary cards from the draw pile.
     * Calls ... when clicked
     */
    val sanctuaryCardStack = CardStack<CardView>(
        posX = 221,
        posY = 250,
        width = 72,
        height = 120,
        alignment = Alignment.CENTER,
    ).apply {
        onMouseClicked = {
            app.showGameScene(app.sanctuaryDrawDeckScene)
        }
    }

    /**
     * Holds all region cards from the draw pile.
     * Calls ... when clicked.
     */
    val regionCardStack = CardStack<CardView>(
        posX = 57,
        posY = 250,
        width = 120,
        height = 120,
        alignment = Alignment.CENTER,
    ).apply {
        onMouseClicked = {
            app.showGameScene(app.regionDrawDeckScene)
        }
    }

    /**
     * Used for the region cards that can be drawn each round.
     * Adds [ComponentView.onMouseClicked] listener to all cards added to this [LinearLayout].
     */
    val regionsOne = LinearLayout<CardView>(
        posX = 57,
        posY = 450,
        width = 120,
        height = 500,
        spacing = 10,
        orientation = Orientation.VERTICAL,
        alignment = Alignment.TOP_LEFT
    ).apply {
        onAdd = {
            this.apply {
                onMouseClicked = {
                    root.playerService.drawRegion(regionCardMap.backward(this))
                }
                this.isDisabled = true
            }
        }
    }

    /**
     * Used for the region cards that can be drawn each round.
     * Adds [ComponentView.onMouseClicked] listener to all cards added to this [LinearLayout].
     */
    val regionsTwo = LinearLayout<CardView>(
        posX = 197,
        posY = 450,
        width = 120,
        height = 500,
        spacing = 10,
        orientation = Orientation.VERTICAL,
        alignment = Alignment.TOP_LEFT
    ).apply {
        onAdd = {
            this.apply {
                onMouseClicked = {
                    root.playerService.drawRegion(regionCardMap.backward(this))
                }
                this.isDisabled = true
            }
        }
    }

    val drawField = listOf(regionsOne, regionsTwo)

    //-----------------------------------------------------------------------------------------------------------

    /**
     * Used for the drawn sanctuaries to choose from
     */
    val drawnSanctuaries = LinearLayout<CardView>(
        posX = 273,
        posY = 0,
        width = 1000,
        height = 120,
        spacing = 10,
        visual = ColorVisual(color = Color(0x565656)),
        alignment = Alignment.CENTER
    ).apply {
        onAdd = {
            this.apply {
                onMouseClicked = {
                    root.playerService.selectSanctuary(sanctuaryCardMap.backward(this))
                }
            }
        }
    }

    //-----------------------------------------Used for advanced mode---------------------------------------------

    val selectionField = Pane<ComponentView>(
        posX = 300,
        posY = 440,
        width = 1000,
        height = 240,
        visual = ColorVisual(
            color = Color(0xB4B4B4)
        )
    )

    val selectCardsLabel = Label(
        posX = 0,
        posY = 0,
        width = 1000,
        height = 60,
        text = "Select your starting cards",
        font = Font(
            size = 30,
        ),
        visual = ColorVisual(
            color = Color(0xFFFFFF)
        )
    )

    //Chosen cards from startingCardsLayout get added to this list
    private val selectedCards = mutableListOf<CardView>()

    /**
     * Displays the five starting cards to choose from.
     * Adds [ComponentView.onMouseClicked] listener to all cards added to this [LinearLayout].
     * Enables [confirmSelection] when three cards are selected.
     */
    val startingCardsLayout = LinearLayout<CardView>(
        posX = 75,
        posY = 90,
        width = 700,
        height = 120,
        spacing = 25
    ).apply {
        onAdd = {
            this.apply {
                onMouseClicked = {
                    if (selectedCards.contains(this)) {
                        selectedCards.remove(this)
                        this.scale = 1.0
                        confirmSelection.isDisabled = true
                    } else if (selectedCards.size < 3) {
                        selectedCards.add(this)
                        this.scale = 1.2
                        if (selectedCards.size == 3) {
                            confirmSelection.isDisabled = false
                        }
                    }
                }
            }
        }
    }

    // This list is used as a parameter for PlayerService.selectStartingHand()
    private val allSelectedCards: MutableList<Pair<Player, List<RegionCard>>> = mutableListOf()
    private val startingCardsMap: BidirectionalMap<RegionCard, CardView> = BidirectionalMap()

    /**
     * Calls [addSelectedStartingCards] with the three chosen cards as a parameter.
     * Is only enabled if exactly three cards are selected.
     */
    val confirmSelection = Button(
        posX = 850,
        posY = 130,
        width = 120,
        height = 40,
        text = "Confirm",
        font = Font(color = Color.WHITE),
        visual = ColorVisual(
            color = Color(0x234424)
        )
    ).apply {
        onMouseClicked = {
            val cardViewToRegionCard = selectedCards.map { startingCardsMap.backward(it) }

            if (root.gameService.isNetworkGame()) {
                addOwnCards(cardViewToRegionCard)
            } else {
                addSelectedStartingCards(cardViewToRegionCard)
            }

            this.isDisabled = true
        }
    }

    //--------------------------------Additional vars and vals---------------------------------------------------

    //Used to map a card to the desired CardView
    val regionCardMap: BidirectionalMap<RegionCard, CardView> = BidirectionalMap()
    val sanctuaryCardMap: BidirectionalMap<SanctuaryCard, CardView> = BidirectionalMap()

    //List of PlayerGamePanes used to represent each player's play area
    val playerList = mutableListOf<PlayerGamePane>()

    var activePlayer = 0

    //If playPhase is true, players are currently selecting regionCards play
    var playPhase = true

    init {
        addComponents(boardPane, selectionField, drawnSanctuaries)

        boardPane.addAll(
            save,
            redo,
            undo,
            slowSpeed,
            normalSpeed,
            fastSpeed,
            sanctuaryCardStack,
            regionCardStack,
            regionsOne,
            regionsTwo
        )
        selectionField.addAll(startingCardsLayout, selectCardsLabel, confirmSelection)
        selectionField.isVisible = false
        drawnSanctuaries.isVisible = false
        slowSpeed.isSelected = true
    }


    /**
     * Enables the [selectionField] and initiates the selection of starting cards
     */
    override fun refreshSelectStartingCards() {
        val game = checkNotNull(root.currentGame)
        val regionCardImageLoader = RegionCardLoader()

        allSelectedCards.clear()
        startingCardsMap.clear()

        initializeRegionDeck(game, regionCardImageLoader, startingCardsMap)

        selectionField.isVisible = true
        confirmSelection.isDisabled = true

        if (root.gameService.isNetworkGame()) {
            root.networkService.updateConnectionState(
                ConnectionState.SELECT_ADVANCED_MODE_CARDS
            )

            for (player in game.players) {
                allSelectedCards.add(Pair(player, listOf()))
            }

            val localPlayer = checkNotNull(game.players.find { it.playerType != PlayerType.NETWORK })

            //First remove all cards on top that are for network players
            repeat(5 * game.players.indexOf(localPlayer)) {
                regionCardStack.pop()
            }
            //Then add the five cards for the local player to the selection field
            repeat(5) {
                startingCardsLayout.add(regionCardStack.pop())
            }
            if (localPlayer.playerType == PlayerType.SIMPLE_BOT
                || localPlayer.playerType == PlayerType.COMPLEX_BOT
            ) {
                val botCards = startingCardsLayout.components.map { startingCardsMap.backward(it) }
                lock()
                playAnimation(DelayAnimation(duration = 2000 / simulationSpeed.toInt()).apply {
                    onFinished = {
                        root.botService.selectStartingHand(localPlayer, botCards)
                        unlock()
                    }
                })
            }
        } else {
            // deals the first set of cards
            dealStartingCards()
        }
    }

    /**
     * Adds the three selected card to [allSelectedCards] for future use.
     * Calls [dealStartingCards] with the active players cards.
     * Calls [service.PlayerService.selectStartingHand] if all players have chosen their cards.
     *
     * @param cards The three chosen cards.
     * @param activePlayer the index of the active player
     */
    private fun addSelectedStartingCards(cards: List<RegionCard>) {
        val game = checkNotNull(root.currentGame)
        require(cards.size == 3) { "You have to select three cards" }

        allSelectedCards.add(Pair(game.players[activePlayer], cards))

        if (activePlayer >= game.players.size - 1) {
            root.playerService.selectStartingHand(allSelectedCards)
            startingCardsLayout.clear()
            selectionField.isVisible = false
            startingCardsMap.clear()
            activePlayer = 0
        } else {
            activePlayer += 1
            dealStartingCards()

        }
    }

    /**
     * Shows the five cards to choose from.
     * Calls the needed Bot function if the active player is a bot.
     */
    private fun dealStartingCards() {
        val game = checkNotNull(root.currentGame)
        selectedCards.clear()
        startingCardsLayout.clear()

        repeat(5) {
            // Calculates which cards from the list are for the active player to choose from
            startingCardsLayout.add(regionCardStack.pop())
        }
        if (game.players[activePlayer].playerType == PlayerType.SIMPLE_BOT
            || game.players[activePlayer].playerType == PlayerType.COMPLEX_BOT
        ) {
            selectCardsLabel.text = " Waiting for ${game.players[activePlayer].name} to select cards"
            confirmSelection.visual = ColorVisual.GRAY
            val botCards = startingCardsLayout.components.map { startingCardsMap.backward(it) }
            lock()
            playAnimation(DelayAnimation(duration = 2000 / simulationSpeed.toInt()).apply {
                onFinished = {
                    root.botService.selectStartingHand(game.players[activePlayer], botCards)
                    unlock()
                }
            })
        } else {
            selectCardsLabel.text = "${game.players[activePlayer].name}, please select your three starting cards"
            confirmSelection.visual = ColorVisual(color = Color(0x234424))
        }
    }

    override fun refreshBotStartingHand(startingCards: List<RegionCard>) {
        if (root.gameService.isNetworkGame()) {
            addOwnCards(startingCards)
        } else {
            addSelectedStartingCards(startingCards)
        }
    }

    override fun refreshSelectedStartingHandMessageReceived(
        selectedStartingHandMessage: SelectedStartingHandMessage,
        sender: String
    ) {
        val game = checkNotNull(root.currentGame)
        val networkCards = checkNotNull(allSelectedCards.find { it.first.name == sender }) {
            "No player found with the name $sender"
        }
        val index = allSelectedCards.indexOf(networkCards)
        val regionCards = selectedStartingHandMessage.selectedCards.mapNotNull {
            game.regionDrawDeck.find { regionCard -> regionCard.id == it }
        }
        allSelectedCards[index] = Pair(networkCards.first, regionCards)

        if (allSelectedCards.all { it.second.isNotEmpty() }) {
            root.playerService.selectStartingHand(allSelectedCards)
            selectionField.isVisible = false
        }
    }

    private fun addOwnCards(selectedCards: List<RegionCard>) {
        val game = checkNotNull(root.currentGame)

        val localPlayer = checkNotNull(game.players.find { it.playerType != PlayerType.NETWORK })
        allSelectedCards[game.players.indexOf(localPlayer)] = Pair(
            localPlayer,
            selectedCards
        )
        root.networkService.sendSelectedStartingHandMessage(selectedCards)
        if (allSelectedCards.all { it.second.isNotEmpty() }) {
            root.playerService.selectStartingHand(allSelectedCards)
            selectionField.isVisible = false
        }
    }

    /**
     * Resets all components in case of a previous game.
     * Initializes all needed components.
     */
    override fun refreshAfterStartGame() {
        val game = checkNotNull(root.currentGame)
        val regionCardImageLoader = RegionCardLoader()
        val sanctuaryCardImageLoader = SanctuaryCardLoader()

        regionCardMap.clear()
        sanctuaryCardMap.clear()

        initializePlayerPanes(game)
        initializeRegionDeck(game, regionCardImageLoader, regionCardMap)
        initializeSanctuaryDeck(game, sanctuaryCardImageLoader)
        for (player in game.players) {
            initializeHandCards(player, playerList[game.players.indexOf(player)], regionCardImageLoader)
        }
        initializeSelectionField(game, regionCardImageLoader)
        removeComponents(drawnSanctuaries)
        addComponents(drawnSanctuaries)

        activePlayer = 0

        playPhase = true

        if (root.gameService.isNetworkGame()) {
            save.isDisabled = true
            undo.isDisabled = true
            redo.isDisabled = true
        }

        determinePlayRegion()
    }

    /**
     * Adds a [PlayerGamePane] for each player.
     */
    private fun initializePlayerPanes(game: FarawayGame) {
        playerList.clear()
        for (player in game.players) {
            playerList.add(
                PlayerGamePane(
                    this,
                    root,
                    player,
                    0,
                    5 + game.players.indexOf(player) * 180
                )
            )
            addComponents(playerList.last())
        }
    }

    /**
     * Creates a [CardView] object for each card in the [entity.FarawayGame.regionDrawDeck].
     * Adds said [CardView] to [regionCardStack]
     */
    private fun initializeRegionDeck(
        game: FarawayGame,
        regionCardImageLoader: RegionCardLoader,
        cardMap: BidirectionalMap<RegionCard, CardView>
    ) {
        regionCardStack.clear()

        game.regionDrawDeck.forEach { region ->
            val cardView = CardView(
                width = 120,
                height = 120,
                front = regionCardImageLoader.getImageByRegionCard(region),
                back = regionCardImageLoader.getBackImage()
            ).apply { showFront() }
            regionCardStack.add(cardView)
            cardMap.add(region to cardView)
        }
    }

    /**
     * Creates a [CardView] object for each card in the [entity.FarawayGame.sanctuaryDrawDeck].
     * Adds said [CardView] to [sanctuaryCardStack]
     */
    private fun initializeSanctuaryDeck(
        game: FarawayGame,
        sanctuaryCardImageLoader: SanctuaryCardLoader
    ) {
        sanctuaryCardStack.clear()

        game.sanctuaryDrawDeck.forEach { sanctuary ->
            val cardView = CardView(
                width = 70,
                height = 120,
                front = sanctuaryCardImageLoader.getImageBySanctuaryCard(sanctuary),
                back = sanctuaryCardImageLoader.getBackImageVisual()
            ).apply { showFront() }
            sanctuaryCardStack.add(cardView)
            sanctuaryCardMap.add(sanctuary to cardView)
        }
    }

    /**
     * Creates a [CardView] object for each card in the players [PlayerGamePane].
     * Adds said [CardView] to [PlayerGamePane.handCards].
     */
    private fun initializeHandCards(
        player: Player,
        playerPane: PlayerGamePane,
        regionCardImageLoader: RegionCardLoader
    ) {
        player.hand.forEach { region ->
            val cardView = CardView(
                width = 120,
                height = 120,
                front = regionCardImageLoader.getImageByRegionCard(region),
                back = regionCardImageLoader.getBackImage()
            ).apply { showFront() }
            playerPane.handCards.add(cardView)
            regionCardMap.add(region to cardView)
        }
    }

    /**
     * Creates a [CardView] object for each card in the [entity.FarawayGame.selectionField].
     * Adds said [CardView] to [regionCardStack] and calls [fillSelectionField] after.
     */
    private fun initializeSelectionField(
        game: FarawayGame,
        regionCardImageLoader: RegionCardLoader
    ) {
        game.selectionField.forEach { region ->
            val cardView = CardView(
                width = 120,
                height = 120,
                front = regionCardImageLoader.getImageByRegionCard(region),
                back = regionCardImageLoader.getBackImage()
            ).apply { showFront() }
            regionCardStack.add(cardView)
            regionCardMap.add(region to cardView)
        }
        fillSelectionField()
    }

    /**
     * Controls the game.
     * Sets the active player as well as the current phase.
     * Calls the needed Bot function if the active player is a bot.
     */
    override fun refreshAfterNextPlayer() {
        val game = checkNotNull(root.currentGame)

        activePlayer++
        if (activePlayer >= playerList.size) {
            activePlayer = 0
            playPhase = !playPhase
            if (playPhase) {
                if (game.players.first().playedRegions.size < 7) {
                    //fill the selection field after every player has drawn, and it is not the last round
                    fillSelectionField()
                } else {
                    drawField.forEach { it.clear() }
                }
                playerList.forEach {
                    it.hasSelected.isVisible = true
                    it.hasSelected.visual = ColorVisual(color = Color(0xBF566C))
                }
                root.gameService.checkEndGame()
            }
        }

        enableNeededListeners()

        if (playPhase) {
            if (activePlayer > 0) {
                playerList[activePlayer - 1].handCards.forEach { it.isDisabled = true }
            }
            determinePlayRegion()
        } else {
            if (game.players.first().playerType == PlayerType.NETWORK) {
                root.networkService.updateConnectionState(
                    ConnectionState.PLAYING_WAITING_FOR_OPPONENT_PHASE_TWO
                )
            } else {
                root.networkService.updateConnectionState(
                    ConnectionState.PLAYING_PHASE_TWO
                )
            }
            if (activePlayer == 0) {
                playAnimation(
                    DelayAnimation(
                        duration = (1000 * game.players.size / simulationSpeed).toInt(),
                    ).apply {
                        onFinished = { root.playerService.canSelectSanctuary() }
                    }
                )
            } else {
                root.playerService.canSelectSanctuary()
            }

        }
    }

    private fun determinePlayRegion() {
        val game = checkNotNull(root.currentGame)

        when (game.players.first().playerType) {
            PlayerType.LOCAL -> {
                root.networkService.updateConnectionState(
                    ConnectionState.PLAYING_SELECT_REGION_CARD
                )
                //the active player can choose one of his hand cards
                playerList[activePlayer].handCards.forEach { it.isDisabled = false }
            }

            PlayerType.NETWORK -> {
                root.networkService.updateConnectionState(
                    ConnectionState.PLAYING_WAITING_FOR_OPPONENT_REGION_CARD
                )
            }

            else -> { //Current player is a bot
                root.networkService.updateConnectionState(
                    ConnectionState.PLAYING_SELECT_REGION_CARD
                )
                lock()
                playAnimation(DelayAnimation(duration = 750 / simulationSpeed.toInt()).apply {
                    onFinished = {
                        playerList[activePlayer].hasSelected.visual = ColorVisual(color = Color(0x3DA03E))
                        root.botService.playRegion(game.players.first())
                        unlock()
                    }
                })

            }
        }
    }

    /**
     * Fills the selectionField with new [CardView].
     * alternates between both [LinearLayout].
     */
    private fun fillSelectionField() {
        val game = checkNotNull(root.currentGame)


        //removes the remaining card from the selectionField
        drawField.forEach { it.clear() }
        for (i in 0..game.players.size) {
            if (i % 2 == 0) {
                regionsOne.add(regionCardStack.pop())
            } else {
                regionsTwo.add(regionCardStack.pop())
            }
        }
    }

    /**
     * If all players have chosen their cards they get added to each player's [PlayerGamePane.playedRegions].
     * Always disables the [PlayerGamePane.handCards] so they cant choose another card.
     */
    override fun refreshPlayRegion() {
        val game = checkNotNull(root.currentGame)

        val animationListPanes = mutableListOf<Animation>()

        game.players.forEach { player ->
            val playedCard = player.playedRegions.last()
            val cardView = regionCardMap.forward(playedCard)

            val playerPane = checkNotNull(playerList.find { it.player == player })

            cardView.removeFromParent()
            playerPane.playedRegions.add(cardView)

            playerPane.handCards.forEach { it.isDisabled = true }

            playerList.sortBy { it.player.playedRegions.last().duration }
            playerPane.hasSelected.isVisible = false
            animationListPanes.add(
                MovementAnimation(
                    componentView = playerPane,
                    fromY = playerPane.actualPosY,
                    toY = 5 + playerList.indexOf(playerPane) * 180,
                    duration = (1000 / simulationSpeed).toInt()
                ).apply {
                    onFinished = {
                        playerPane.posY = (5 + playerList.indexOf(playerPane) * 180).toDouble()
                    }
                }
            )
        }
        playAnimation(SequentialAnimation(animationListPanes))
    }

    override fun refreshPlayRegionMessageReceived(sender: String) {
        val pane = checkNotNull(playerList.find { it.player.name == sender })
        pane.hasSelected.visual = ColorVisual(color = Color(0x3DA03E))
    }

    /**
     * Moves [drawnSanctuaries] beneath the [PlayerGamePane].
     * Fills [drawnSanctuaries] with the drawn [SanctuaryCard] as [CardView].
     * Calls the needed Bot function if the active player is a bot.
     */
    override fun refreshSelectSanctuary(sanctuaries: List<SanctuaryCard>) {
        val game = checkNotNull(root.currentGame)

        if (sanctuaries.isEmpty()) {
            enableDrawing()
        } else {
            if (activePlayer < playerList.size - 1) {
                drawnSanctuaries.posY = playerList[activePlayer].posY + playerList[activePlayer].height
            } else {
                // Move drawnSanctuaries above the last players PlayerGamePane
                drawnSanctuaries.posY = playerList[activePlayer].posY - drawnSanctuaries.height
            }
            drawnSanctuaries.visual = playerList[activePlayer].visual
            drawnSanctuaries.isVisible = true

            //Move the cardView's from the drawDeck to drawnSanctuaries
            sanctuaries.forEach { sanctuary ->
                val sanctuaryCardView = sanctuaryCardMap.forward(sanctuary)
                sanctuaryCardView.removeFromParent()
                drawnSanctuaries.add(sanctuaryCardView)
            }
            if (game.players.first().playerType != PlayerType.LOCAL) {
                drawnSanctuaries.forEach { it.isDisabled = true }

                if (game.players.first().playerType == PlayerType.SIMPLE_BOT
                    || game.players.first().playerType == PlayerType.COMPLEX_BOT
                ) {
                    lock()
                    playAnimation(DelayAnimation(duration = 2000 / simulationSpeed.toInt()).apply {
                        onFinished = {
                            root.botService.selectSanctuary(game.players.first(), sanctuaries)
                            unlock()
                        }
                    })
                }
            } else {
                drawnSanctuaries.forEach { it.isDisabled = false }
            }
        }
    }

    /**
     * Adds the chosen sanctuary to the [PlayerGamePane.sanctuaryCards] of the active player.
     * Puts the remaining sanctuaries beneath the [sanctuaryCardStack].
     * Calls the needed Bot function if the active player is a bot.
     */
    override fun refreshPlaySanctuary(sanctuary: SanctuaryCard) {
        val cardView = sanctuaryCardMap.forward(sanctuary)
        cardView.removeFromParent()
        playerList[activePlayer].sanctuaryCards.add(cardView)
        drawnSanctuaries.toList().forEach { sanctuaryCardView ->
            sanctuaryCardView.removeFromParent()
            sanctuaryCardStack.add(sanctuaryCardView)
            sanctuaryCardView.toBack()
        }
        drawnSanctuaries.isVisible = false

        enableDrawing()
    }

    private fun enableDrawing() {
        val game = checkNotNull(root.currentGame)

        if (playerList[activePlayer].playedRegions.numberOfComponents() < 8) {
            if (game.players.first().playerType == PlayerType.LOCAL) {
                drawField.forEach { layout ->
                    layout.components.forEach {
                        it.isDisabled = false
                    }
                }
            }

            if (game.players.first().playerType == PlayerType.SIMPLE_BOT
                || game.players.first().playerType == PlayerType.COMPLEX_BOT
            ) {
                lock()
                playAnimation(DelayAnimation(duration = 2000 / simulationSpeed.toInt()).apply {
                    onFinished = {
                        root.botService.drawRegion(game.players.first())
                        unlock()
                    }
                })

            }
        } else {
            root.gameService.nextPlayer()
        }
    }

    /**
     * Adds the drawn card to the [PlayerGamePane.handCards] of the active player.
     * Disables the selectionField.
     */
    override fun refreshDrawRegion() {
        val game = checkNotNull(root.currentGame)

        val drawnCard = game.players.first().hand.last()
        val drawnCardView = regionCardMap.forward(drawnCard)

        drawnCardView.removeFromParent()
        playerList[activePlayer].handCards.add(drawnCardView)

        drawField.forEach { layout ->
            layout.components.forEach { it.isDisabled = true }
        }
    }

    /**
     * resets all content in gameScene
     */
    private fun resetScene(){
        regionCardStack.clear()
        regionCardMap.clear()
        sanctuaryCardStack.clear()
        sanctuaryCardMap.clear()
        regionsOne.clear()
        regionsTwo.clear()
        drawnSanctuaries.clear()

        for (pane in playerList) {
            removeComponents(pane)
        }
        playerList.clear()
    }

    /**
     * inits both drawDecks and the selectionField
     */
    private fun initDrawDecksAndSelectionField(){
        val game = checkNotNull(root.currentGame)
        val regionCardImageLoader = RegionCardLoader()
        val sanctuaryCardImageLoader = SanctuaryCardLoader()

        initializeRegionDeck(game, regionCardImageLoader, regionCardMap)
        initializeSanctuaryDeck(game, sanctuaryCardImageLoader)
        game.selectionField.forEach { region ->
            val cardView = CardView(
                width = 120,
                height = 120,
                front = regionCardImageLoader.getImageByRegionCard(region),
                back = regionCardImageLoader.getBackImage()
            )
            cardView.showFront()
            if (game.selectionField.indexOf(region) % 2 == 0) {
                regionsOne.add(cardView)
            } else {
                regionsTwo.add(cardView)
            }
            regionCardMap.add(region to cardView)
        }
    }

    /**
     * inits the scene
     */
    private fun initScene(){
        val game = checkNotNull(root.currentGame)
        val regionCardImageLoader = RegionCardLoader()
        val sanctuaryCardImageLoader = SanctuaryCardLoader()

        initDrawDecksAndSelectionField()

        val unsortedPlayers = mutableListOf<Player>()
        unsortedPlayers.addAll(game.players)
        if (unsortedPlayers.first().playedRegions.isEmpty()) {
            repeat(unsortedPlayers.count { it.selectedCard != null }) {
                unsortedPlayers.add(0, unsortedPlayers.removeLast())
            }
        } else {
            unsortedPlayers.sortBy { it.playedRegions.last().id }
        }
        for (player in unsortedPlayers) {
            playerList.add(
                PlayerGamePane(
                    this,
                    root,
                    player,
                    0,
                    5 + unsortedPlayers.indexOf(player) * 180
                )
            )
            addComponents(playerList.last())
        }

        for (player in unsortedPlayers) {
            initializeHandCards(player, playerList[unsortedPlayers.indexOf(player)], regionCardImageLoader)
            player.playedRegions.forEach { region ->
                val cardView = CardView(
                    width = 120,
                    height = 120,
                    front = regionCardImageLoader.getImageByRegionCard(region),
                    back = regionCardImageLoader.getBackImage()
                )
                cardView.showFront()
                playerList[unsortedPlayers.indexOf(player)].playedRegions.add(cardView)
                regionCardMap.add(region to cardView)
            }
            player.playedSanctuaries.forEach { sanctuary ->
                val cardView = CardView(
                    width = 70,
                    height = 120,
                    front = sanctuaryCardImageLoader.getImageBySanctuaryCard(sanctuary),
                    back = sanctuaryCardImageLoader.getBackImageVisual()
                )
                playerList[unsortedPlayers.indexOf(player)].sanctuaryCards.add(cardView)
                sanctuaryCardMap.add(sanctuary to cardView)
                cardView.showFront()
            }
            removeComponents(drawnSanctuaries)
            addComponents(drawnSanctuaries)
        }
    }

    /**
     * Refresh used for load() undo() and redo().
     *
     * Clears all Containers with [ComponentView] and initializes them new to represent the new state.
     * Determines which move is to be made next.
     */
    override fun refreshGameState() {
        val game = checkNotNull(root.currentGame)

        resetScene()
        initScene()

        //select sanctuary phase
        if (game.players.first().hand.size == 2) {
            playPhase = false
            //counts how many players have drawn a card yet
            activePlayer = game.players.count { it.hand.size == 3 }
            root.playerService.canSelectSanctuary()
        } else { // play region phase

            drawnSanctuaries.isVisible = false

            playPhase = true
            //counts how many players have selected a card yet
            activePlayer = game.players.count { it.selectedCard != null }
            playerList.forEach {
                it.hasSelected.isVisible = true
                if (it.player.selectedCard != null) {
                    it.hasSelected.visual = ColorVisual(
                        color = Color(0x3DA03E)
                    )
                } else {
                    it.hasSelected.visual = ColorVisual(
                        color = Color(0xBF566C)
                    )
                }
            }

            if (game.players.first().playerType == PlayerType.SIMPLE_BOT
                || game.players.first().playerType == PlayerType.COMPLEX_BOT
            ) {
                root.botService.playRegion(game.players.first())
            } else {
                playerList[activePlayer].handCards.forEach { it.isDisabled = false }
            }
        }
    }

    private fun enableNeededListeners() {
        val game = checkNotNull(root.currentGame)

        if (game.players.first().playerType == PlayerType.LOCAL) {
            regionCardStack.isDisabled = false
            sanctuaryCardStack.isDisabled = false
        } else {
            regionCardStack.isDisabled = true
            sanctuaryCardStack.isDisabled = true
        }
    }
}