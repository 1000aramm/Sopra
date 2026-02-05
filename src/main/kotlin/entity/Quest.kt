package entity

import kotlinx.serialization.Serializable
/**
 * Sealed class including all subtypes of a [Quest]
 *
 * @property points determining how many points are granted when the quest is fulfilled
 */
@Serializable
sealed class Quest {
    abstract val points: Int
    /**
     * Grants points for each occurrence of the [Resource] within the resource property
     *
     * @property resource list of all resources granting points
     * @param points granted for each resource owned on opened cards matching any element in [resource]
     */
    @Serializable
    data class ResourceQuest(
        val resource: List<Resource>,
        override val points: Int
    ) : Quest()
    /**
     * Grants points for each occurrence of the [Biome] within the biomes property
     *
     * @property biomes list of all biomes granting points
     * @param points granted for each opened biome matching any element in [biomes]
     */
    @Serializable
    data class BiomeQuest(
        val biomes: List<Biome>,
        override val points: Int
    ) : Quest()
    /**
     * Grants points for each occurrence of a clue on a Card
     *
     * @param points granted for each clue on an open card
     */
    @Serializable
    data class ClueQuest(
        override val points: Int
    ) : Quest()
    /**
     * Grants points for each set of four different biomes on opened cards
     *
     * @param points granted for each set of biomes
     */
    @Serializable
    data class BiomeSetQuest(
        override val points: Int
    ) : Quest()
    /**
     * Grants points for each card containing the night symbol
     *
     * @param points granted for each night card
     */
    @Serializable
    data class NightQuest(
        override val points: Int
    ) : Quest()
    /**
     * Grants points for fulfilling requirement
     *
     * @param points granted
     */
    @Serializable
    data class NoQuest(
        override val points: Int
    ) : Quest()
}
