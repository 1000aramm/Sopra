package service

import entity.*
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import service.RootService
import kotlin.test.*
import java.io.File

/**
 * Tests saving and loading games via [service.GameService].
 */
class SaveLoadGameTest {

    private lateinit var root: RootService
    private val fileName = "saveFile_test.json"

    private fun saveDir(): File =
        File("${File("").absolutePath}/saves")

    @BeforeTest
    /**
    * Sets up the test environment before each test case.
    */
    fun setup() {
        root = RootService()
        saveDir().mkdirs()

        val file = File(saveDir(), fileName)
        if (file.exists()) file.delete()
    }

    @AfterTest
    /**
     * Cleans up by deleting the saved game.
     */
    fun cleanup() {
        val file = File(saveDir(), fileName)
        if (file.exists()) file.delete()
    }
    /**
     * Tests that a game can be saved and loaded afterwards.
     */
    @Test
    fun `game can be saved and loaded`() {
        root.gameSetupService.startNewGame(
            players = listOf(
                Player(
                    color = Color.RED,
                    playerType = PlayerType.LOCAL,
                    name = "A",
                    playedRegions = mutableListOf(),
                    hand = mutableListOf(),
                    selectedCard = null,
                    playedSanctuaries = mutableListOf()
                ),
                Player(
                    color = Color.BLUE,
                    playerType = PlayerType.LOCAL,
                    name = "B",
                    playedRegions = mutableListOf(),
                    hand = mutableListOf(),
                    selectedCard = null,
                    playedSanctuaries = mutableListOf()
                )
            ),
            advanced = false
        )


        assertDoesNotThrow {
            root.gameService.save(fileName)
        }

        val savedGame = checkNotNull(root.currentGame)
        root.currentGame = null


        assertDoesNotThrow {
            root.gameService.load(fileName)
        }


        val loadedGame = assertNotNull(root.currentGame)
        assertEquals(savedGame, loadedGame)
        assertNotSame(savedGame, loadedGame)
    }
    /**
     * Tests various states where calling a method will return an exception.
     */
    @Test
    fun `exceptions are thrown for invalid states`() {

        assertFailsWith<IllegalStateException> {
            root.gameService.save(fileName)
        }

        assertFailsWith<IllegalArgumentException> {
            root.gameService.load(fileName)
        }
    }
}


