package service.networkServiceTest

import service.RootService
import service.network.ConnectionState
import kotlin.test.*

/**
 * Test class for verifying the network workflow of hosting and joining a game session
 */
class HostJoinGameTest {

    /** Host and Guest rootServices -> to test their interactions */
    private lateinit var rootServiceHost: RootService
    private lateinit var rootServiceGuest: RootService



    /** initialize the rootServices */
    @BeforeTest
    fun setUp() {
        rootServiceHost = RootService()
        rootServiceGuest = RootService()
    }

    /** cleanup for proper disconnecting */
    @AfterTest
    fun cleanUp() {
        rootServiceHost.networkService.client?.disconnect()
        rootServiceGuest.networkService.client?.disconnect()
    }

    /** Test Hosting and Joining of the same session with two clients interacting */
    @Test
    fun testHostAndJoinGame() {
        rootServiceHost.networkService.hostGame(NETWORK_SECRET,"Host","Kevin")
        // wenn dieser state erreicht ist, wurde korrekt mit dem Server kommuniziert
        rootServiceHost.waitForState(ConnectionState.WAITING_FOR_GUESTS)
        val sessionID = rootServiceHost.networkService.client?.sessionID
        assertNotNull(sessionID)

        rootServiceGuest.networkService.joinGame(NETWORK_SECRET,"Test Guest", sessionID)
        // wenn dieser state erreicht ist, wurde korrekt mit dem Server kommuniziert
        rootServiceGuest.waitForState(ConnectionState.WAITING_FOR_INIT)
    }

    /** Tests if the connection fails if the wrong server secret is provided */
    @Test
    fun testWrongSecret() {
        assertFailsWith<IllegalStateException> {
            rootServiceHost.networkService.hostGame("thiswillneverbethesecret",
                "Test", null)
        }
    }

    private fun RootService.waitForState(state: ConnectionState, timeout: Int = 5000) {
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
    * Constant used for network authentication in host/guest tests.
    */
    companion object {
        const val NETWORK_SECRET = "SoFarAway"
    }

}