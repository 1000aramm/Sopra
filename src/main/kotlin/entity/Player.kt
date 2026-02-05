package entity

import kotlinx.serialization.Serializable
/**
 * Creates an instance of a [Player]
 *
 * @property color is chosen by Player on creation
 * @property playerType determines the kind of player
 * @property name is chosen by Player on creation
 * @property playedRegions list of regions played during the game
 * @property hand list of regions held by the player, able to be selected for playing
 * @property selectedCard single region card originally out of the player's hand
 * @property playedSanctuaries list of sanctuaries obtained during the game
 */
@Serializable
data class Player(
    val color: Color,
    val playerType: PlayerType,
    val name: String,
    val playedRegions: MutableList<RegionCard>,
    val hand: MutableList<RegionCard>,
    var selectedCard: RegionCard?,
    val playedSanctuaries: MutableList<SanctuaryCard>
){
    /**
     * Creates a deep copy of this Player and returns it.
     *
     * Changes to the returned Player will never impact this instance.
     *
     * @return A deep cloned copy of this player.
     */
    fun clone(): Player {
        val handCopy = hand.map { it.clone() }
        val playedRegionsCopy = playedRegions.map { it.clone() }
        val selectedCardCopy = selectedCard?.clone()
        val playedSanctuariesCopy = playedSanctuaries.map { it.clone() }

        val clone = Player(
            color,
            playerType,
            name,
            playedRegionsCopy.toMutableList(),
            handCopy.toMutableList(),
            selectedCardCopy,
            playedSanctuariesCopy.toMutableList()
        )
        return clone
    }
}
