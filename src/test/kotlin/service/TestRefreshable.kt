package service

import edu.udo.cs.sopra.ntf.InitMessage
import edu.udo.cs.sopra.ntf.SelectedStartingHandMessage
import entity.RegionCard
import entity.SanctuaryCard
import service.network.ConnectionState

/**
 * test implementation of [Refreshable] that records which refresh methods were called.
 */
class TestRefreshable : Refreshable {

    var refreshSelectStartingHandCalled = false
        private set
    var refreshBotStartingHandCalled = false
        private set
    var refreshSelectSanctuaryCalled = false
        private set
    var refreshPlaySanctuaryCalled = false
        private set
    var refreshPlayRegionCalled = false
        private set
    var refreshDrawRegionCalled = false
        private set
    var refreshAfterStartGameCalled = false
        private set
    var refreshAfterEndGameCalled = false
        private set
    var refreshAfterNextPlayerCalled = false
        private set
    var refreshGameStateCalled = false
        private set
    var refreshSelectStartingCardsCalled = false
        private set
    var refreshConnectionStateCalled = false
        private set
    var refreshInitMessageReceivedCalled = false
        private set
    var refreshPlayRegionMessageReceivedCalled = false
        private set
    var refreshPlayerJoinedMessageReceivedCalled = false
        private set
    var refreshPlayerLeftMessageReceivedCalled = false
        private set
    var refreshSelectedStartingHandMessageReceivedCalled = false
        private set
    var receivedStartingCards: List<RegionCard>? = null
        private set
    var receivedSanctuaries: List<SanctuaryCard>? = null
        private set
    var receivedInitMessage: InitMessage? = null
        private set
    var receivedSelectStartingHandMessage: SelectedStartingHandMessage? = null
        private set
    var receivedSelectStartingHandMessageSender: String? = null
        private set
    var receivedPlayerJoinedNotification: String? = null
        private set
    var receivedPlayerLeftNotification: String? = null
        private set
    var receivedConnectionState: ConnectionState? = null
        private set
    var receivedPlayRegionSender: String? = null
        private set
    var receivedBotStartingCards: List<RegionCard>? = null
        private set

    /**
     * resets all flags and stored values.
     */
    fun reset() {
        refreshSelectStartingHandCalled = false
        refreshSelectSanctuaryCalled = false
        refreshPlaySanctuaryCalled = false
        refreshPlayRegionCalled = false
        refreshDrawRegionCalled = false
        refreshAfterStartGameCalled = false
        refreshAfterEndGameCalled = false
        refreshAfterNextPlayerCalled = false
        refreshGameStateCalled = false
        refreshSelectStartingCardsCalled = false
        refreshConnectionStateCalled = false
        refreshInitMessageReceivedCalled = false
        refreshPlayRegionMessageReceivedCalled = false
        refreshPlayerJoinedMessageReceivedCalled = false
        refreshPlayerLeftMessageReceivedCalled = false
        refreshSelectedStartingHandMessageReceivedCalled = false
        refreshBotStartingHandCalled = false
        receivedStartingCards = null
        receivedSanctuaries = null
        receivedInitMessage = null
        receivedSelectStartingHandMessage = null
        receivedSelectStartingHandMessageSender = null
        receivedPlayerJoinedNotification = null
        receivedPlayerLeftNotification = null
        receivedConnectionState = null
        receivedPlayRegionSender = null
    }

    override fun refreshSelectStartingHand(startingCards: List<RegionCard>) {
        refreshSelectStartingHandCalled = true
        receivedStartingCards = startingCards
    }

    override fun refreshSelectSanctuary(sanctuaries: List<SanctuaryCard>) {
        refreshSelectSanctuaryCalled = true
        receivedSanctuaries = sanctuaries
    }

    override fun refreshPlaySanctuary(sanctuary: SanctuaryCard) {
        refreshPlaySanctuaryCalled = true
    }

    override fun refreshPlayRegion() {
        refreshPlayRegionCalled = true
    }

    override fun refreshDrawRegion() {
        refreshDrawRegionCalled = true
    }

    override fun refreshAfterStartGame() {
        refreshAfterStartGameCalled = true
    }

    override fun refreshAfterEndGame() {
        refreshAfterEndGameCalled = true
    }

    override fun refreshAfterNextPlayer() {
        refreshAfterNextPlayerCalled = true
    }

    override fun refreshGameState() {
        refreshGameStateCalled = true
    }

    override fun refreshSelectStartingCards() {
        refreshSelectStartingCardsCalled = true
    }

    override fun refreshConnectionState(state: ConnectionState) {
        refreshConnectionStateCalled = true
        receivedConnectionState = state
    }

    override fun refreshInitMessageReceived(initMessage: InitMessage) {
        refreshInitMessageReceivedCalled = true
        receivedInitMessage = initMessage
    }

    override fun refreshPlayRegionMessageReceived(sender: String) {
        refreshPlayRegionMessageReceivedCalled = true
        receivedPlayRegionSender = sender
    }

    override fun refreshPlayerJoinedMessageReceived(playerName: String) {
        refreshPlayerJoinedMessageReceivedCalled = true
        receivedPlayerJoinedNotification = playerName
    }

    override fun refreshPlayerLeftMessageReceived(playerName: String) {
        refreshPlayerLeftMessageReceivedCalled = true
        receivedPlayerLeftNotification = playerName
    }

    override fun refreshSelectedStartingHandMessageReceived(
        selectedStartingHandMessage: SelectedStartingHandMessage,
        sender: String
    ) {
        refreshSelectedStartingHandMessageReceivedCalled = true
        receivedSelectStartingHandMessage = selectedStartingHandMessage
    }

    override fun refreshBotStartingHand(startingCards: List<RegionCard>) {
        refreshBotStartingHandCalled = true
        receivedBotStartingCards = startingCards
    }
}
