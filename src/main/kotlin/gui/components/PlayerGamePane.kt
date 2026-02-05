package gui.components

import entity.Player
import gui.GameScene
import service.Refreshable
import service.RootService
import tools.aqua.bgw.components.ComponentView
import tools.aqua.bgw.components.container.LinearLayout
import tools.aqua.bgw.components.gamecomponentviews.CardView
import tools.aqua.bgw.components.layoutviews.Pane
import tools.aqua.bgw.components.uicomponents.Label
import tools.aqua.bgw.components.uicomponents.Orientation
import tools.aqua.bgw.core.Alignment
import tools.aqua.bgw.core.Color
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.visual.ColorVisual
import tools.aqua.bgw.visual.ImageVisual

/**
 * Custom Pane representing a Player's game area including their sanctuaries, playedRegions and hand
 *
 * @property posX x position of the Pane
 * @property posY y position of the Pane
 * @property width width of the Pane
 * @property height height of the Pane
 * @param root RootService to access game logic
 * @param player Player whose game area is represented
 */
class PlayerGamePane(
    private val parentScene: GameScene,
    private val root: RootService,
    val player: Player,
    posX: Number,
    posY: Number,
    width: Int = 1546,
    height: Int = 170
) : Pane<ComponentView>(
    posX = posX,
    posY = posY,
    width = width,
    height = height,
    visual = ImageVisual("panes/${player.color}Pane.png")
), Refreshable {

    val playerAvatarPane = Pane<ComponentView>(
        posX = 0,
        posY = 0,
        width = 150,
        height = 150,
        visual = ColorVisual(
            color = Color(0xFFFFFF)
        ).apply {
            transparency = 0.0
        }
    )

    val playerName = Label(
        posX = 668,
        posY = 0,
        width = 200,
        height = 20,
        text = "Player 1",
        font = Font(
            size = 20,
            color = Color.WHITE,
            family = "Arial",
            fontWeight = Font.FontWeight.NORMAL,
            fontStyle = Font.FontStyle.NORMAL
        ),
        alignment = Alignment.CENTER,
        isWrapText = false,
    )

    val sanctuaryCards = LinearLayout<CardView>(
        posX = 30,
        posY = 25,
        width = 240,
        height = 120,
        spacing = 0,
        visual = ColorVisual(
            color = Color(0xFFFFFF)
        ).apply {
            transparency = 0.0
        },
        orientation = Orientation.HORIZONTAL,
        alignment = Alignment.TOP_LEFT
    ).apply {
        onAdd = {
            this.isDisabled = true
        }
        onMouseClicked = {
            if (this.components.size > 3) {
                if (this.width < 300.0) {
                    this.width = 490.0
                } else {
                    this.width = 240.0
                }
            }

        }
    }

    val playedRegions = LinearLayout<CardView>(
        posX = 300,
        posY = 25,
        width = 840,
        height = 120,
        spacing = 0,
        visual = ColorVisual(
            color = Color(0xFFFFFF)
        ).apply {
            transparency = 0.0
        },
        orientation = Orientation.HORIZONTAL,
        alignment = Alignment.TOP_LEFT
    ).apply {
        onAdd = {
            this.isDisabled = true
        }
        onMouseClicked = {
            if (this.components.size > 7) {
                if (this.width < 800.0) {
                    this.width += 120
                    this.posX -= 60
                } else {
                    this.width -= 120
                    this.posX += 60
                }
            }

        }
    }

    val handCards = LinearLayout<CardView>(
        posX = 1170,
        posY = 25,
        width = 320,
        height = 120,
        spacing = 0,
        orientation = Orientation.HORIZONTAL,
        alignment = Alignment.TOP_LEFT
    ).apply {
        onAdd = {
            this.apply {
                this.isDisabled = true
                onMouseClicked = {
                    root.playerService.playRegion(parentScene.regionCardMap.backward(this))
                    hasSelected.visual = ColorVisual(
                        color = Color(0x3DA03E)
                    )
                }
            }
        }
        onMouseEntered = {
            this.width = 360.0
            this.posX = 1150.0
        }
        onMouseExited = {
            this.width = 320.0
            this.posX = 1170.0
        }


    }

    val hasSelected = Label(
        1500,
        25,
        20,
        height = 120,
        visual = ColorVisual(color = Color(0xBF566C))
    )

    init {
        add(playerAvatarPane)
        add(playerName)
        add(sanctuaryCards)
        add(playedRegions)
        add(handCards)
        add(hasSelected)

        playerName.text = player.name
    }
}