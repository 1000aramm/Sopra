package service

import entity.*
import service.network.ConnectionState

/** Service class responsible for handling player actions during the game. */
class PlayerService(private val root: RootService) : AbstractRefreshingService() {

    /**
     * Finalizes the starting hand selection for all players. with the 3 RegionCards chosen in advanced mode.
     *
     * @param playerSelections List of Pairs containing all players and their selected region cards.
     *                         - The list contains 2-6 entries, depending on the player count.
     *                         - Each list must contain exactly 3 RegionCards.
     *
     * @throws IllegalStateException if no FarawayGame is running
     * @throws IllegalArgumentException if player count is invalid (not 2-6), player data is null/invalid,
     *                                  or duplicate RegionCards were selected
     */
    fun selectStartingHand(playerSelections: List<Pair<Player, List<RegionCard>>>) {
        val game = checkNotNull(root.currentGame) { "No FarawayGame instance is running" }

        require(playerSelections.size in 2..6) { "Invalid player count: must be between " +
                "2 and 6, but was ${playerSelections.size}" }
        require(playerSelections.all { it.second.size == 3 }) { "Each player must select exactly 3 region cards" }

        val allSelectedCards = playerSelections.flatMap { it.second }

        require(allSelectedCards.distinct().size == allSelectedCards.size) { "Duplicate RegionCards were selected" }

        // assign selected cards to players
        for ((player, selectedCards) in playerSelections) {
            val gamePlayer = game.players.find { it.name == player.name && it.color == player.color }
            requireNotNull(gamePlayer) { "Player ${player.name} not found in game" }

            gamePlayer.hand.addAll(selectedCards)
        }
        // remove all selected cards from the draw deck
        game.regionDrawDeck.removeAll(allSelectedCards)
        repeat(game.players.size*2) {
            game.regionDrawDeck.add(0, game.regionDrawDeck.removeLast())
        }
        if (root.gameService.isNetworkGame()) {
            root.gameService.refillSelectionField()
        }
        game.undoStack.add(Memento(game.clone()))
        onAllRefreshables { refreshAfterStartGame() }
    }


    /**
     * Handles the logic for a player selecting a Sanctuary card.
     *
     * This method calculates the candidate cards based on the player's clues (again), validates that the
     * selected sanctuary is among them, adds it to the player's played sanctuaries, and returns
     * the unselected cards to the bottom of the deck.
     *
     * @param sanctuary The specific SanctuaryCard selected by the player.
     *
     * @throws IllegalStateException if no FarawayGame is currently running or if the current player cannot select a
     *                               sanctuary.
     * @throws IllegalArgumentException if the selected card is not found in the drawn candidates.
     */
    fun selectSanctuary(sanctuary: SanctuaryCard) {
        val game = root.currentGame
        checkNotNull(game) { "Game was not found" }
        val player = game.players.first()
        val clues = countPlayerClues()
        val candidatesForSanctuary = game.sanctuaryDrawDeck.takeLast(clues + 1).toMutableList()
        // Check if card exists
        require(candidatesForSanctuary.contains(sanctuary)) {
            "No such card found"
        }
        game.sanctuaryDrawDeck.removeAll(candidatesForSanctuary)
        player.playedSanctuaries.add(sanctuary)
        candidatesForSanctuary.remove(sanctuary)
        // Add removed sanctuaries to the bottom of sanctuary draw deck
        game.sanctuaryDrawDeck.addAll(0, candidatesForSanctuary)

        if (root.gameService.isNetworkGame() &&
            player.playerType != PlayerType.NETWORK && player.playedRegions.size == 8) {
            root.networkService.sendPhaseTwoMessage(sanctuary,null)
        }
        game.undoStack.add(Memento(game.clone()))
        game.redoStack.clear()

        // RefreshPlaySanctuary
        onAllRefreshables { refreshPlaySanctuary(sanctuary) }

        // No nextPlayer() call because drawRegion follows immediately. Handled by GUI.
    }

    /**
     * Calculates the available Sanctuary cards for the current player based on their collected clues
     * and triggers a GUI update to display these candidates.
     *
     * The number of candidates is determined by the player's clue count plus one.
     * These cards are drawn from the top of the sanctuary deck (without removing them yet)
     * and presented to the player for selection in GUI via Refreshable.
     *
     * @throws IllegalStateException if no FarawayGame is currently running.
     * @see selectSanctuary
     */
    fun calculateCandidatesForSanctuary() {
        val game = root.currentGame
        checkNotNull(game) { "Game was not found" }

        val clues = countPlayerClues()
        val candidatesForSanctuary = game.sanctuaryDrawDeck.takeLast(clues + 1).toMutableList()
        onAllRefreshables { refreshSelectSanctuary(candidatesForSanctuary) }
    }

    /**
     * Calculates the total number of clues possessed by the current player.
     *
     * The count includes clues found on both the player's played RegionCards and SanctuaryCards.
     * This is used to determine how many additional cards are drawn during the Sanctuary Selection phase.
     *
     * @return The total count of clues as an Int.
     * @throws IllegalStateException if no FarawayGame is currently running.
     */
    fun countPlayerClues() : Int{
        val game = checkNotNull(root.currentGame) {"game was not found"}
        val player = game.players.first()
        return  player.playedSanctuaries.map { if(it.hasClue) 1 else 0 }.sum() +
                player.playedRegions.map { if (it.hasClue) 1 else 0 }.sum()


    }

    /**
     * Determines whether the current player has the right to select a new Sanctuary card.
     *
     * This right is calculated by counting how many times the exploration duration of a played region
     * exceeds that of the previous played region (across all played regions), and checking if this total
     * is greater than the number of already collected sanctuaries.
     *
     * @return True if the player has earned a sanctuary selection that is not yet fulfilled, false otherwise.
     * @throws IllegalStateException if no FarawayGame is currently running.
     */
    fun canSelectSanctuary() {
        val game = checkNotNull(root.currentGame)
        val player = game.players.first()


        if (player.playedRegions.size > 1
            && player.playedRegions.last().duration > player.playedRegions[player.playedRegions.size-2].duration) {
            calculateCandidatesForSanctuary()
        } else {
            if (root.gameService.isNetworkGame() &&
                player.playerType != PlayerType.NETWORK && player.playedRegions.size == 8) {
                root.networkService.sendPhaseTwoMessage(null,null)
            }
            onAllRefreshables {
                refreshSelectSanctuary(mutableListOf())
            }
        }
    }

    /**
     * Plays a RegionCard from a Player's hand. The card is added to selectedCard (hidden)
     * until all players have selected, then all cards are revealed and played simultaneously.
     *
     * @param region The RegionCard selected by the Player from their hand.
     *
     * @throws IllegalStateException if no FarawayGame instance is running, if the player already has 8 played regions,
     *                               or if the player already selected a card this round
     * @throws IllegalArgumentException if the RegionCard is not in any player's hand
     */
    fun playRegion(region: RegionCard) {
        val game = checkNotNull(root.currentGame) { "No FarawayGame instance is running" }

        println(game.players.first().name)
        // the current player is always the first player in the list (current turn)
        val currentPlayer = game.players.first()
        check(currentPlayer.playedRegions.size < 8) { "Player ${currentPlayer.name} already has 8 played " +
                "regions" }
        check(currentPlayer.selectedCard == null) { "Player ${currentPlayer.name} has already selected a card " +
                "this round" }

        // currentPlayer selects a card
        require(currentPlayer.hand.contains(region)) { "RegionCard is not contained in the current player's hand" }
        currentPlayer.selectedCard = region

        game.redoStack.clear()

        if (root.gameService.isNetworkGame() && currentPlayer.playerType != PlayerType.NETWORK) {
            root.networkService.sendSelectedRegionCardMessage(region)
        } else if (currentPlayer.playerType == PlayerType.NETWORK) {
            println("[PlayerService] NetworkPlayer plays their selected Region Card")
        }

        if (game.players.all { it.selectedCard != null }) {
            // remove selected cards from hands and play them
            for (player in game.players) {
                val selected = checkNotNull(player.selectedCard)
                player.hand.remove(selected)
                player.playedRegions.add(selected)
                player.selectedCard = null
            }
            // reorder players by duration
            game.players.sortBy { it.playedRegions.last().duration }

            if (root.gameService.isNetworkGame()) {
                if (game.players.first().playerType != PlayerType.NETWORK) {
                    root.networkService.updateConnectionState(ConnectionState.PLAYING_PHASE_TWO)
                } else {
                    root.networkService.updateConnectionState(ConnectionState.PLAYING_WAITING_FOR_OPPONENT_PHASE_TWO)
                }
            }
            game.undoStack.add(Memento(game.clone()))
            onAllRefreshables {
                refreshPlayRegion()
                refreshAfterNextPlayer()
            }
        } else {
            root.gameService.nextPlayer()
            if (root.gameService.isNetworkGame()) {
                if (game.players.first().playerType != PlayerType.NETWORK) {
                    root.networkService.updateConnectionState(ConnectionState.PLAYING_SELECT_REGION_CARD)
                } else {
                    root.networkService.updateConnectionState(ConnectionState.PLAYING_WAITING_FOR_OPPONENT_REGION_CARD)
                }
            }
        }
    }

    /**
     * Draws the selected region card from the selection field to player's hand.
     * Checks if the player is allowed to draw a region and if it's in the selection field.
     * Also checks if all players have drawn a card and calls refillSelectionField if so.
     *
     *
     * @param region The specific RegionCard selected by the player to draw.
     *
     * @throws IllegalStateException if no game is running or if the player has already drawn a region (hand size == 3).
     * @throws IllegalArgumentException if the selected region is not found in the selection field.
     */
    fun drawRegion(region: RegionCard){
        val game = checkNotNull(root.currentGame) { "Game was not found" }
        val player = game.players.first()

        game.redoStack.clear()

        // Check canDrawRegion
        val canDrawRegion = player.hand.size < 3
        check(canDrawRegion) { "Player ${player.name} has already drawn a region" }

        // Require region in selectionField
        require(game.selectionField.contains(region)){ "Selected region not found in selection field." }

        // Move region from selectionField to player's hand
        player.hand.add(region)
        game.selectionField.remove(region)

        if (root.gameService.isNetworkGame() && player.playerType != PlayerType.NETWORK) {
            var lastSanctuary: SanctuaryCard? = null
            if (player.playedRegions.size > 1
                && player.playedRegions.last().duration > player.playedRegions[player.playedRegions.size-2].duration) {
                lastSanctuary = player.playedSanctuaries.last()
            }
            root.networkService.sendPhaseTwoMessage(lastSanctuary, region)
        }
        game.undoStack.add(Memento(game.clone()))
        game.redoStack.clear()

        onAllRefreshables {
            refreshDrawRegion()
        }

        // Players with < 3 cards in hand are still in the exploration phase and need to draw a region card
        val isExplorationPhaseFinished = game.players.none { it.hand.size < 3 }
        if (isExplorationPhaseFinished && game.players.first().playedRegions.size < 8) {
            root.gameService.refillSelectionField()
            root.gameService.nextPlayer()
            // End of the round (last player has drawn a region card)
            if (root.gameService.isNetworkGame()) {
                if (game.players.first().playerType != PlayerType.NETWORK) {
                    root.networkService.updateConnectionState(ConnectionState.PLAYING_SELECT_REGION_CARD)
                } else {
                    root.networkService.updateConnectionState(ConnectionState.PLAYING_WAITING_FOR_OPPONENT_REGION_CARD)
                }
            }
        } else {
            root.gameService.nextPlayer()
            if (root.gameService.isNetworkGame()) {
                if (game.players.first().playerType != PlayerType.NETWORK) {
                    root.networkService.updateConnectionState(ConnectionState.PLAYING_PHASE_TWO)
                } else {
                    root.networkService.updateConnectionState(ConnectionState.PLAYING_WAITING_FOR_OPPONENT_PHASE_TWO)
                }
            }
        }
    }
}