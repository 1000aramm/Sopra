package service.network

import edu.udo.cs.sopra.ntf.InitMessage
import edu.udo.cs.sopra.ntf.PhaseTwoMessage
import edu.udo.cs.sopra.ntf.SelectedRegionCardMessage
import edu.udo.cs.sopra.ntf.SelectedStartingHandMessage
import entity.Player
import entity.RegionCard
import entity.SanctuaryCard
import service.AbstractRefreshingService
import service.GameSetupService
import service.RootService

/**
 * The [NetworkService] is used to implement all the logic in regard to sending and receiving messages in multiplayer
 *                      instances of Faraway.
 * It is the connecting piece between [FarawayNetworkClient] and the entity and service layer
 *
 * @param rootService The [RootService] enables access to the entity and service layer
 * @property client the [FarawayNetworkClient] that handles and receives all messages from and to the server
 */


class NetworkService(private val rootService: RootService) : AbstractRefreshingService() {



    // nullable for offline games
    var client: FarawayNetworkClient? = null
        private set

    // current ConnectionState, if in a multiplayer game
    var connectionState : ConnectionState = ConnectionState.DISCONNECTED
        private set

    // setupService instance for deck creation
    val gameSetupService = GameSetupService(rootService)

    // regionDrawDeck for ID comparison
    val comparisonRegionDrawDeck = gameSetupService.createRegionDrawDeck()

    // sanctuaryDrawDeck for ID comparison
    val comparisonSanctuaryDrawDeck = gameSetupService.createSanctuaryDrawDeck()

    /**
     * Connects to the server and creates a new game session
     * @param secret Server secret needed to join a session with the same secret, for the SoPra it is 'SoFarAway'
     * @param hostName Name of the host player/client, in this case "Gruppe 3"
     * @param sessionID ID of the proposed session, it is optional and can be left as null
     * @throws IllegalStateException if connection to server failed or client couldn't be initialised
     */
    fun hostGame(secret: String, hostName: String, sessionID: String?) {
        // for the SoPra the secret is 'SoFarAway'
        val success = connect(secret, hostName)

        check(success) { "couldn't connect to Server" }

        updateConnectionState(ConnectionState.CONNECTED)

        check(client != null) { "client has not been initialised" }
        if (sessionID.isNullOrBlank()) {
            client?.createGame(GAME_ID, "Game has been created by Gruppe 3")
        } else {
            client?.createGame(GAME_ID, sessionID, "Game has been created by Gruppe 3")
        }
        updateConnectionState(ConnectionState.WAITING_FOR_HOST_CONFIRMATION)

    }

    /**
     * Connects to the server and joins a new game session
     * @param secret Server secret needed to join a session with the same secret
     * @param name the name the player/client will have
     * @param sessionID the ID needed to join the desired game session
     * @throws IllegalStateException if connection to server couldn't get established
     */
    fun joinGame(secret: String, name: String, sessionID: String) {
        val success = connect(secret, name)

        check(success) { "couldn't connect to Server" }

        updateConnectionState(ConnectionState.CONNECTED)

        client?.joinGame(sessionID, "Gruppe 3 has joined the Game")

        updateConnectionState(ConnectionState.WAITING_FOR_JOIN_CONFIRMATION)
    }

    /**
     * Connects [FarawayNetworkClient] to the server
     * @param secret Server secret needed to join a session with the same secret
     * @param name the name the player/client will have
     * @throws IllegalStateException if already connected to other session
     * @throws IllegalArgumentException if secret or name are left blank
     */
    fun connect(secret: String, name: String): Boolean {
        check(connectionState == ConnectionState.DISCONNECTED && client == null) {
            "already connected to another faraway game instance"
        }
        require(secret.isNotBlank()) { "server secret is necessary for connection" }
        require(name.isNotBlank()) { "player name is necessary for connection" }

        val newClient =
            FarawayNetworkClient(
                playerName = name,
                host = SERVER_ADDRESS,
                secret = secret,
                networkService = this
            )

        if (newClient.connect()) {
            this.client = newClient
            return true
        } else {
            return false
        }
    }

    /**
     * Disconnects [FarawayNetworkClient] from the server,
     * nulls it and updates [connectionState] accordingly.
     * Can always be safely called
     */
    fun disconnect() {
        if (client != null) {
            if (client?.sessionID != null) {
                client?.leaveGame("Gruppe 3 is leaving the session")
            } else {
                client?.disconnect()
            }
        }
        client = null
        updateConnectionState(ConnectionState.DISCONNECTED)
    }

    /**
     * Sets up a game of Faraway and sends an init message to all quest players.
     * @param isAdvanced whether the game should be played in the advanced mode or not
     * @throws IllegalStateException if in the wrong connection state or the game & client weren't properly initialised
     */
    fun startNewHostedGame(playerList: List<Player>, isAdvanced: Boolean) {
        check(connectionState == ConnectionState.WAITING_FOR_GUESTS)
        { "currently not prepared to start a new hosted game." }

        rootService.gameSetupService.startNewGame(playerList, isAdvanced)
        val game = rootService.currentGame
        checkNotNull(game) { "game should not be null right after starting it." }

    }

    /**
     * game is initialized with the init message sent by the host
     * @param message the [InitMessage] sent by the host containing the initial stacks, player list and their hands
     * @throws IllegalStateException if not in the correct game state or another message was expected
     */
    fun startNewJoinedGame(message: InitMessage) {
        check(connectionState == ConnectionState.WAITING_FOR_INIT)
        { "currently not prepared to start a new joined game." }

        println("[NetworkService] NetworkService is calling the " +
                "initMessage refreshable in response to client message forwarding")

        onAllRefreshables { refreshInitMessageReceived(message) }
    }

    /**
     * update lobby based on name of joined player
     * @param sender the player that has sent the message
     * @throws IllegalStateException if not in the correct game state or another message was expected
     */
    fun receivePlayerJoinedNotification(sender: String) {
        check(connectionState == ConnectionState.WAITING_FOR_GUESTS
                || connectionState == ConnectionState.WAITING_FOR_INIT)
        { "unexpected PlayerJoinedNotification" }

        println("[Network] A Player has joined the Game.")
        onAllRefreshables { refreshPlayerJoinedMessageReceived(sender) }
    }

    /**
     * update lobby based on name of player that left
     * @param sender the player that has sent the message
     * @throws IllegalStateException if not in the correct game state or another message was expected
     */
    fun receivePlayerLeftNotification(sender: String) {
        onAllRefreshables { refreshPlayerLeftMessageReceived(sender) }
    }

    /**
     * sends the selectedStartingHand to the host
     * @param startingHand the list of cards, that have been selected by the player
     * @throws IllegalStateException if not in the correct game state or another message was expected
     *                               or client hasn't been correctly initialized
     */
    fun sendSelectedStartingHandMessage(startingHand: List<RegionCard>) {
        check(connectionState == ConnectionState.SELECT_ADVANCED_MODE_CARDS)
        { "Couldn't send message, ConnectionState is either not set correctly or method is called " +
                "during the wrong game phase" }

        val startingHandIdList : MutableList<Int> = mutableListOf()
        for (i in 0 ..< startingHand.size) {
            startingHandIdList.add(startingHand[i].id)
        }

        val message  = SelectedStartingHandMessage(startingHandIdList)
        checkNotNull(client)
        client?.sendGameActionMessage(message)
    }

    /**
     * update opponents selectedStartingHand that sent the message based on received message
     * @param message the [SelectedStartingHandMessage] sent by another player
     * @param sender the player that has sent the message
     * @throws IllegalStateException if not in the correct game state or another message was expected
     */
    fun receiveSelectedStartingHandMessage(message: SelectedStartingHandMessage, sender: String) {
        check(connectionState == ConnectionState.SELECT_ADVANCED_MODE_CARDS)
        { "not waiting for advanced mode card selection" }

        onAllRefreshables { refreshSelectedStartingHandMessageReceived(message, sender) }
    }

    /**
     * sends the selected region card from the [entity.FarawayGame.selectionField] and the selected sanctuary card
     * @param selectedSanctuaryCard the sanctuary card that may have been able to be selected by the player
     * @param selectedRegionCard the region card selected by the player
     * @throws IllegalStateException if not in the correct game state or another message was expected or
     *                               client hasn't been correctly initialized
     */
    fun sendPhaseTwoMessage(selectedSanctuaryCard: SanctuaryCard?, selectedRegionCard: RegionCard?) {
        check(connectionState == ConnectionState.PLAYING_PHASE_TWO)
        { "Couldn't send message, ConnectionState is either not set correctly or method is " +
                "called during the wrong game phase" }

        val selectedSanctuaryCardId = selectedSanctuaryCard?.id
        val selectedRegionCardId = selectedRegionCard?.id

        val message = PhaseTwoMessage(selectedSanctuaryCard = selectedSanctuaryCardId, selectedRegionCardId)
        checkNotNull(client)
        client?.sendGameActionMessage(message)
    }

    /**
     * updates the hands and owned sanctuary card of the opponent that sent the message
     * @param message the [PhaseTwoMessage] sent by another player
     * @param sender the player that has sent the message
     * @throws IllegalStateException if not in the correct game state or another message was expected
     */
    fun receivePhaseTwoMessage(message: PhaseTwoMessage, sender: String) {
        check(connectionState == ConnectionState.PLAYING_WAITING_FOR_OPPONENT_PHASE_TWO)
        { "not waiting for PhaseTwo messages from opponents" }

        val game = rootService.currentGame
        check(game != null) { "game has not been initialized" }
        require (sender == game.players[0].name) { "it is not this players turn" }

        println("[Test] Ich erhielt die Phase Two Message mit den IDs " + message.selectedSanctuaryCard
                + " " + message.selectedRegionCard)

        if (message.selectedSanctuaryCard != null) {
            val playedSanctuaryCard : SanctuaryCard? = comparisonSanctuaryDrawDeck.find {
                it.id == message.selectedSanctuaryCard }
            rootService.playerService.selectSanctuary(checkNotNull(playedSanctuaryCard))

            // here we may have to wait for the gui to finish refreshing
            Thread.sleep(100)
        }

        if (message.selectedRegionCard != null) {
            val playedRegionCard = comparisonRegionDrawDeck.find { it.id == message.selectedRegionCard }
            rootService.playerService.drawRegion(checkNotNull(playedRegionCard))
        }
    }

    /**
     * send the selected region card to the other players, that is added to their selected card slot
     * @param selectedRegionCard the region card selected by the player
     * @throws IllegalStateException if not in the correct game state or another message was expected
     *                               or client hasn't been correctly initialized
     */
    fun sendSelectedRegionCardMessage(selectedRegionCard: RegionCard) {
        check(connectionState == ConnectionState.PLAYING_SELECT_REGION_CARD)
        { "Couldn't send message, ConnectionState is either not " +
                "set correctly or method is called during the wrong game phase" }

        println("[Test] Ich sende die Karte mit der ID " + selectedRegionCard.id.toString())

        val message = SelectedRegionCardMessage(selectedRegionCard.id)
        checkNotNull(client)
        client?.sendGameActionMessage(message)
    }

    /**
     * updates the explored regions of the opponent that sent the message
     * @param message the [SelectedRegionCardMessage] sent by another player
     * @param sender the player that has sent the message
     * @throws IllegalStateException if not in the correct game state or another message was expected
     */
    fun receiveSelectedRegionCardMessage(message: SelectedRegionCardMessage, sender: String) {
        check(connectionState == ConnectionState.PLAYING_WAITING_FOR_OPPONENT_REGION_CARD)
        { "not waiting for Regioncard messages from opponents" }

        val game = rootService.currentGame
        check(game != null) { "game has not been initialized" }
        require (sender == game.players[0].name) { "it is not this players turn" }

        println("[Test] Ich erhielt die Karte mit der ID " + message.selectedCard.toString())

        val selectedRegionCard = comparisonRegionDrawDeck.find { it.id == message.selectedCard }
        rootService.playerService.playRegion(checkNotNull(selectedRegionCard))

        onAllRefreshables { refreshPlayRegionMessageReceived(sender) }
    }

    /**
     * Updates the [connectionState] to [newState] and notifies
     * all refreshables via [service.Refreshable.refreshConnectionState]
     */
    fun updateConnectionState(newState: ConnectionState) {
        this.connectionState = newState
        onAllRefreshables {
            refreshConnectionState(newState)
        }
    }
    /**
    * Constants required for establishing a connection to the BGW network server.
    * This includes the server address and the game identifier.
    */
    companion object {
        // URL of the BGW net server hosted for SoPra participants
        const val SERVER_ADDRESS = "sopra.cs.tu-dortmund.de:80/bgw-net/connect"

        //Name of the game as registered with the server
        const val GAME_ID = "FarAway"
    }
}