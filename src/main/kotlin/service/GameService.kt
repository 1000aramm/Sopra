package service

import entity.Memento
import entity.FarawayGame
import entity.Player
import entity.PlayerType
import java.io.File
import entity.RegionCard
import kotlinx.serialization.json.Json
import kotlin.io.path.Path
import kotlin.io.path.createDirectories
import entity.*

/**
 * Service class that manages all game-related operations in the Faraway game.
 *
 * @param rootService The [RootService] that provides access to the overall game state and the other services.
 *
 * @see RootService
 * @see AbstractRefreshingService
 */
class GameService (private val rootService: RootService) : AbstractRefreshingService() {

    /**
     * Refills the selection field with region cards from the draw deck.
     *
     * This method implements the Faraway game rule where after all players have selected their cards
     * the last remaining card in the selection field is permanently removed from the game.
     * The selection field is then refilled with fresh cards from the region draw deck.
     *
     * The selection field will always contain exactly (number of players + 1) cards after this operation,
     * making sure each player has one card to choose from plus one card that will be discarded.
     *
     * @return The selection field containing (players.size + 1) region cards
     *
     * @throws IllegalStateException if no game is currently in progress
     */
    fun refillSelectionField():MutableList<RegionCard>{
        val game= checkNotNull(rootService.currentGame){"No game is currently running."}
        val neededCards = game.players.size + 1
        if(game.selectionField.isNotEmpty()){
            game.selectionField.clear()
        }
        repeat(neededCards){
            if(game.regionDrawDeck.isNotEmpty()){
                game.selectionField.add(game.regionDrawDeck.removeLast())
            }

        }
        return game.selectionField
    }
    /**
     * Reverts the game state to a previous valid state.
     *
     * Uses the undo stack (Memento pattern).
     * Disabled for network games.
     */
    fun undo() {
        val currentGame = checkNotNull(rootService.currentGame) { "No game is currently running." }
        require(!isNetworkGame()) {
            "Undo is disabled in network games."
        }
        require(currentGame.undoStack.isNotEmpty()) {
            "No undo steps available."
        }
        // 1) Aktuellen Zustand als Memento speichern in redoStack
        if (currentGame.undoStack.size > 1) {
            currentGame.redoStack.add(currentGame.undoStack.removeLast())
        }


        // 2) Zielspieler merken (Spieler, der aktuell dran ist)
        val targetPlayerColor = currentGame.players.first().color

        // 3) Undo-Schritte rückwärts, bis gleicher Spieler wieder dran ist
        while (currentGame.undoStack.isNotEmpty()) {

            val previousMemento = currentGame.undoStack.last()

            if (currentGame.undoStack.size > 1) {
                currentGame.undoStack.removeLast()
                // Memento zurück in redoStack
                currentGame.redoStack.add(previousMemento)
            }
            val newGame = previousMemento.gameState.clone()

            println("undoStack: " + currentGame.undoStack.size)

            val restoredFirstPlayer = newGame.players.first().color
            val reachedGameStart = currentGame.undoStack.size == 1




            if (restoredFirstPlayer == targetPlayerColor || reachedGameStart) {
                newGame.undoStack.addAll(currentGame.undoStack)
                newGame.redoStack.addAll(currentGame.redoStack)
                rootService.currentGame = newGame
                break
            }
        }
        onAllRefreshables {
            refreshGameState()
        }
    }
    /**
     * Re-applies a previously undone game state.
     *
     * Uses the redo stack (Memento pattern).
     * Disabled for network games.
     */
    fun redo() {
        val game = checkNotNull(rootService.currentGame) { "No game is currently running." }
        require(!isNetworkGame()) {
            "Redo is disabled in network games."
        }
        require(game.redoStack.isNotEmpty()) {
            "No redo steps available."
        }

        // 1) Aktuellen Zustand sichern in undoStack
        val previousMemento = game.redoStack.removeLast()

        game.undoStack.add(previousMemento)

        val newGame = previousMemento.gameState.clone()

        newGame.undoStack.addAll(game.undoStack)
        newGame.redoStack.addAll(game.redoStack)
        rootService.currentGame = newGame

        onAllRefreshables {
            refreshGameState()
        }
    }
    /**
     * Saves the current game state.
     *
     * Intended for local games only.
     * Disabled for network games.
     * @param fileName Name of the save file (e.g. "save1.json")
     */
    fun save(fileName: String) {
            require(!isNetworkGame()) {"saving is disabled in network games"}
            require(fileName.isNotBlank()) {"Save file name must not be empty."}
            val saveDir = Path("${File("").absolutePath}/saves").createDirectories().toFile()
            val saveFile = File(saveDir, fileName)
            val json = Json {
                allowStructuredMapKeys = true
                prettyPrint = true
            }
            saveFile.writeText(json.encodeToString(rootService.currentGame))
        }
    /**
     * Loads a previously saved game state from src/saves/<fileName>.
     *
     * @param fileName Name of the save file (e.g. "save1.dat")
     */
    fun load(fileName: String) {
        require(rootService.currentGame == null) { "Game is already in progress" }
        require(fileName.isNotBlank()) { "Save file name must not be empty." }
        val saveDir = Path("${File("").absolutePath}/saves").createDirectories().toFile()
        val saveFile = File(saveDir, fileName)
        require(saveFile.exists()) { "Save file does not exist: ${saveFile.path}" }
        val json = Json {
        allowStructuredMapKeys = true
        }
        rootService.currentGame =
        json.decodeFromString<FarawayGame>(saveFile.readText())
        onAllRefreshables { refreshGameState() }
    }
    /**
    * Checks whether the current game is a network game.
    *
    * @return true if the current game involves at least one network player,
    * otherwise false
    *
    * @throws IllegalStateException if no game is currently running
    */
    fun isNetworkGame(): Boolean {
        val game = checkNotNull(rootService.currentGame) { "No game is currently running." }
        return game.players.any { player -> player.playerType == PlayerType.NETWORK }
    }
    /**
     * Calculates the points for a player according to the official Faraway rules.
     *
     * Regions are evaluated from right to left (return journey).
     * Each card scores only if its quest condition is fulfilled
     * by previously revealed cards.
     *
     * Sanctuaries are evaluated after all regions.
     *
     * @param player the player whose score should be calculated
     * @return list of points per evaluated card, in scoring order
     */
    fun calculatePoints(player: Player): List<Int> {
        val pointsPerCard = mutableListOf<Int>()

        val evaluationCards = mutableListOf<Card>()
        evaluationCards.addAll(player.playedSanctuaries)

        // Evaluate regions from right to left
        val regionsInScoringOrder = player.playedRegions.asReversed()
        for (region in regionsInScoringOrder) {
            evaluationCards.add(region)

            val regionPoints = scoreRegion(region, evaluationCards)
            pointsPerCard.add(regionPoints)
        }

        // Evaluate sanctuaries after regions
        val totalSanctuaryPoints = scoreSanctuaries(player, evaluationCards)
        if (player.playedSanctuaries.isNotEmpty()) {
            pointsPerCard.add(totalSanctuaryPoints)
        }

        return pointsPerCard
    }
    /**
     * Checks if the game has ended.
     * 1. All players have played exactly 8 region cards
     * 2. All sanctuary cards have been played (sanctuary phase is complete)
     *
     * In the final round players only play sanctuary cards and skip drawing region cards.
     *
     * @return true if the game has ended, false otherwise
     */
    fun checkEndGame(): Boolean {
        val game = checkNotNull(rootService.currentGame) { "No game is currently running." }
        require(game.players.all { it.playedRegions.size == game.players.first().playedRegions.size }) {
            "Players have different amount of RegionCards played"
        }

        // doesn't have 8 region cards
        if (game.players.all { it.playedRegions.size != 8 }){
            return false
        }

        // all players checked, no one can select sanctuary - game has ended
        onAllRefreshables { refreshAfterEndGame() }
        return true
    }
    /**
     * Advances the turn to the next player.
     *
     * The method rotates the player order by moving the current player
     * (at index 0) to the end of the player list.
     *
     * After advancing the player, all registered refreshable views
     * are notified via [Refreshable.refreshAfterNextPlayer].
     *
     * @throws IllegalArgumentException if the player list is empty
     */
    fun nextPlayer() {
        val game = checkNotNull(rootService.currentGame)
        require(game.players.isNotEmpty()){"Player List is empty"}
        val currentFirstPlayer = game.players.removeAt(0)
        game.players.add(currentFirstPlayer)
        game.undoStack.add(Memento(game.clone()))
        onAllRefreshables {
            refreshAfterNextPlayer()
        }
    }


    private fun scoreRegion(region: RegionCard, evaluationCards: List<Card>): Int {
        if (!fulfillsQuestRequirement(evaluationCards, region.questRequirement)) {
            return 0
        }

        val quest = region.quest ?: return 0
        return scoreQuest(quest, evaluationCards)
    }

    private fun scoreSanctuaries(player: Player, evaluationCards: List<Card>): Int {
        var total = 0

        for (sanctuary in player.playedSanctuaries) {
            val quest = sanctuary.quest ?: continue
            total += scoreSanctuaryQuest(quest, evaluationCards)
        }

        return total
    }
    private fun scoreQuest(quest: Quest, evaluationCards: List<Card>): Int {
        return when (quest) {
            is Quest.ResourceQuest -> scoreResourceQuest(quest, evaluationCards)
            is Quest.BiomeQuest -> evaluationCards.count { it.biome in quest.biomes } * quest.points
            is Quest.ClueQuest -> countClues(evaluationCards) * quest.points
            is Quest.NightQuest -> countNightCards(evaluationCards) * quest.points
            is Quest.BiomeSetQuest -> countSetsOfFourDifferentBiomes(evaluationCards) * quest.points
            is Quest.NoQuest -> quest.points
        }
    }

    private fun scoreResourceQuest(quest: Quest.ResourceQuest, evaluationCards: List<Card>): Int {
        val requiredResources = quest.resource

        // Case A: exactly one required resource
        if (requiredResources.size == 1) {
            val resourceCount = countResources(evaluationCards, requiredResources.first())
            return resourceCount * quest.points
        }

        // Case B: two or more required resources
        return quest.points
    }

    private fun scoreSanctuaryQuest(quest: Quest, evaluationCards: List<Card>): Int {
        return when (quest) {
            is Quest.ClueQuest -> countClues(evaluationCards) * quest.points
            is Quest.NightQuest -> countNightCards(evaluationCards) * quest.points
            is Quest.BiomeQuest -> evaluationCards.count { it.biome in quest.biomes } * quest.points
            else -> quest.points
        }
    }

    private fun fulfillsQuestRequirement(evaluationCards: List<Card>, required: List<Resource>): Boolean {
        for (resource in required.distinct()) {
            val needed = required.count { it == resource }
            val available = countResources(evaluationCards, resource)

            if (available < needed) {
                return false
            }
        }
        return true
    }

    private fun countResources(cards: List<Card>, resource: Resource): Int {
        var count = 0
        for (card in cards) {
            for (cardResource in card.resource) {
                if (cardResource == resource) {
                    count++
                }
            }
        }
        return count
    }

    private fun countNightCards(cards: List<Card>): Int {
        var count = 0
        for (card in cards) {
            if (card.isNight) {
                count++
            }
        }
        return count
    }

    private fun countClues(cards: List<Card>): Int {
        var count = 0
        for (card in cards) {
            if (card.hasClue) {
                count++
            }
        }
        return count
    }

    private fun countSetsOfFourDifferentBiomes(evaluationCards: List<Card>): Int {
        val red = evaluationCards.count { it.biome == Biome.RED }
        val blue = evaluationCards.count { it.biome == Biome.BLUE }
        val yellow = evaluationCards.count { it.biome == Biome.YELLOW }
        val green = evaluationCards.count { it.biome == Biome.GREEN }

        return minOf(red, blue, yellow, green)
    }
}