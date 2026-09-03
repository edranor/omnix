import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.referencedata.data.CategoriesRepository
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver

fun main() {
    val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    OmnixDatabase.Schema.create(driver)
    val database = OmnixDatabase(driver)
    
    // Add colnect data source
    database.collectiblesQueries.insertDataSource("src_colnect", "Colnect", "colnect")
    
    val repo = CategoriesRepository(database)
    val id = repo.ensureCategoryExists("stamps", "Stamps")
    val cat = database.collectiblesQueries.getCategoryById(id).executeAsOne()
    println("Stamps default_publisher_id: ${cat.default_publisher_id}")
}
