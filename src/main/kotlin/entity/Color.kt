package entity

import tools.aqua.bgw.visual.ColorVisual

/**
 * Enum to distinguish between colors a [Player] can select
 */
enum class Color {
    GREEN,
    RED,
    BLUE,
    YELLOW,
    ORANGE,
    PURPLE;

    /**
     * Converts a color enum to their corresponding BGW ColorVisual.
     */
    fun asColorVisual() = when (this) {
        GREEN -> ColorVisual(
            color = tools.aqua.bgw.core.Color.GREEN
        )

        RED -> ColorVisual(
            color = tools.aqua.bgw.core.Color.RED
        )

        BLUE -> ColorVisual(
            color = tools.aqua.bgw.core.Color.BLUE
        )

        YELLOW -> ColorVisual(
            color = tools.aqua.bgw.core.Color.YELLOW
        )

        ORANGE -> ColorVisual(
            color = tools.aqua.bgw.core.Color.ORANGE
        )

        PURPLE -> ColorVisual(
            color = tools.aqua.bgw.core.Color.PURPLE
        )
    }
}