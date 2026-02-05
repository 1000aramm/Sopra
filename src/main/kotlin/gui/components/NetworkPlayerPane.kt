package gui.components

import entity.Player
import entity.PlayerType
import tools.aqua.bgw.components.ComponentView
import tools.aqua.bgw.components.gamecomponentviews.TokenView
import tools.aqua.bgw.components.layoutviews.Pane
import tools.aqua.bgw.components.uicomponents.Label
import tools.aqua.bgw.components.uicomponents.TextField
import tools.aqua.bgw.core.Alignment
import tools.aqua.bgw.core.Color
import tools.aqua.bgw.util.Font
import tools.aqua.bgw.visual.ColorVisual
import tools.aqua.bgw.visual.ImageVisual
/**
 * UI pane representing a player entry in the network lobby.
 *
 * Allows configuration of player name, player type, and player color.
 *
 * @param colorList Mutable list of available player colors; one color is
 * assigned to this player and removed from the list.
 * @param playerName Initial player name.
 * @param playerType Initial type of the player.
 * @param posX Horizontal position of the pane.
 * @param posY Vertical position of the pane.
 */
class NetworkPlayerPane(
    val colorList: MutableList<entity.Color>,
    val playerName: String?,
    var playerType: PlayerType,
    posX: Number,
    posY: Number
) : Pane<ComponentView>(
    posX = posX,
    posY = posY,
    width = 540,
    height = 60
) {

    var currentColor = colorList.removeFirst()

    val complexBotIcon = ImageVisual(
        path = "icons/complexBotIcon.png",
        height = 256,
        width = 256
    )

    val simpleBotIcon = ImageVisual(
        path = "icons/simpleBotIcon.png",
        height = 256,
        width = 256
    )

    val localPlayerIcon = ImageVisual(
        path = "icons/localPlayerIcon.png",
        height = 256,
        width = 256
    )

    val networkPlayerIcon = ImageVisual(
        path = "icons/networkPlayerIcon.png",
        height = 256,
        width = 256
    )

    val playerAvatar = Pane<ComponentView>(
        posX = 5,
        posY = 5,
        width = 50,
        height = 50,
        visual = ColorVisual(Color(0xb4b4b4))
    )

    val avatarLabel = TokenView(
        posX = 0,
        posY = 0,
        width = 50,
        height = 50,
        visual = when(playerType){
            PlayerType.LOCAL -> localPlayerIcon
            PlayerType.NETWORK -> networkPlayerIcon
            PlayerType.COMPLEX_BOT -> complexBotIcon
            PlayerType.SIMPLE_BOT -> simpleBotIcon
        }
    ).apply {
        onMouseClicked = {
            when(playerType){
                PlayerType.NETWORK -> { visual = networkPlayerIcon; playerType = PlayerType.NETWORK }
                PlayerType.LOCAL -> { visual = simpleBotIcon; playerType = PlayerType.SIMPLE_BOT }
                PlayerType.SIMPLE_BOT -> { visual = complexBotIcon; playerType = PlayerType.COMPLEX_BOT }
                PlayerType.COMPLEX_BOT -> { visual = localPlayerIcon; playerType = PlayerType.LOCAL }
            }
        }
    }

    val nameTextField = TextField(
        posX = 65,
        posY = 5,
        width = 410,
        height = 50,
        text = playerName ?: "",
        prompt = "Enter your name",
        font = Font(
            size = 30,
            color = Color(0x000000),
            family = "Arial",
            fontWeight = Font.FontWeight.NORMAL,
            fontStyle = Font.FontStyle.NORMAL
        ),
        visual = ColorVisual(
            color = Color(0xF0F0F0)
        )
    )

    val nameLabel = Label(
        posX = 65,
        posY = 5,
        width = 410,
        height = 50,
        text = playerName ?: "",
        font = Font(
            size = 30,
            color = Color(0x000000),
            family = "Arial",
            fontWeight = Font.FontWeight.NORMAL,
            fontStyle = Font.FontStyle.NORMAL
        ),
        alignment = Alignment.CENTER,
        isWrapText = false,
        visual = ColorVisual(
            color = Color(0x9E9E9E)
        )
    )

    val borderBox = Pane<ComponentView>(
        posX = 485,
        posY = 5,
        width = 50,
        height = 50,
        visual = ColorVisual(
            color = Color(0x000000)
        )
    )

    val colorBox = Label(
        posX = 2,
        posY = 2,
        width = 46,
        height = 46,
        text = "",
        font = Font(
            size = 14,
            color = Color(0x000000),
            family = "Arial",
            fontWeight = Font.FontWeight.NORMAL,
            fontStyle = Font.FontStyle.NORMAL
        ),
        alignment = Alignment.CENTER,
        isWrapText = false,
        visual = currentColor.asColorVisual()
    ).apply {
        onMouseClicked = {
            colorList.add(currentColor)
            currentColor = colorList.removeFirst()
            visual = currentColor.asColorVisual()
        }
    }

    init {
        if(playerType == PlayerType.NETWORK){
            checkNotNull(playerName)
        }

        playerAvatar.addAll(
            avatarLabel
        )
        borderBox.addAll(
            colorBox
        )
        addAll(
            playerAvatar,
            if(playerType == PlayerType.NETWORK) nameLabel else nameTextField,
            borderBox
        )

        unlock()
    }
    /**
    * Creates a [Player] instance based on the current UI state.
    *
    */
    fun asPlayer() = Player(
        color = currentColor,
        playerType = playerType,
        name = if(playerType == PlayerType.NETWORK) nameLabel.text else nameTextField.text,
        playedRegions = mutableListOf(),
        hand = mutableListOf(),
        selectedCard = null,
        playedSanctuaries = mutableListOf()
    )
    /**
    * Disables all interactive UI elements of this pane.
    */
    fun lock(){
        nameLabel.apply { isDisabled = true }
        nameTextField.apply { isDisabled = true }
        avatarLabel.apply { isDisabled = true }
    }
    /**
    * Enables all interactive UI elements of this pane.
    */
    fun unlock(){
        nameLabel.apply { isDisabled = false }
        nameTextField.apply { isDisabled = false }
        avatarLabel.apply { isDisabled = false }
    }
}