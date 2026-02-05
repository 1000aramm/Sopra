package entity
import kotlinx.serialization.Serializable
/**
 * Creates an instance of a [FarawayGame] containing all entities needed to play a game of FarAway
 *
 * @property sanctuaryDrawDeck stack containing all cards able to be drawn by [players]
 * @property regionDrawDeck stack containing all cards able to be laid open within [selectionField]
 * @property selectionField list of all cards laid open for [players] to be drawn
 * @property players list of all [Player] objects participating in the game
 * @property undoStack stack of all previously taken actions each saved within a [Memento]
 * @property redoStack stack of all future actions each saved within a [Memento]
 */
@Serializable
data class FarawayGame(
    val sanctuaryDrawDeck: MutableList<SanctuaryCard>,
    val regionDrawDeck: MutableList<RegionCard>,
    val selectionField: MutableList<RegionCard>,
    val players: MutableList<Player>,
    val undoStack: MutableList<Memento>,
    val redoStack: MutableList<Memento>
){
    /**
     * creates a deep copy of this FarawayGame and returns it.
     *
     * changes to the returned FarawayGame will never impact this instance.
     * Note: undoStack and redoStack are not copied (initialized as empty).
     *
     * @return A deep cloned copy of this game state.
     */
    fun clone(): FarawayGame {
        val sanctuaryDeckCopy = sanctuaryDrawDeck.map { it.clone() }
        val regionDeckCopy = regionDrawDeck.map { it.clone() }
        val selectionFieldCopy = selectionField.map { it.clone() }
        val playersCopy = players.map { it.clone() }

        val clone = FarawayGame(
            sanctuaryDeckCopy.toMutableList(),
            regionDeckCopy.toMutableList(),
            selectionFieldCopy.toMutableList(),
            playersCopy.toMutableList(),
            mutableListOf(),
            mutableListOf()
        )


        return clone
    }






}