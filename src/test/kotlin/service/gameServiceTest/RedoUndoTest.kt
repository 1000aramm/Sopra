package service.gameServiceTest

import entity.*
import service.*
import kotlin.test.*

/**
 * Tests undo and redo
 */
class RedoUndoTest {

    private lateinit var root: RootService
    private lateinit var testRefreshable: TestRefreshable

    @BeforeTest
    /** start with 2-players */
    fun setup() {
        root = RootService()
        testRefreshable = TestRefreshable()
        root.addRefreshable(testRefreshable)

        root.gameSetupService.startNewGame(
            players = listOf(
                Player(
                    color = Color.RED,
                    playerType = PlayerType.LOCAL,
                    name = "Player1",
                    playedRegions = mutableListOf(),
                    hand = mutableListOf(),
                    selectedCard = null,
                    playedSanctuaries = mutableListOf()
                ),
                Player(
                    color = Color.BLUE,
                    playerType = PlayerType.LOCAL,
                    name = "Player2",
                    playedRegions = mutableListOf(),
                    hand = mutableListOf(),
                    selectedCard = null,
                    playedSanctuaries = mutableListOf()
                )
            ),
            advanced = false
        )
        testRefreshable.reset()
    }

    /** undo reverts to previous state, redo restores it */
    @Test
    fun testUndoRedo() {
        val game = checkNotNull(root.currentGame) { "There is no current game" }
        val initialUndoSize = game.undoStack.size

        // save another state to undoStack
        game.undoStack.add(Memento(game.clone()))
        assertEquals(initialUndoSize + 1, game.undoStack.size)

        assertFalse(testRefreshable.refreshGameStateCalled)

        // run undo
        root.gameService.undo()

        // after undo, redoStack have an entry and refresh should be called
        val gameAfterUndo = checkNotNull(root.currentGame) { "After undo, game is null" }
        assertTrue(gameAfterUndo.redoStack.isNotEmpty())
        assertTrue(testRefreshable.refreshGameStateCalled)

        testRefreshable.reset()

        // run redo
        root.gameService.redo()

        // after redo, undoStack have an entry and refresh should be called
        val gameAfterRedo = checkNotNull(root.currentGame) { "After redo, game is null" }
        assertTrue(gameAfterRedo.undoStack.isNotEmpty())
        assertTrue(testRefreshable.refreshGameStateCalled)
    }

    /** undo and redo throw when no steps available */
    @Test
    fun testUndoRedoThrows() {
        val game = checkNotNull(root.currentGame) { "There is no current game" }

        // undo throws when no steps
        game.undoStack.clear()
        assertFailsWith<IllegalArgumentException> { root.gameService.undo() }

        // redo throws when no steps
        game.redoStack.clear()
        assertFailsWith<IllegalArgumentException> { root.gameService.redo() }
    }
}
