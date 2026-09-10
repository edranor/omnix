import org.edranor.omnix.util.FileReader

fun main() {
    val content = FileReader.readFileContent("/tmp/test.js")
    println("CONTENT: $content")
}
