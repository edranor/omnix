import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import org.edranor.timbrix.database.TimbrixDatabase

fun test(driver: JdbcSqliteDriver) {
    val schema = TimbrixDatabase.Schema
    val version = schema.version
}
