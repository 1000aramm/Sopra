package entity

import kotlinx.serialization.Serializable
/**
 * Creates an instance of a Card with multiple properties:
 *
 * @param isNight determines if card counts for a [Quest.NightQuest]
 * @param hasClue determines if card enables drawing one more sanctuary
 * @param biome determines color
 * @param resource list of resources granted
 * @param quest possible quest to earn points
 * @param id unique for each card
 */
@Serializable
sealed class Card {
    abstract val isNight: Boolean
    abstract val hasClue: Boolean
    abstract val biome: Biome
    abstract val resource: List<Resource>
    abstract val quest: Quest?
    abstract val id : Int
}