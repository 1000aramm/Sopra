package gui.components

import entity.PlayerType
import tools.aqua.bgw.components.layoutviews.Pane
import tools.aqua.bgw.components.uicomponents.ComboBox
import tools.aqua.bgw.components.uicomponents.TextField
import tools.aqua.bgw.components.uicomponents.UIComponent
import tools.aqua.bgw.core.Color
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.visual.ColorVisual

/**
 * Custom component for the player settings. These include the players name, playerType and color.
 *
 * @param posX The x position of the component.
 * @param posY The y position of the component.
 * @param width The width of the component.
 * @param height The height of the component.
 */
class PlayerInitPane(
    posX: Number,
    posY: Number,
    width: Int = 474,
    height: Int = 54,
) :
    Pane<UIComponent>(
        posX = posX,
        posY = posY,
        width = width,
        height = height,
        visual = ColorVisual.BLACK
    ) {

    /**
     * The players type, chosen via [typeSelection] [ComboBox].
     */
    var type= PlayerType.LOCAL

    /**
     * the players color, chosen via [playerColor] [ComboBox].
     */
    var col= entity.Color.GREEN

    /**
     * Choose between player, easy Bot and hard Bot
     */
    val typeSelection = ComboBox(
        posX = 2, posY = 2,
        width = 150, height = 50,
        visual = ColorVisual.WHITE,
        prompt = "Player",
        font = Font(20.0, Color(0x0f141f)),
        disallowUnselect = true,
        items = listOf("Player",
            "Easy Bot",
            "Hard Bot"),
    ).apply {
        onItemSelected = {
            when (it) {
                "Player" -> type = PlayerType.LOCAL
                "Easy Bot" -> type = PlayerType.SIMPLE_BOT
                "Hard Bot" -> type = PlayerType.COMPLEX_BOT
            }
        }
    }

    /**
     * Enter the name for the player.
     */
    val playerName = TextField(
        posX = 162, posY = 2,
        width = 150, height = 50,
        prompt = "Enter name",
    )

    /**
     * Choose a color for the player.
     */
    val playerColor = ComboBox(
        posX = 322, posY = 2,
        width = 150, height = 50,
        visual = ColorVisual.WHITE,
        prompt = "Green",
        font = Font(20.0, Color(0x0f141f)),
        disallowUnselect = true,
        items = listOf("Green",
            "Red",
            "Blue",
            "Yellow",
            "Orange",
            "Purple"),
    ).apply {
        onItemSelected = {
            when (it) {
                "Green" -> col = entity.Color.GREEN
                "Red" -> col = entity.Color.RED
                "Blue" -> col = entity.Color.BLUE
                "Yellow" -> col = entity.Color.YELLOW
                "Orange" -> col = entity.Color.ORANGE
                "Purple" -> col = entity.Color.PURPLE
            }
        }
    }

    init {
        addAll(typeSelection, playerName, playerColor)
        // Is hidden at first.
        this.isVisible = false
    }
}