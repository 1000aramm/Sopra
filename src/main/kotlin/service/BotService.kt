package service
import entity.*
import entity.Quest.*

/**
 * This service class is needed for managing the bot
 * @param rootService [RootService] is needed for the game
 */
class BotService(private val rootService: RootService) : AbstractRefreshingService() {

    /**
     * This Method selects out of 5 the 3 cards for starting hand.
     * In case of no advanced mode it selects the 3 given cards with no overhead.
     * @param startingCards [RegionCard] The 5 cards to choose from.
     * @return startingChoice [MutableList] The selection contains 3 [RegionCard].
     */
    fun selectStartingHand(player: Player, startingCards: List<RegionCard>) {
        require(player.playerType == PlayerType.SIMPLE_BOT || player.playerType == PlayerType.COMPLEX_BOT)
        require(startingCards.size >= 3)

        val startingChoice = mutableListOf<RegionCard>()

        //Simple_Bot decision
        if (player.playerType == PlayerType.SIMPLE_BOT) {
            startingChoice.addAll(startingCards.take(3))
        }

        //Complex_Bot decision
        if (player.playerType == PlayerType.COMPLEX_BOT){
            val availableCards = startingCards.toMutableList()

            repeat(3) {
                val bestCard = availableCards.maxBy { regionCard ->

                    //Base points from calculatePlayerBestMove
                    var score = calculatePlayerBestMove(player, regionCard)

                    //special extra points
                    if (regionCard.hasClue) {
                        score += 40.0
                    }

                    //combination extra points
                    startingChoice.forEach { selectedRegionCard ->
                        if (selectedRegionCard.questRequirement.any { regionCard.resource.contains(it) }) {
                            score += 50.0
                        }
                        if (regionCard.questRequirement.any { selectedRegionCard.resource.contains(it) }) {
                            score += 50.0
                        }

                        if ((selectedRegionCard.quest is BiomeSetQuest ||
                                    regionCard.quest is BiomeSetQuest) &&
                            selectedRegionCard.biome != regionCard.biome) {
                            score += 30.0
                        }

                        if (selectedRegionCard.biome == regionCard.biome) {
                            score += 20.0
                        }
                    }

                    score
                }

                startingChoice.add(bestCard)
                availableCards.remove(bestCard)
            }
        }

        onAllRefreshables {
            refreshBotStartingHand(startingChoice) }
    }

    /**
     * This selects a sanctuary card for the Bot and calls select sanctuary in playerService.
     * For Simple_Bot its random.
     * For Complex_Bot it has a scoring System to select bestSanctuary.
     * @param sanctuaries [SanctuaryCard] available Sanctuaries to select from
     */
    fun selectSanctuary(player: Player, sanctuaries: List<SanctuaryCard>){
        require(player.playerType == PlayerType.SIMPLE_BOT || player.playerType == PlayerType.COMPLEX_BOT)
        require(sanctuaries.isNotEmpty())

        val bestSanctuary = if (player.playerType == PlayerType.SIMPLE_BOT) {
            //Simple_Bot decision
            sanctuaries.random()

        } else {
            //Complex_Bot decision
            sanctuaries.maxBy { sanctuaryCard ->
                var score = 0.0

                //special
                if (sanctuaryCard.hasClue) score += 30.0
                if (sanctuaryCard.isNight) score += 8.0

                //ressource
                if (sanctuaryCard.resource.isNotEmpty()) score += 8.0

                //quest
                val quest = sanctuaryCard.quest
                if (quest != null && quest !is NoQuest) score += quest.points * 4.0
                if (quest is BiomeQuest) score += 10.0

                //quest requirement
                val necessaryRequirementResource = mutableListOf<Resource>()
                player.playedRegions.forEach { necessaryRequirementResource.addAll(it.questRequirement) }

                if (necessaryRequirementResource.isNotEmpty()) {
                    val mostNecessary = maxResourceInPlayedRegions(necessaryRequirementResource)

                    if (sanctuaryCard.resource.contains(mostNecessary)) score += 20.0
                }

                score
            }
        }

        rootService.playerService.selectSanctuary(bestSanctuary)
    }

    /**
     * This makes the Bot decision, which card to play next. For Simple_Bot is it a random decision and
     * for complex_Bot is the calculation in calculatePlayerBestMove.
     * It calls the playRegion in playerService.
     */
    fun playRegion(player: Player) {
        require(player.playerType == PlayerType.SIMPLE_BOT || player.playerType == PlayerType.COMPLEX_BOT)
        require(player.hand.size == 3){"player hand must be 3"}

        val bestRegionCard = if (player.playerType == PlayerType.SIMPLE_BOT) {
            //Simple_Bot decision
            player.hand.random()

        } else {
            //Complex_Bot decision
            player.hand.maxBy { regionCard ->
                calculatePlayerBestMove(player, regionCard)
            }
        }

        rootService.playerService.playRegion(bestRegionCard)
    }



    /**
     * This function is for calculating the value of a regionCard
     * @param player [Player] used for getting the played regions
     * @param regionCard [RegionCard] used for the evaluation of this regionCard
     */
    private fun calculatePlayerBestMove(player: Player, regionCard: RegionCard): Double {
        val round = player.playedRegions.size + 1
        var score = 0.0
        //Hier werden alle Ressourcen der bereits gelegten Regionskarten die benötigt werden für die Quest gespeichert
        val requiredQuestRegionCard = mutableListOf<Resource>()
        player.playedRegions.forEach{
            //requiredQuestRegionCard werden alle benötigten Ressourcen für die Quest erfüllung hinzugefügt
                playedRegionCard -> requiredQuestRegionCard.addAll(playedRegionCard.questRequirement)
        }
        /*
        Runde 1-3
         */
        //In den Runden 1-3 ist es wichtig, viele Quests zu sammeln, die später viele Punkte bringen könnten
        if (round < 4)
        {


            //Wenn die Regionskarte, die gleichen Ressourcen für eine Quest benötigt,
            // wie die bisherigen gewählten Regionen
            if (regionCard.questRequirement.contains(maxResourceInPlayedRegions(requiredQuestRegionCard)))
            {
                score+=100
            }

            //Desto höher die Duration, desto besser ist die Karte für die Runde 1-2
            score += regionCard.duration


            //Punkte, wenn eine Quest auf der Karte ist
            if (regionCard.quest != null && regionCard.quest !is NoQuest) {
                score += 20.0
                if (regionCard.quest is BiomeSetQuest) score += 10.0
            }

            //Punkte, wenn das Biome blau und eine Duration größer als 12 hat
            if (regionCard.biome == Biome.BLUE && regionCard.duration > 12) //Hier sind sehr gute Regionskarten
            {
                score += 15.0
            }
        }
        /*
        Runde 4-8
         */
        else
        {
            //Regionskarten wählen, die mit ihren Resources die bisherigen Quest Aufträge erfüllen
            if (regionCard.resource.contains(maxResourceInPlayedRegions(requiredQuestRegionCard)))
            {
                score+=100
            }
        }
        return score
    }
    /**
     * This function is needed to calculate which resource is on the most chosen regionCards.
     * @param neededResourcesForQuest [MutableList<Resource>] in this list are all required resources to solve the quest
     */
    private fun maxResourceInPlayedRegions(neededResourcesForQuest : MutableList<Resource>): Resource
    {
        var mineralCount = 0
        var plantCount = 0
        var animalCount = 0
        val maxResource: Resource

        //Berechnung welche Resource am häufigsten in der Quest gefordert wird in den gewählten Regionskarten
        neededResourcesForQuest.forEach {resource->
            if (resource == Resource.MINERAL) {
                mineralCount++
            }
            else if(resource == Resource.ANIMAL) {
                animalCount++
            }
            else {
                plantCount++
            }
        }

        if (mineralCount > animalCount && mineralCount > plantCount) {
            maxResource = Resource.MINERAL
        } else if (animalCount > plantCount) {
            maxResource = Resource.ANIMAL
        } else {
            maxResource = Resource.PLANT
        }

        return maxResource
    }

    /**
     * This function calculates which regionCard in the center is the best to draw
     * @param player [Player] is needed for getting the already selected regionCards
     */
    private fun calculateDrawRegion(player: Player): RegionCard {
        val game = requireNotNull(rootService.currentGame)
        val centerRegionCards = game.selectionField

        val chosenRegionCard = if (player.playerType == PlayerType.SIMPLE_BOT) {
            centerRegionCards.random() //Wenn es der einfache Bot ist, dann irgendeine Karte ziehen
        } else {

            centerRegionCards.maxBy { regionCard ->
                calculatePlayerBestMove(player, regionCard)
            }

        }
        return chosenRegionCard

    }

    /**
     * This function lets the bot draw a regionCard.
     *  @param player [Player] is needed for help function
     */
    fun drawRegion(player: Player) {
        val regionCard = calculateDrawRegion(player)

        rootService.playerService.drawRegion(regionCard)
    }


}