package service

import edu.udo.cs.sopra.ntf.InitMessage
import edu.udo.cs.sopra.ntf.SelectedStartingHandMessage
import entity.RegionCard
import entity.SanctuaryCard
import service.network.ConnectionState

/**
 * This interface provides a mechanism for the service layer classes to communicate
 * (usually to the GUI classes) that certain changes have been made to the entity
 * layer, so that the user interface can be updated accordingly.
 *
 * Default (empty) implementations are provided for all methods, so that implementing
 * GUI classes only need to react to events relevant to them.
 *
 * @see AbstractRefreshingService
 */
interface Refreshable {
    /**
    * Updates the GUI to allow the player to select their starting hand.
    *
    * @param startingCards The region cards available for selection
    */
    fun refreshSelectStartingHand(startingCards: List<RegionCard>){}

    /**
     * Updates the GUI for selecting a bot player´s starting hand.
     *
     * @param startingCards The region cards available for the bot
     */
    fun refreshBotStartingHand(startingCards: List<RegionCard>){}

    /**
     * Updates the GUI to allow selection of a sanctuary card.
     *
     * @param sanctuaries The sanctuary cards available for selection
     */
    fun refreshSelectSanctuary(sanctuaries: List<SanctuaryCard>){}

    /**
     * Updates the GUI to display a played sanctuary card.
     *
     * @param sanctuary The sanctuary card that was played
     */
    fun refreshPlaySanctuary(sanctuary: SanctuaryCard){}

    /**
     * Refreshes the GUI after playing a region card.
     */
    fun refreshPlayRegion(){}

    /**
     * Refreshes the GUI after drawing a region card.
     */
    fun refreshDrawRegion(){}

    /**
     * Refreshes the GUI after the game starts.
     */
    fun refreshAfterStartGame(){}

    /**
     * Refreshes the GUI after the game ends.
     */
    fun refreshAfterEndGame(){}

    /**
     * Refreshes the GUI after switching to the next player.
     */
    fun refreshAfterNextPlayer(){}

    /**
     * Refreshes the GUI to match the current game state.
     */
    fun refreshGameState(){}

    /**
     * Refreshes the starting card selection view.
     */
    fun refreshSelectStartingCards(){}

    /**
     * Refreshes the GUI after a connection state change.
     *
     * @param state The new connection state
     */
    fun refreshConnectionState(state: ConnectionState){}

    /**
     * Refreshes the GUI after receiving the initialization message.
     *
     * @param initMessage The received initialization message
     */
    fun refreshInitMessageReceived(initMessage: InitMessage){}

    /**
     * Refreshes the GUI after playing a region card.
     */
    fun refreshPlayRegionMessageReceived(sender: String){}

    /**
     * Updates the GUI after a player has joined the game.
     *
     * @param playerName The name of the player who joined
     */
    fun refreshPlayerJoinedMessageReceived(playerName: String){}

    /**
     * Updates the GUI after a player has left the game.
     *
     * @param playerName The name of the player who joined
     */
    fun refreshPlayerLeftMessageReceived(playerName: String){}


    /**
     * Updates the UI after a starting hand selection message has been received.
     *
     * @param selectedStartingHandMessage The received starting hand selection message
     * @param sender The name of the player who sent the message
     */
    fun refreshSelectedStartingHandMessageReceived(selectedStartingHandMessage: SelectedStartingHandMessage,
                                                   sender: String){}
}