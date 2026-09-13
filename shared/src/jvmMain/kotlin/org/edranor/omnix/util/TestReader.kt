import org.edranor.omnix.util.FileReader

/**
 * Entry point for manually testing file reader functionality.
 */
fun main() {
    val content = FileReader.readFileContent("/tmp/test.js")
    println("CONTENT: $content")
}
