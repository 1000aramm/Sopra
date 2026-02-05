package service

import entity.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.DisplayName
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Comprehensive test class for GameService.calculatePoints()
 * Based on official Faraway rules
 *
 */
class CalculatePointsTest {

    private lateinit var gameService: GameService
    private lateinit var player: Player

    /**
    * Sets up the test environment before each test case.
    */
    @BeforeEach
    fun setUp() {
        val rootService = RootService()
        gameService = rootService.gameService
        player = Player(
            color = Color.RED,
            playerType = PlayerType.LOCAL,
            name = "TestPlayer",
            playedRegions = mutableListOf(),
            hand = mutableListOf(),
            selectedCard = null,
            playedSanctuaries = mutableListOf()
        )
    }

    // Helper to create RegionCard
    private fun createRegion(
        duration: Int,
        biome: Biome,
        resources: List<Resource> = emptyList(),
        isNight: Boolean = false,
        hasClue: Boolean = false,
        quest: Quest? = null,
        questRequirement: List<Resource> = emptyList()
    ) = RegionCard(
        isNight,
        hasClue,
        biome,
        resources,
        quest,
        id=0,
        duration,
        questRequirement
    )

    // Helper to create SanctuaryCard
    private fun createSanctuary(
        biome: Biome = Biome.GRAY,
        resources: List<Resource> = emptyList(),
        isNight: Boolean = false,
        hasClue: Boolean = false,
        quest: Quest? = null
    ) = SanctuaryCard(isNight, hasClue, biome, resources, quest, id= 0)

    @Nested
    @DisplayName("NoQuest Tests")
    /**
    * Contains tests for NoQuest scoring behavior.
    *
    */
    inner class NoQuestTests {
        @Test
        /**
        * Verifies that a single NoQuest region card
        * always awards its fixed point value.
        */

        fun `NoQuest gives fixed points`() {
            player.playedRegions.add(createRegion(1, Biome.RED, quest = Quest.NoQuest(19)))
            assertEquals(listOf(19), gameService.calculatePoints(player))
        }

        @Test
        /**
        * Verifies that multiple NoQuest region cards
        * are scored in right to left evaluation order.
        */

        fun `multiple NoQuest regions scored right to left`() {
            player.playedRegions.addAll(listOf(
                createRegion(1, Biome.RED, quest = Quest.NoQuest(10)),
                createRegion(2, Biome.BLUE, quest = Quest.NoQuest(15)),
                createRegion(3, Biome.GREEN, quest = Quest.NoQuest(5))
            ))
            assertEquals(listOf(5, 15, 10), gameService.calculatePoints(player))
        }
    }

    @Nested
    @DisplayName("ResourceQuest Single Resource Tests")
    /**
    * Contains tests for ResourceQuest scoring with a single required resource.
    */
    inner class SingleResourceTests {
        @Test
        /**
        * Verifies that a single resource PLANT quest
        * correctly multiplies points by the number of PLANT resources.
        */
        fun `PLANT quest 3 points each`() {
            player.playedRegions.add(createRegion(1, Biome.GREEN,
                listOf(Resource.PLANT, Resource.PLANT),
                quest = Quest.ResourceQuest(listOf(Resource.PLANT), 3)))
            assertEquals(listOf(6), gameService.calculatePoints(player))
        }
    }

    @Nested
    @DisplayName("ResourceQuest Condition Tests")
    /**
    * Contains tests for ResourceQuest condition handling.
    *
    */
    inner class ConditionTests {
        @Test
        /**
        * Verifies that a ResourceQuest awards points when all required
        * resources are present on the same region card.
        */
        fun `condition met all resources present`() {
            player.playedRegions.add(createRegion(1, Biome.RED,
                listOf(Resource.MINERAL, Resource.PLANT),
                quest = Quest.ResourceQuest(listOf(Resource.MINERAL, Resource.PLANT), 12),
                questRequirement = listOf(Resource.MINERAL, Resource.PLANT)))
            assertEquals(listOf(12), gameService.calculatePoints(player))
        }
        @Test
        /**
        * Verifies that a ResourceQuest awards zero points
        * if at least one required resource is missing.
        */
        fun `condition NOT met missing resource gives 0`() {
            player.playedRegions.add(createRegion(1, Biome.RED,
                listOf(Resource.MINERAL, Resource.PLANT),
                quest = Quest.ResourceQuest(listOf(Resource.MINERAL, Resource.PLANT, Resource.ANIMAL), 15),
                questRequirement = listOf(Resource.MINERAL, Resource.PLANT, Resource.ANIMAL)))
            assertEquals(listOf(0), gameService.calculatePoints(player))
        }
        @Test
        /**
        * Verifies that required resources for a ResourceQuest
        * can be fulfilled across multiple region cards.
        */
        fun `condition met across multiple cards`() {
            player.playedRegions.addAll(listOf(
                createRegion(1, Biome.RED, listOf(Resource.PLANT),
                    quest = Quest.ResourceQuest(listOf(Resource.MINERAL, Resource.PLANT), 12),
                    questRequirement = listOf(Resource.MINERAL, Resource.PLANT)),
                createRegion(2, Biome.BLUE, listOf(Resource.MINERAL), quest = Quest.NoQuest(0))
            ))
            assertEquals(listOf(0, 12), gameService.calculatePoints(player))
        }
        @Test
        /**
        * Verifies that resources provided by sanctuaries
        * are considered when checking ResourceQuest conditions.
        */
        fun `condition met with sanctuary resources`() {
            player.playedRegions.add(createRegion(1, Biome.RED, listOf(Resource.MINERAL),
                quest = Quest.ResourceQuest(listOf(Resource.MINERAL, Resource.ANIMAL), 10),
                questRequirement = listOf(Resource.MINERAL, Resource.ANIMAL)))
            player.playedSanctuaries.add(createSanctuary(resources = listOf(Resource.ANIMAL)))
            assertEquals(listOf(10, 0), gameService.calculatePoints(player))
        }
    }

    @Nested
    @DisplayName("BiomeQuest Tests")
    /**
    * Contains tests for the BiomeQuest scoring logic.
    *
    */
    inner class BiomeQuestTests {
        @Test
        /**
        * Verifies that a BiomeQuest counts all revealed region cards
        * matching the required biome.
        */
        fun `counts biomes of revealed cards`() {
            player.playedRegions.addAll(listOf(
                createRegion(1, Biome.GREEN, quest = Quest.BiomeQuest(listOf(Biome.GREEN), 4)),
                createRegion(2, Biome.GREEN, quest = Quest.NoQuest(0)),
                createRegion(3, Biome.RED, quest = Quest.NoQuest(0))
            ))

            assertEquals(listOf(0, 0, 8), gameService.calculatePoints(player))
        }
        @Test
        /**
        * Verifies that a sanctuary with a non gray biome is included
        * when counting biomes for a BiomeQuest.
        */
        fun `colored sanctuary counts as biome`() {
            player.playedRegions.add(createRegion(1, Biome.GREEN,
                quest = Quest.BiomeQuest(listOf(Biome.GREEN), 4)))
            player.playedSanctuaries.add(createSanctuary(biome = Biome.GREEN))
            assertEquals(listOf(8, 0), gameService.calculatePoints(player))
        }
        @Test
        /**
        * Verifies that a BiomeQuest can count multiple biome types
        * together when calculating the score.
        */
        fun `multiple biomes combined`() {
            player.playedRegions.addAll(listOf(
                createRegion(1, Biome.RED, quest = Quest.BiomeQuest(listOf(Biome.RED, Biome.BLUE), 2)),
                createRegion(2, Biome.RED, quest = Quest.NoQuest(0)),
                createRegion(3, Biome.BLUE, quest = Quest.NoQuest(0)),
                createRegion(4, Biome.BLUE, quest = Quest.NoQuest(0))
            ))
            assertEquals(listOf(0, 0, 0, 8), gameService.calculatePoints(player))
        }
    }


    @Nested
    @DisplayName("BiomeSetQuest Tests")
    /**
    * Contains tests for the BiomeSetQuest scoring logic.
    *
    */
    inner class BiomeSetQuestTests {
        @Test
        /**
        * Verifies that exactly one complete set of four different biomes
        * yields the expected number of points.
        */
        fun `complete set of 4 biomes gives 10 points`() {
            player.playedRegions.addAll(listOf(
                createRegion(1, Biome.RED, quest = Quest.BiomeSetQuest(10)),
                createRegion(2, Biome.BLUE, quest = Quest.NoQuest(0)),
                createRegion(3, Biome.GREEN, quest = Quest.NoQuest(0)),
                createRegion(4, Biome.YELLOW, quest = Quest.NoQuest(0))
            ))
            assertEquals(listOf(0, 0, 0, 10), gameService.calculatePoints(player))
        }
        @Test
        /**
        * Verifies that two disjoint complete biome sets are detected
        * and scored correctly.
        */
        fun `two complete sets gives 20 points`() {
            player.playedRegions.addAll(listOf(
                createRegion(1, Biome.RED, quest = Quest.BiomeSetQuest(10)),
                createRegion(2, Biome.RED, quest = Quest.NoQuest(0)),
                createRegion(3, Biome.BLUE, quest = Quest.NoQuest(0)),
                createRegion(4, Biome.BLUE, quest = Quest.NoQuest(0)),
                createRegion(5, Biome.GREEN, quest = Quest.NoQuest(0)),
                createRegion(6, Biome.GREEN, quest = Quest.NoQuest(0)),
                createRegion(7, Biome.YELLOW, quest = Quest.NoQuest(0)),
                createRegion(8, Biome.YELLOW, quest = Quest.NoQuest(0))
            ))
            assertEquals(20, gameService.calculatePoints(player).last())
        }
        @Test
        /**
        * Verifies that a sanctuary with a non gray biome can complete
        * a missing biome and thus complete a biome set.
        */
        fun `colored sanctuary DOES complete the set`() {
            player.playedRegions.addAll(listOf(
                createRegion(1, Biome.RED, quest = Quest.BiomeSetQuest(10)),
                createRegion(2, Biome.BLUE, quest = Quest.NoQuest(0)),
                createRegion(3, Biome.GREEN, quest = Quest.NoQuest(0))
            ))
            player.playedSanctuaries.add(createSanctuary(biome = Biome.YELLOW))
            val points = gameService.calculatePoints(player)
            assertEquals(10, points[points.size - 2])
            assertEquals(listOf(0, 0, 10, 0), gameService.calculatePoints(player))

        }
    }



    @Nested
    @DisplayName("NightQuest Tests")
    /**
    * Contains tests for the NightQuest scoring logic.
    *
    */
    inner class NightQuestTests {
        @Test
        /**
        * Verifies that a NightQuest counts all visible night region cards
        * that have been evaluated before the quest is scored.
        */
        fun `counts night cards`() {
            player.playedRegions.addAll(listOf(
                createRegion(1, Biome.RED, isNight = true, quest = Quest.NightQuest(4)),
                createRegion(2, Biome.BLUE, isNight = true, quest = Quest.NoQuest(0)),
                createRegion(3, Biome.GREEN, isNight = false, quest = Quest.NoQuest(0))
            ))
            assertEquals(listOf(0, 0, 8), gameService.calculatePoints(player))
        }
        @Test
        /**
        * Verifies that night cards on sanctuary cards are included
        * when calculating NightQuest scores.
        */
        fun `night sanctuary counts`() {
            player.playedRegions.add(createRegion(1, Biome.RED, isNight = true, quest = Quest.NightQuest(4)))
            player.playedSanctuaries.add(createSanctuary(isNight = true))
            assertEquals(listOf(8, 0), gameService.calculatePoints(player))
        }

    }


    @Nested
    @DisplayName("ClueQuest Tests")
    /**
    * Contains tests for the ClueQuest scoring logic.
    *
    */
    inner class ClueQuestTests {
        @Test
        /**
        * Verifies that a ClueQuest counts all visible clue symbols
        * from previously evaluated region cards.
        */
        fun `counts clue symbols`() {
            player.playedRegions.addAll(listOf(
                createRegion(1, Biome.RED, hasClue = true, quest = Quest.ClueQuest(1)),
                createRegion(2, Biome.BLUE, hasClue = true, quest = Quest.NoQuest(0)),
                createRegion(3, Biome.GREEN, hasClue = true, quest = Quest.NoQuest(0))
            ))
            assertEquals(listOf(0, 0, 3), gameService.calculatePoints(player))
        }
        /**
        * Verifies that clue symbols on sanctuary cards are included
        * when calculating ClueQuest scores.
        */
        @Test
        fun `sanctuary clues count`() {
            player.playedRegions.add(createRegion(1, Biome.RED, hasClue = true, quest = Quest.ClueQuest(1)))
            player.playedSanctuaries.add(createSanctuary(hasClue = true))
            assertEquals(listOf(2, 0), gameService.calculatePoints(player))
        }
    }



    @Nested
    @DisplayName("Sanctuary Scoring Tests")
    /**
    * Contains tests related to sanctuary scoring behavior.
    *
    */
    inner class SanctuaryTests {
        @Test
        /**
        * Verifies that sanctuary scores are evaluated only after
        * all region cards have been scored.
        */
        fun `sanctuaries scored after regions`() {
            player.playedRegions.addAll(listOf(
                createRegion(1, Biome.RED, quest = Quest.NoQuest(5)),
                createRegion(2, Biome.BLUE, quest = Quest.NoQuest(10))
            ))
            player.playedSanctuaries.add(createSanctuary(quest = Quest.NoQuest(3)))
            assertEquals(listOf(10, 5, 3), gameService.calculatePoints(player))
        }


        @Test
        /**
        * Verifies that a sanctuary card without a quest
        * contributes zero points to the final score.
        */

        fun `sanctuary without quest gives 0`() {
            player.playedRegions.add(createRegion(1, Biome.RED, quest = Quest.NoQuest(10)))
            player.playedSanctuaries.add(createSanctuary(quest = null))
            assertEquals(listOf(10, 0), gameService.calculatePoints(player))
        }
    }




    @Nested
    @DisplayName("Full Game Tests")
    /**
    * Contains tests that simulate a complete game flow.
    *
    */
    inner class FullGameTests {
        @Test
        /**
        * Verifies that a player with eight regions and at least one sanctuary
        * receives exactly one additional score entry for aggregated sanctuary points.
        */

        fun `8 regions + 2 sanctuaries returns 9 scores`() {
            for (i in 1..8) {
                player.playedRegions.add(createRegion(i, Biome.RED, quest = Quest.NoQuest(i)))
            }
            player.playedSanctuaries.addAll(listOf(
                createSanctuary(quest = Quest.NoQuest(1)),
                createSanctuary(quest = Quest.NoQuest(2))
            ))
            val points = gameService.calculatePoints(player)
            assertEquals(9, points.size)
            assertTrue(points.all { it >= 0 })
        }


        @Test
        /**
        * Verifies that the total score equals the sum of all region scores
        * and the sanctuary score.
        */

        fun `total points calculation`() {
            player.playedRegions.addAll(listOf(
                createRegion(1, Biome.RED, quest = Quest.NoQuest(10)),
                createRegion(2, Biome.BLUE, quest = Quest.NoQuest(15))
            ))
            player.playedSanctuaries.add(createSanctuary(quest = Quest.NoQuest(5)))
            assertEquals(30, gameService.calculatePoints(player).sum())
        }
        @Test
        /**
        * Verifies correct scoring for a complete game state with eight regions
        * and four sanctuaries using mixed quest types and requirements.
        */
        fun `real game example  full 8 regions + 4 sanctuaries`() {
            val sanctuary1 = createSanctuary(biome = Biome.YELLOW, hasClue = true)
            val sanctuary2 = createSanctuary(biome = Biome.GREEN, resources = listOf(Resource.ANIMAL))
            val sanctuary3 = createSanctuary(biome = Biome.RED, resources = listOf(Resource.ANIMAL))
            val sanctuary4 = createSanctuary(biome = Biome.GRAY,
                quest = Quest.BiomeQuest(listOf(Biome.GREEN, Biome.RED), 1))
            val region1 = createRegion(duration = 52, biome = Biome.RED, isNight = false, hasClue = false,
                resources = emptyList(),
                quest = Quest.ResourceQuest(listOf(Resource.ANIMAL), 4),
                questRequirement = listOf(Resource.MINERAL, Resource.MINERAL, Resource.MINERAL))
            val region2 = createRegion(duration = 24, biome = Biome.BLUE, isNight = true, hasClue = false,
                resources = listOf(Resource.MINERAL),
                quest = Quest.NightQuest(2),
                questRequirement = listOf(Resource.ANIMAL))
            val region3 = createRegion(duration = 38, biome = Biome.GREEN, isNight = true, hasClue = false,
                resources = listOf(Resource.MINERAL),
                quest = Quest.ClueQuest(3),
                questRequirement = listOf(Resource.ANIMAL, Resource.PLANT))
            val region4 = createRegion(duration = 59, biome = Biome.YELLOW, isNight = false, hasClue = true,
                resources = emptyList(),
                quest = Quest.BiomeQuest(listOf(Biome.YELLOW , Biome.RED),3),
                questRequirement = listOf(Resource.ANIMAL, Resource.ANIMAL, Resource.ANIMAL, Resource.MINERAL))
            val region5 = createRegion(duration = 32, biome = Biome.RED, isNight = true, hasClue = false,
                resources = listOf(Resource.MINERAL, Resource.ANIMAL),
                quest = Quest.NoQuest(7),
                questRequirement = listOf(Resource.MINERAL, Resource.MINERAL, Resource.MINERAL))
            val region6 = createRegion(duration = 39, biome = Biome.RED, isNight = true, hasClue = false,
                resources = listOf(Resource.MINERAL, Resource.PLANT),
                quest = Quest.NoQuest(9) ,
                questRequirement = listOf(Resource.ANIMAL, Resource.ANIMAL))
            val region7 = createRegion(duration = 3, biome = Biome.GREEN, isNight = false, hasClue = false,
                resources = emptyList(),
                quest = Quest.NoQuest(4))
            val region8 = createRegion(duration = 8, biome = Biome.GREEN, isNight = false, hasClue = true,
                resources = listOf(Resource.ANIMAL),
                quest = null)
            player.playedRegions.addAll(listOf(region1, region2, region3, region4, region5, region6, region7, region8))
            player.playedSanctuaries.addAll(listOf(sanctuary1, sanctuary2, sanctuary3, sanctuary4))
            val points = gameService.calculatePoints(player)
            assertEquals(listOf(0, 4, 9, 0, 15, 9, 8, 16, 8), points)
            assertEquals(69, points.sum())
        }
        @Test
        /**
        * Verifies correct scoring for a complete game state with eight regions
        * and four sanctuaries using mixed quest types and requirements.
        */
        fun `real game example 3  multiset requirements and biome mixing`() {
            val sanctuary1 = createSanctuary(biome = Biome.GREEN, resources = listOf(Resource.PLANT))
            val sanctuary2 = createSanctuary(biome = Biome.RED, resources = listOf(Resource.ANIMAL))
            val sanctuary3 = createSanctuary(biome = Biome.BLUE, isNight = true, quest = Quest.NightQuest(2))
            val sanctuary4 = createSanctuary(biome = Biome.YELLOW,
                quest = Quest.BiomeQuest(listOf(Biome.YELLOW, Biome.GREEN), 1))
            val region1 = createRegion(duration = 10, biome = Biome.RED, resources = listOf(Resource.MINERAL),
                quest = Quest.ResourceQuest(listOf(Resource.MINERAL), 3),
                questRequirement = listOf(Resource.MINERAL))
            val region2 = createRegion(duration = 20, biome = Biome.BLUE, quest = Quest.NoQuest(4))
            val region3 = createRegion(duration = 30, biome = Biome.GREEN, resources = listOf(Resource.PLANT),
                quest = Quest.ResourceQuest(listOf(Resource.PLANT), 5),
                questRequirement = listOf(Resource.PLANT, Resource.PLANT))
            val region4 = createRegion(duration = 40, biome = Biome.YELLOW,
                quest = Quest.BiomeQuest(listOf(Biome.YELLOW, Biome.RED), 2),
                questRequirement = listOf(Resource.ANIMAL))
            val region5 = createRegion(duration = 50, biome = Biome.GREEN, resources = listOf(Resource.ANIMAL),
                quest = Quest.NoQuest(6),
                questRequirement = listOf(Resource.ANIMAL))
            val region6 = createRegion(duration = 60, biome = Biome.BLUE, resources = listOf(Resource.MINERAL),
                quest = Quest.ResourceQuest(listOf(Resource.MINERAL), 2),
                questRequirement = listOf(Resource.MINERAL, Resource.MINERAL))
            val region7 = createRegion(duration = 70, biome = Biome.RED,
                quest = Quest.BiomeQuest(listOf(Biome.RED, Biome.BLUE), 1))
            val region8 = createRegion(duration = 80, biome = Biome.GREEN, quest = null)
            player.playedRegions.addAll(listOf(region1, region2, region3,
                region4, region5, region6, region7, region8))
            player.playedSanctuaries.addAll(listOf(sanctuary1, sanctuary2, sanctuary3, sanctuary4))
            val points = gameService.calculatePoints(player)
            assertEquals(listOf(0, 3, 0, 6, 8, 10, 4, 6, 8), points)
        }
    }
}

