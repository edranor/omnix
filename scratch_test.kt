import java.awt.FileDialog
import java.awt.Frame

fun main() {
    val f = Frame()
    val dialog = FileDialog(f, "Select", FileDialog.LOAD)
    dialog.isAlwaysOnTop = true
    println("Compiles!")
}
