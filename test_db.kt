import java.sql.DriverManager

fun main() {
    val url = "jdbc:sqlite:/home/robert/.gemini/antigravity-cli/timbrix.db"
    DriverManager.getConnection(url).use { conn ->
        val stmt = conn.createStatement()
        val rs = stmt.executeQuery("SELECT key, value FROM settings WHERE key LIKE 'inv_all_columns%'")
        while (rs.next()) {
            println(rs.getString("key") + " = " + rs.getString("value"))
        }
    }
}
