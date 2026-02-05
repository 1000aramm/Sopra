package service.networkServiceTest

import service.RootService
import service.network.ConnectionState
import kotlin.test.*
/**
 * Tests connection and disconnection behavior of the network service.
 *
 */
class ConnectDisconnectTest {

    private lateinit var rootService: RootService



    /** Initializing of rootServices */
    @BeforeTest
    fun setUp() {
        rootService = RootService()
    }

    /** Cleanup for proper disconnecting */
    @AfterTest
    fun cleanUp() {
        // although it is tested seperately, we need it to disconnect properly in the connection test
        rootService.networkService.client?.disconnect()
    }


    /** Tests connection to TU-Dortmund server */
    @Test
    fun testConnect() {
        val connectionSuccessful : Boolean = rootService.networkService.connect(NETWORK_SECRET,"test")
        assertEquals(true,connectionSuccessful)
        assertNotNull(rootService.networkService.client)
    }

    /** Tests disconnect function */
    @Test
    fun testDisconnect() {

        val connectionSuccessful : Boolean = rootService.networkService.connect(NETWORK_SECRET,"test")

        assertEquals(true,connectionSuccessful)

        assertNotNull(rootService.networkService.client)

        rootService.networkService.disconnect()

        rootService.waitForState(ConnectionState.DISCONNECTED)

        assertNull(rootService.networkService.client)
    }

    /** Tests if the wrong secret would be accepted */
    @Test
    fun testWrongSecret() {
        val connectionSuccessful : Boolean = rootService.networkService.connect("wrongSecret","test")
        assertEquals(false,connectionSuccessful)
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
    * Constant used for network authentication in host–guest tests.
    */
    companion object {
        const val NETWORK_SECRET = "SoFarAway"
    }
}