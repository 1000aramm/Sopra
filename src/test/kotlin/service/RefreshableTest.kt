package service

import edu.udo.cs.sopra.ntf.InitMessage
import edu.udo.cs.sopra.ntf.SelectedStartingHandMessage
import entity.Biome
import entity.Resource
import entity.SanctuaryCard
import service.network.ConnectionState
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * A simple test class to demonstrate a basic unit test.
 */
class RefreshableTest: Refreshable {

    /**
     * This refreshable is initialized in the [setUp] function hence it is a late-initialized property.
     */
    private lateinit var testRefreshable: Refreshable

    /**
     * This abstractRefreshingService is initialized in the [setUp] function hence it is a late-initialized property.
     */
    private lateinit var abstractRefreshingService: AbstractRefreshingService

    /**
     * Initialize service to set up the test environment. This function is executed before every test.
     */
    @BeforeTest
    fun setUp() {
        testRefreshable = object : Refreshable {}
        abstractRefreshingService = object : AbstractRefreshingService() {}
        abstractRefreshingService.addRefreshable(testRefreshable)
    }
    /**
     * A simple test to check if the [Refreshable] can be called
     */
    @Test
    fun testIfAllRefreshesGetCalled() {
        abstractRefreshingService.onAllRefreshables { refreshSelectStartingHand(listOf()) }
        abstractRefreshingService.onAllRefreshables { refreshBotStartingHand(listOf()) }
        abstractRefreshingService.onAllRefreshables { refreshSelectSanctuary(listOf()) }
        abstractRefreshingService.onAllRefreshables {
            refreshPlaySanctuary(
                SanctuaryCard(
                    isNight = true,
                    hasClue = true,
                    biome = Biome.BLUE,
                    resource = listOf(Resource.ANIMAL),
                    quest = null,
                    id = 1
                )
            )
        }
        abstractRefreshingService.onAllRefreshables { refreshPlayRegion() }
        abstractRefreshingService.onAllRefreshables { refreshDrawRegion() }
        abstractRefreshingService.onAllRefreshables { refreshAfterStartGame() }
        abstractRefreshingService.onAllRefreshables { refreshAfterEndGame() }
        abstractRefreshingService.onAllRefreshables { refreshAfterNextPlayer() }
        abstractRefreshingService.onAllRefreshables { refreshGameState() }
        abstractRefreshingService.onAllRefreshables { refreshSelectStartingCards() }
        abstractRefreshingService.onAllRefreshables {
            refreshConnectionState(
                ConnectionState.CONNECTED
            )
        }
        abstractRefreshingService.onAllRefreshables {
            refreshInitMessageReceived(
                InitMessage(
                    players = listOf(),
                    drawStack = listOf(),
                    sanctuaryStack = listOf(),
                    isAdvanced = false
                )
            )
        }
        abstractRefreshingService.onAllRefreshables { refreshPlayRegionMessageReceived("") }
        abstractRefreshingService.onAllRefreshables { refreshPlayerJoinedMessageReceived("") }
        abstractRefreshingService.onAllRefreshables { refreshPlayerLeftMessageReceived("") }
        abstractRefreshingService.onAllRefreshables {
            refreshSelectedStartingHandMessageReceived(
                SelectedStartingHandMessage(listOf()),
                ""
            )
        }
        assertTrue(actual = true,
            "If everything passed without error: All Refreshables had been able to be called"
        )
    }
}