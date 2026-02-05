package gui

import gui.components.NavigationPane
import service.Refreshable
import service.RootService
import tools.aqua.bgw.core.BoardGameScene
import tools.aqua.bgw.visual.ImageVisual

/**
 * The main menu scene. Contains buttons to move to the other scenes.
 *
 * @param app The main [FarawayApplication] containing all other scenes.
 * @param root The main [RootService] containing all other services.
 */
class MainMenuScene(
    private val app: FarawayApplication,
    val root: RootService
): BoardGameScene(
    background = ImageVisual("backgroundWithLogo.png")
), Refreshable {

    val navigationPane = NavigationPane(
        app = app,
        activeTab = null,
        root
    )


    init {
        addComponents(navigationPane)
    }
}