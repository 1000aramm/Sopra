package entity
import kotlinx.serialization.Serializable
/**
 * Creates an instance of a [Memento], which is a simple copy of a game state of a [FarawayGame]
 *
 * @property gameState copy of a [FarawayGame] instance capturing the current turn
 */
@Serializable
data class Memento(
    val gameState: FarawayGame
)
