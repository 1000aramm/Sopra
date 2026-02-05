package entity

import kotlinx.serialization.Serializable
/**
 * Creates an instance of a [SanctuaryCard] containing all properties of a [Card]
 *
 * @param isNight determines if card counts for a [Quest.NightQuest]
 * @param hasClue determines if card enables drawing one more sanctuary
 * @param biome determines color
 * @param resource list of resources granted
 * @param quest possible quest to earn points
 * @param id unique for each card
 */
@Serializable
data class SanctuaryCard(
    override val isNight: Boolean,
    override val hasClue: Boolean,
    override val biome: Biome,
    override val resource: List<Resource>,
    override val quest: Quest?,
    override val id: Int
) : Card() {
    /**
     * Creates a deep copy of this Sanctuary card and returns it.
     *
     * @return A deep cloned copy of this card.
     */
    fun clone(): SanctuaryCard {
        return SanctuaryCard(isNight, hasClue, biome, resource.toList(), quest, id)
    }
}