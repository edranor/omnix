import java.awt.FileDialog
import java.awt.Frame
import java.io.File

val location = System.getProperty("user.home") + "/TimbrixNewDirTest"
val file = File(location)
if (!file.exists()) {
    println("Creating dir: ${file.mkdirs()}")
}

val dialog = FileDialog(null as Frame?, "Save Database Backup", FileDialog.SAVE)
dialog.directory = location
dialog.file = "test.db"
// dialog.isVisible = true // we can't show it in CI/headless, just check properties
println("Dialog directory set to: ${dialog.directory}")
