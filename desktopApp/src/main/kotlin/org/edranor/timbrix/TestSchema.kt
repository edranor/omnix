import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import org.edranor.timbrix.shared.db.TimbrixDatabase
import java.io.File

fun main() {
    val dbFile = File("timbrix_test.db")
    if (dbFile.exists()) dbFile.delete()
    val driver = JdbcSqliteDriver("jdbc:sqlite:${dbFile.absolutePath}")
    try {
        TimbrixDatabase.Schema.create(driver)
        println("SUCCESS")
    } catch (e: Exception) {
        e.printStackTrace()
    }
}
