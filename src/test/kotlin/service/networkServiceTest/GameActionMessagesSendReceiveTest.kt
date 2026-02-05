package service.networkServiceTest

import entity.Color
import entity.FarawayGame
import entity.Player
import entity.PlayerType
import service.RootService
import service.TestRefreshable
import service.network.ConnectionState
import kotlin.test.assertNotNull
import kotlin.test.*

/**
 * Test class for verifying the sending and receiving of in-game action messages between a host client and a guest
 * client in a network game
 */
class GameActionMessagesSendReceiveTest {

    /** Host and Guest rootServices -> to test their interactions */
    private lateinit var rootServiceHost: RootService
    private lateinit var rootServiceGuest: RootService
    lateinit var testRefreshableHost: TestRefreshable
    lateinit var testRefreshableGuest: TestRefreshable

    /**
     * sets both rootServices up for message exchange
     */
    @BeforeTest
    fun setUp() {
        rootServiceHost = RootService()
        rootServiceGuest = RootService()
        testRefreshableHost = TestRefreshable()
        testRefreshableGuest = TestRefreshable()
        rootServiceHost.addRefreshable(testRefreshableHost)
        rootServiceGuest.addRefreshable(testRefreshableGuest)

        rootServiceHost.networkService.hostGame(NETWORK_SECRET, "HostName", null)

        //wenn dieser state erreicht ist, wurde korrekt mit dem Server kommuniziert
        rootServiceHost.waitForState(ConnectionState.WAITING_FOR_GUESTS)

        val sessionID = rootServiceHost.networkService.client?.sessionID
        assertNotNull(sessionID)

        rootServiceGuest.networkService.joinGame(NETWORK_SECRET, "GuestName", sessionID)

        // wenn dieser state erreicht ist, wurde korrekt mit dem Server kommuniziert
        rootServiceGuest.waitForState(ConnectionState.WAITING_FOR_INIT)

        rootServiceHost.currentGame = FarawayGame(
            sanctuaryDrawDeck = rootServiceHost.gameSetupService.createSanctuaryDrawDeck(),
            regionDrawDeck = rootServiceHost.gameSetupService.createRegionDrawDeck(),
            selectionField = mutableListOf(),
            players = mutableListOf(
                Player(
                    Color.RED, PlayerType.LOCAL, "HostName", mutableListOf(),
                    mutableListOf(),
                    null,
                    mutableListOf()
                ),
                Player(
                    Color.GREEN, PlayerType.NETWORK, "GuestName", mutableListOf(),
                    mutableListOf(),
                    null,
                    mutableListOf()
                )
            ),
            undoStack = mutableListOf(),
            redoStack = mutableListOf(),
        )
        assertNotNull(rootServiceHost.currentGame)
        assertEquals(2, rootServiceHost.currentGame!!.players.size)
        rootServiceGuest.currentGame = FarawayGame(
            sanctuaryDrawDeck = rootServiceHost.currentGame!!.sanctuaryDrawDeck.toList().toMutableList(),
            regionDrawDeck = rootServiceHost.currentGame!!.regionDrawDeck.toList().toMutableList(),
            selectionField = mutableListOf(),
            players = mutableListOf(
                Player(
                    Color.RED, PlayerType.NETWORK, "HostName", mutableListOf(),
                    mutableListOf(),
                    null,
                    mutableListOf()
                ),
                Player(
                    Color.GREEN, PlayerType.LOCAL, "GuestName", mutableListOf(),
                    mutableListOf(),
                    null,
                    mutableListOf()
                )
            ),
            undoStack = mutableListOf(),
            redoStack = mutableListOf(),
        )
        assertNotNull(rootServiceGuest.currentGame)
        assertEquals(2, rootServiceGuest.currentGame!!.players.size)
    }

    /**
     * cleans tests by properly disconnecting
     */
    @AfterTest
    fun cleanUp() {
        rootServiceHost.networkService.client?.disconnect()
        rootServiceGuest.networkService.client?.disconnect()
    }

    /**
     * Tests that the initial network start message for a non-advanced game is correctly exchanged between host
     * and guest
     */
    @Test
    fun testInitMessageCorrectlyExchangedNotAdvanced() {
        rootServiceHost.currentGame = null
        rootServiceGuest.currentGame = null

        assertNotNull(rootServiceHost)
        assertNotNull(rootServiceGuest)
        assertNotNull(rootServiceHost.networkService.client)
        assertNotNull(rootServiceGuest.networkService.client)

        val hostPlayer = Player(
            Color.RED,
            PlayerType.LOCAL,
            "HostName",
            mutableListOf(),
            mutableListOf(),
            null,
            mutableListOf()
        )

        val guestPlayer = Player(
            Color.GREEN,
            PlayerType.NETWORK,
            "GuestName",
            mutableListOf(),
            mutableListOf(),
            null,
            mutableListOf()
        )

        rootServiceHost.waitForState(ConnectionState.WAITING_FOR_GUESTS)
        rootServiceGuest.waitForState(ConnectionState.WAITING_FOR_INIT)

        rootServiceHost.networkService.startNewHostedGame(listOf(hostPlayer, guestPlayer), false)

        rootServiceHost.waitForState(ConnectionState.PLAYING_SELECT_REGION_CARD)
        assertNotNull(rootServiceHost.currentGame)

        //The message exchange takes a lot of time for some reason
        Thread.sleep(5000)

        assertTrue(
            testRefreshableGuest.refreshInitMessageReceivedCalled,
            "Should have been called by Guest RootService"
        )

        rootServiceGuest.gameSetupService.startNewJoinedGame(
            testRefreshableGuest.receivedInitMessage!!, Player(
                Color.GREEN,
                PlayerType.LOCAL,
                "GuestName",
                mutableListOf(),
                mutableListOf(),
                null,
                mutableListOf()
            )
        )

        rootServiceGuest.waitForState(ConnectionState.PLAYING_WAITING_FOR_OPPONENT_REGION_CARD)
        assertNotNull(rootServiceGuest.currentGame)
        assertEquals(rootServiceHost.currentGame!!.regionDrawDeck, rootServiceGuest.currentGame!!.regionDrawDeck)
        assertEquals(rootServiceHost.currentGame!!.sanctuaryDrawDeck, rootServiceGuest.currentGame!!.sanctuaryDrawDeck)
    }

    @Test
    fun testInitMessageCorrectlyExchangedAdvanced() {

        rootServiceHost.currentGame = null
        rootServiceGuest.currentGame = null

        assertNotNull(rootServiceHost)
        assertNotNull(rootServiceGuest)
        assertNotNull(rootServiceHost.networkService.client)
        assertNotNull(rootServiceGuest.networkService.client)

        val hostPlayer = Player(
            Color.RED,
            PlayerType.LOCAL,
            "HostName",
            mutableListOf(),
            mutableListOf(),
            null,
            mutableListOf()
        )

        val guestPlayer = Player(
            Color.GREEN,
            PlayerType.NETWORK,
            "GuestName",
            mutableListOf(),
            mutableListOf(),
            null,
            mutableListOf()
        )

        rootServiceHost.waitForState(ConnectionState.WAITING_FOR_GUESTS)
        rootServiceGuest.waitForState(ConnectionState.WAITING_FOR_INIT)

        rootServiceHost.networkService.startNewHostedGame(listOf(hostPlayer, guestPlayer), true)

        Thread.sleep(1000)

        assertTrue(
            testRefreshableHost.refreshSelectStartingCardsCalled,
            "Should have been called in startNewNetworkGame"
        )
        assertNotNull(rootServiceHost.currentGame)

        //The message exchange takes a lot of time for some reason
        Thread.sleep(5000)

        assertTrue(
            testRefreshableGuest.refreshInitMessageReceivedCalled,
            "Should have been called by Guest RootService"
        )

        rootServiceGuest.gameSetupService.startNewJoinedGame(
            testRefreshableGuest.receivedInitMessage!!, Player(
                Color.GREEN,
                PlayerType.LOCAL,
                "GuestName",
                mutableListOf(),
                mutableListOf(),
                null,
                mutableListOf()
            )
        )

        Thread.sleep(1000)

        assertTrue(
            testRefreshableGuest.refreshSelectStartingCardsCalled,
            "Should have been called in startNewNetworkGame"
        )
        assertNotNull(rootServiceGuest.currentGame)
    }

    @Test
    fun testSelectedStartingCardMessageSendReceive() {

        val exampleHostRegionDrawDeck = rootServiceHost.gameSetupService.createRegionDrawDeck()
        val exampleGuestRegionDrawDeck = rootServiceHost.gameSetupService.createRegionDrawDeck()

        rootServiceHost.networkService.updateConnectionState(ConnectionState.SELECT_ADVANCED_MODE_CARDS)
        rootServiceGuest.networkService.updateConnectionState(ConnectionState.SELECT_ADVANCED_MODE_CARDS)

        rootServiceHost.networkService.sendSelectedStartingHandMessage(
            listOf(
                exampleHostRegionDrawDeck.removeLast(),
                exampleHostRegionDrawDeck.removeLast(),
                exampleHostRegionDrawDeck.removeLast()
            )
        )
        rootServiceGuest.networkService.sendSelectedStartingHandMessage(
            listOf(
                exampleGuestRegionDrawDeck.removeLast(),
                exampleGuestRegionDrawDeck.removeLast(),
                exampleGuestRegionDrawDeck.removeLast()
            )
        )

        //The message exchange takes a lot of time for some reason
        Thread.sleep(5000)

        assertTrue(testRefreshableHost.refreshSelectedStartingHandMessageReceivedCalled, "Starting hand refresh should have been called")
        assertTrue(testRefreshableGuest.refreshSelectedStartingHandMessageReceivedCalled, "Starting hand refresh should have been called")
    }

    /**
     * Tests the exchange of the [edu.udo.cs.sopra.ntf.SelectedRegionCardMessage] between two root services
     */
    @Test
    fun testSendReceiveValidSelectedRegionCardMessage() {
        val hostGame = rootServiceHost.currentGame
        assertNotNull(hostGame)
        val guestGame = rootServiceGuest.currentGame
        assertNotNull(guestGame)

        // gives each player for each client 3 of the same region cards
        repeat(3) {
            hostGame.players[0].hand.add(hostGame.regionDrawDeck.removeLast())
            hostGame.players[1].hand.add(hostGame.regionDrawDeck.removeLast())
            guestGame.players[0].hand.add(guestGame.regionDrawDeck.removeLast())
            guestGame.players[1].hand.add(guestGame.regionDrawDeck.removeLast())
        }

        println(
            "[Test] HostClient: HostName hat folgende Karten auf der Hand: "
                    + hostGame.players[0].hand.toString()
        )
        println(
            "[Test] HostClient: GuestName hat folgende Karten auf der Hand: "
                    + hostGame.players[1].hand.toString()
        )
        println(
            "[Test] GuestClient: HostName hat folgende Karten auf der Hand: "
                    + guestGame.players[0].hand.toString()
        )
        println(
            "[Test] GuestClient: GuestName hat folgende Karten auf der Hand: "
                    + guestGame.players[1].hand.toString()
        )

        rootServiceHost.networkService.updateConnectionState(ConnectionState.PLAYING_SELECT_REGION_CARD)
        rootServiceGuest.networkService.updateConnectionState(ConnectionState.PLAYING_WAITING_FOR_OPPONENT_REGION_CARD)

        rootServiceHost.playerService.playRegion(hostGame.players[0].hand[0])

        rootServiceHost.waitForState(ConnectionState.PLAYING_WAITING_FOR_OPPONENT_REGION_CARD)
        rootServiceGuest.waitForState(ConnectionState.PLAYING_SELECT_REGION_CARD)

        //der zweite Spieler, da nextPlayer() aufgerufen wurde
        assertNotNull(hostGame.players[1].selectedCard)
        assertNotNull(guestGame.players[1].selectedCard)
        assertEquals(hostGame.players[1].selectedCard?.id, guestGame.players[1].selectedCard?.id)
    }

    /**
     * Tests the exchange of the [edu.udo.cs.sopra.ntf.PhaseTwoMessage] between two root services
     */
    @Test
    fun testSendReceiveValidSelectedPhaseTwoMessageWithSanctuary() {
        val hostGame = rootServiceHost.currentGame
        assertNotNull(hostGame)
        val guestGame = rootServiceGuest.currentGame
        assertNotNull(guestGame)

        // gives each player for each client 2 of the same region cards (playRegion() used one already)

        hostGame.players[0].playedRegions.add(hostGame.regionDrawDeck.find { it.id == 0 }!!)
        hostGame.players[1].playedRegions.add(hostGame.regionDrawDeck.find { it.id == 1 }!!)
        guestGame.players[0].playedRegions.add(guestGame.regionDrawDeck.find { it.id == 0 }!!)
        guestGame.players[1].playedRegions.add(guestGame.regionDrawDeck.find { it.id == 1 }!!)
        hostGame.players[0].playedRegions.add(hostGame.regionDrawDeck.find { it.id == 2 }!!)
        hostGame.players[1].playedRegions.add(hostGame.regionDrawDeck.find { it.id == 3 }!!)
        guestGame.players[0].playedRegions.add(guestGame.regionDrawDeck.find { it.id == 2 }!!)
        guestGame.players[1].playedRegions.add(guestGame.regionDrawDeck.find { it.id == 3 }!!)

        //println(hostGame.regionDrawDeck.map {it.id})
        //println(guestGame.regionDrawDeck.map {it.id})
        println(hostGame.players[0].playedRegions.map { it.id })
        println(hostGame.players[1].playedRegions.map { it.id })
        println(guestGame.players[0].playedRegions.map { it.id })
        println(guestGame.players[1].playedRegions.map { it.id })

        repeat(2) {
            hostGame.players[0].hand.add(hostGame.regionDrawDeck.removeLast())
            hostGame.players[1].hand.add(hostGame.regionDrawDeck.removeLast())
            guestGame.players[0].hand.add(guestGame.regionDrawDeck.removeLast())
            guestGame.players[1].hand.add(guestGame.regionDrawDeck.removeLast())
        }

        repeat(hostGame.players.size + 1) {
            hostGame.selectionField.add(hostGame.regionDrawDeck.removeLast())
            guestGame.selectionField.add(guestGame.regionDrawDeck.removeLast())
        }


        println(
            "[Test] HostClient: HostName hat folgende Karten auf der Hand: "
                    + hostGame.players[0].hand.map { it.id })
        println(
            "[Test] HostClient: GuestName hat folgende Karten auf der Hand: "
                    + hostGame.players[1].hand.map { it.id })
        println(
            "[Test] GuestClient: HostName hat folgende Karten auf der Hand: "
                    + guestGame.players[0].hand.map { it.id })
        println(
            "[Test] GuestClient: GuestName hat folgende Karten auf der Hand: "
                    + guestGame.players[1].hand.map { it.id })

        rootServiceHost.networkService.updateConnectionState(
            ConnectionState.PLAYING_PHASE_TWO
        )
        rootServiceGuest.networkService.updateConnectionState(
            ConnectionState.PLAYING_WAITING_FOR_OPPONENT_PHASE_TWO
        )

        rootServiceHost.playerService.selectSanctuary(hostGame.sanctuaryDrawDeck.last())

        Thread.sleep(500)

        rootServiceHost.playerService.drawRegion(hostGame.selectionField.first())

        rootServiceHost.waitForState(ConnectionState.PLAYING_WAITING_FOR_OPPONENT_PHASE_TWO)
        rootServiceGuest.waitForState(ConnectionState.PLAYING_PHASE_TWO)

        //der zweite Spieler, da nextPlayer() aufgerufen wurde.
        assertEquals(1, hostGame.players[1].playedSanctuaries.size)
        assertEquals(1, guestGame.players[1].playedSanctuaries.size)
        assertEquals(
            hostGame.players[1].playedSanctuaries.first(),
            guestGame.players[1].playedSanctuaries.first()
        )
    }

    private fun RootService.waitForState(state: ConnectionState, timeout: Int = 10000) {
        var timePassed = 0
        while (timePassed < timeout) {
            if (networkService.connectionState == state)
                return
            else {
                Thread.sleep(100)
                timePassed += 100
            }
        }
        error("Did not arrive at state $state after waiting $timeout ms")
    }

    /**
     * Constant used for network authentication in host–guest tests.
     */
    companion object {
        const val NETWORK_SECRET = "SoFarAway"
    }
}