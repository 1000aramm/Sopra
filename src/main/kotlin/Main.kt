import gui.FarawayApplication

/**
 * Main entry point that starts the [FarawayApplication]
 * Once the application is closed, it prints a message indicating the end of the application.
 */
fun main() {
    FarawayApplication().show()
    println("Application ended. Goodbye")
}