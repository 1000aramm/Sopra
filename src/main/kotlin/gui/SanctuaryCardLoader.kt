package gui

import entity.SanctuaryCard
import tools.aqua.bgw.visual.ImageVisual

/**
 * The full raster image containing a grid of all 45 sanctuary cards with 10 cards in each of the 5 rows
 * The first row starts with the backImage of an [SanctuaryCard]
 *  and ends with 4 blankImages
 */
private const val SANCTUARY_FILE = "sanctuaries.png"
private const val SANCTUARY_HEIGHT = 293
private const val SANCTUARY_WIDTH = 190

/**
 * Provides access to the sanctuary images within src/main/resources/sanctuaries.png
 * The returned imageVisual of a sanctuary has the dimensions of 189x291 pixels
 */
class SanctuaryCardLoader {
    private val sanctuaries = mutableListOf<ImageVisual>()


    init{
        for(i in 0..45){
            sanctuaries.add(
                ImageVisual(
                    path = SANCTUARY_FILE,
                    width = SANCTUARY_WIDTH,
                    height = SANCTUARY_HEIGHT,
                    offsetX = (i%10) * SANCTUARY_WIDTH,
                    offsetY = (i/10) * SANCTUARY_HEIGHT
                )
            )
        }
    }

    /**
     * gets the ImageVisual object which displays the backImage of a [SanctuaryCard]
     *
     * @return an ImageVisual object showing the backImage of a SanctuaryCard
     */
    fun getBackImageVisual() = sanctuaries.first()

    /**
     * finds the first ImageVisual object within a mapped list of ([SanctuaryCard]|[ImageVisual]),
     * which displays the sanctuary's image within [SANCTUARY_FILE]
     *
     * @param   sanctuary card object to find the ImageVisual for
     * @return  ImageVisual displaying the given sanctuary card
     */
    fun getImageBySanctuaryCard(sanctuary: SanctuaryCard) = sanctuaries[sanctuary.id-67]

    /**
     * gets the [ImageVisual] object which displays a blank image with the size of a [SanctuaryCard]
     *
     * @return an ImageVisual object showing a blank white image
     */
    fun getBlankImageVisual() = sanctuaries.last()
}