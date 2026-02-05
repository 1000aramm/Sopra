package service.network

import edu.udo.cs.sopra.ntf.InitMessage
import edu.udo.cs.sopra.ntf.PhaseTwoMessage
import edu.udo.cs.sopra.ntf.SelectedRegionCardMessage
import edu.udo.cs.sopra.ntf.SelectedStartingHandMessage
import tools.aqua.bgw.net.client.BoardGameClient
import tools.aqua.bgw.net.client.NetworkLogging
import tools.aqua.bgw.net.common.annotations.GameActionReceiver
import tools.aqua.bgw.net.common.notification.PlayerJoinedNotification
import tools.aqua.bgw.net.common.notification.PlayerLeftNotification
import tools.aqua.bgw.net.common.response.CreateGameResponse
import tools.aqua.bgw.net.common.response.CreateGameResponseStatus
import tools.aqua.bgw.net.common.response.JoinGameResponse
import tools.aqua.bgw.net.common.response.JoinGameResponseStatus

/**
 * The [FarawayNetworkClient] is used to communicate with the server and by extension with the others Faraway players.
 * Its relays all incoming message to [NetworkService] and directly sends its messages to the server.
 * @param playerName the name of the player, this name will be seen by the other players
 * @param host address of the server, in this case the TU-Dortmund server
 * @param secret the secret needed to successfully join a session
 * @property networkService used for communication and message exchange
 */
class FarawayNetworkClient(
    playerName: String,
    host: String,
    secret: String,
    var networkService: NetworkService
    ):BoardGameClient(playerName, host, secret, NetworkLogging.VERBOSE) {

    /** the identifier of this game session; can be null if no session started yet. */
    var sessionID: String? = null

    /**
     * handles the [CreateGameResponse] sent by the server and formalises the connection in its variables
     */
    override fun onCreateGameResponse(response: CreateGameResponse) {
        check(networkService.connectionState == ConnectionState.WAITING_FOR_HOST_CONFIRMATION)
        { "unexpected CreateGameResponse, current connectionState is different" }

        when (response.status) {
            CreateGameResponseStatus.SUCCESS -> {
                sessionID = response.sessionID
                networkService.updateConnectionState(ConnectionState.WAITING_FOR_GUESTS)
            }

            else -> disconnectAndError(response.status)
        }
    }

    /**
     * handles the [JoinGameResponse] sent by the server and formalises the connection in its variables
     */
    override fun onJoinGameResponse(response: JoinGameResponse) {
        check(networkService.connectionState == ConnectionState.WAITING_FOR_JOIN_CONFIRMATION)
        { "unexpected CreateGameResponse, current connectionState is different" }

        when (response.status) {
            JoinGameResponseStatus.SUCCESS -> {
                sessionID = response.sessionID
                networkService.updateConnectionState(ConnectionState.WAITING_FOR_INIT)
            }

            else -> disconnectAndError(response.status)
        }
    }

    /**
     * handles the [PlayerJoinedNotification] sent by the server by forwarding the message to [NetworkService]
     */
    override fun onPlayerJoined(notification: PlayerJoinedNotification) {
        networkService.receivePlayerJoinedNotification(notification.sender)

    }

    /**
     * handles the [PlayerLeftNotification] sent by the server by forwarding the message to [NetworkService]
     */
    override fun onPlayerLeft(notification: PlayerLeftNotification) {
        networkService.receivePlayerLeftNotification(notification.sender)

    }

    /**
     * handles the [InitMessage] sent by server by forwarding the message to [NetworkService]
     */
    @GameActionReceiver
    fun onInitMessageReceived(message: InitMessage, sender: String) {
        networkService.startNewJoinedGame(
            message = message
        )
        println("[NetworkClient] This is the Client that sent the InitMessage: $sender")
    }

    /**
     * handles the [SelectedStartingHandMessage] sent by the server by forwarding the message to [NetworkService]
     */
    @GameActionReceiver
    fun onSelectedStartingHandMessageReceived(message: SelectedStartingHandMessage, sender: String) {
        networkService.receiveSelectedStartingHandMessage(
            message = message,
            sender = sender
        )

    }

    /**
     * handles the [SelectedRegionCardMessage] sent by the server by forwarding the message to [NetworkService]
     */
    @GameActionReceiver
    fun onSelectedRegionCardMessageReceived(message: SelectedRegionCardMessage, sender: String) {
        networkService.receiveSelectedRegionCardMessage(
            message = message,
            sender = sender
        )

    }

    /**
     * handles the [PhaseTwoMessage] sent by the server by forwarding the message to [NetworkService]
     */
    @GameActionReceiver
    fun onPhaseTwoMessageReceived(message: PhaseTwoMessage, sender: String) {
        networkService.receivePhaseTwoMessage(
            message = message,
            sender = sender
        )
    }

    private fun disconnectAndError(message: Any) {
        networkService.disconnect()
        error(message)
    }
}