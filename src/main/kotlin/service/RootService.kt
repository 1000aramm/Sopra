package service

import entity.FarawayGame
import service.network.NetworkService


/**
 * The root service class is responsible for managing services and the entity layer reference.
 * This class acts as a central hub for every other service within the application.
 */
class RootService{
    /**
     * A reference to the [GameService] attached to this [RootService].
     *
     * @see GameService
     */
    val gameService = GameService(this)

    /**
     * A reference to the [GameSetupService] attached to this [RootService].
     *
     * @see GameSetupService
     */
    val gameSetupService = GameSetupService(this)
    /**
     * A reference to the [BotService] attached to this [RootService].
     *
     * @see BotService
     */
    val botService = BotService(this)
    /**
     * A reference to the [PlayerService] attached to this [RootService].
     *
     * @see PlayerService
     */
    val playerService = PlayerService(this)
    /**
     * A reference to the [NetworkService] attached to this [RootService].
     *
     * @see NetworkService
     */
    val networkService = NetworkService(this)
    /**
     * The currently active game. Can be `null`, if no game has started yet or after a game has finished.
     */
    var currentGame: FarawayGame? = null
    /**
     * Adds the provided [newRefreshable] to all [AbstractRefreshingService]s connected to this [RootService].
     *
     * @param newRefreshable The [Refreshable] that should be added.
     *
     * @see addRefreshables
     * @see Refreshable
     * @see AbstractRefreshingService
     */
    fun addRefreshable(newRefreshable: Refreshable) {
        gameService.addRefreshable(newRefreshable)
        playerService.addRefreshable(newRefreshable)
        gameSetupService.addRefreshable(newRefreshable)
        networkService.addRefreshable(newRefreshable)
        botService.addRefreshable(newRefreshable)

    }
    /**
     * Adds each of the provided [newRefreshables] to all [AbstractRefreshingService]s
     * connected to this [RootService].
     *
     * @param newRefreshables The [Refreshable]s that should be added.
     *
     * @see addRefreshable
     * @see Refreshable
     * @see AbstractRefreshingService
     */
    fun addRefreshables(vararg newRefreshables: Refreshable) {
        newRefreshables.forEach { addRefreshable(it) }
    }
}