package entity

import kotlinx.serialization.Serializable
/**
 * Creates an instance of a [RegionCard] containing all properties of a [Card], a duration and a quest requirement
 *
 * @param isNight determines if card counts for a [Quest.NightQuest]
 * @param hasClue determines if card enables drawing one more sanctuary
 * @param biome determines color
 * @param resource list of resources granted
 * @param quest possible quest to earn points
 * @param id unique for each card
 * @property duration determining if a sanctuary can be selected in round two
 * @property questRequirement list of resources needed to be owned to activate the quest
 */
@Serializable
data class RegionCard(
    override val isNight: Boolean,
    override val hasClue: Boolean,
    override val biome: Biome,
    override val resource: List<Resource>,
    override val quest: Quest?,
    override val id: Int,
    val duration: Int,
    val questRequirement: List<Resource>
) : Card() {
    /**
     * Creates a deep copy of this Region card and returns it.
     *
     *
     *
     * @return A deep cloned copy of this card.
     */
    fun clone(): RegionCard {
        return RegionCard(isNight, hasClue, biome, resource.toList(), quest, id, duration, questRequirement.toList())
    }
}
