package gui

import entity.RegionCard
import tools.aqua.bgw.visual.ImageVisual

/**
 * The full raster image containing a grid of all 68 region cards with 10 cards in each of the 7 rows
 * The first row starts with the backImage of a regionCard
 *  and ends with a blankImage for a total of 70 images
 */
private const val REGION_FILE = "regions.png"
private const val REGION_HEIGHT = 300
private const val REGION_WIDTH = 300

/**
 * Provides access to the region images within the src/main/resources/regions.png picture.
 *  The returned imageVisual of a region has the dimensions of 300x300 pixels
 */
class RegionCardLoader {
    private val regions = mutableListOf<ImageVisual>()

    init{
        for(i in 0..70){
            regions.add(
                ImageVisual(
                    path = REGION_FILE,
                    width = REGION_WIDTH,
                    height = REGION_HEIGHT,
                    offsetX = (i%10) * REGION_WIDTH,
                    offsetY = (i/10) * REGION_HEIGHT
                )
            )
        }
    }

    /**
     * gets the backImage of any region card
     *
     * @return ImageVisual object displaying the back of a sanctuary card
     */
    fun getBackImage() = regions.first()

    /**
     * gets the ImageVisual of the given regionCard
     *
     * @param regionCard to get the ImageVisual object from
     * @return an ImageVisual object of the given regionCard object
     */
    fun getImageByRegionCard(regionCard : RegionCard) = regions[regionCard.duration]

    /**
     * gets a blankImage with the dimensions of a sanctuary card
     *
     * @return an ImageVisual object displaying a blank sanctuary card
     */
    fun getBlankImage() = regions.last()

}