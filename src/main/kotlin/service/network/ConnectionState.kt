package service.network

/**
 * This Enum distinguishes between the different states a client of FarawayGame can be in.
 * It is used in [NetworkService] and [FarawayNetworkClient].
 */


enum class ConnectionState {
    /**
     * Initial state. No connection is active and no [FarawayNetworkClient] exists.
     */
    DISCONNECTED,

    /**
     * The current [FarawayNetworkClient] is connected to a server, but has not started, hosted, or joined any game yet.
     */
    CONNECTED,

    /**
     * The current [FarawayNetworkClient] is connected and is trying to create a lobby.
     * Currently waiting for a response from the server.
     */
    WAITING_FOR_HOST_CONFIRMATION,

    /**
     * The current [FarawayNetworkClient] is connected and is trying to join a lobby.
     * Currently waiting for a response from the server.
     */
    WAITING_FOR_JOIN_CONFIRMATION,

    /**
     * The current [FarawayNetworkClient] is connected and has created a lobby, but has not started a game yet.
     */
    WAITING_FOR_GUESTS,

    /**
     * The current [FarawayNetworkClient] is connected and has joined a lobby, but the game hasn't started yet.
     */
    WAITING_FOR_INIT,

    /**
     * The current [FarawayNetworkClient] has started the game, or the host has started the game.
     * It is the turn of the current [FarawayNetworkClient] and all other instances simultaneously,
     * all instances need to select 3 of their given cards
     */
    SELECT_ADVANCED_MODE_CARDS,

    /**
     * It is the turn of the current [FarawayNetworkClient], they need to play a region card from their hand
     */
    PLAYING_SELECT_REGION_CARD,

    /**
     * The current [FarawayNetworkClient] is waiting for their turn
     */
    PLAYING_WAITING_FOR_OPPONENT,

    /**
     * It is the turn of the current [FarawayNetworkClient], they need to select a region
     * card from the selectionField and a sanctuary card (if possible)
     */
    PLAYING_PHASE_TWO,

    /**
     * The current [FarawayNetworkClient] is waiting for the opponents to play their region card turn
     */
    PLAYING_WAITING_FOR_OPPONENT_REGION_CARD,

    /**
     * The current [FarawayNetworkClient] is waiting for the opponents to play their phase two turn
     */
    PLAYING_WAITING_FOR_OPPONENT_PHASE_TWO;
}