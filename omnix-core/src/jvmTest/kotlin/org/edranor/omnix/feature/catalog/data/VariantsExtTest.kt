package org.edranor.omnix.feature.catalog.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.catalog.domain.CategoryId
import org.edranor.omnix.feature.catalog.domain.DataSourceId
import org.edranor.omnix.feature.catalog.domain.FieldDataType
import org.edranor.omnix.feature.catalog.domain.FieldDefinition
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.usecase.UpdateItemDetailsUseCase
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class VariantsExtTest {
    private lateinit var database: OmnixDatabase
    private lateinit var repository: ReferenceItemsRepositoryImpl
    private lateinit var variantsRepository: VariantsRepository

    @BeforeTest
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        OmnixDatabase.Schema.create(driver)
        database = OmnixDatabase(driver)
        repository = ReferenceItemsRepository(database, driver)
        variantsRepository = VariantsRepository(database, normalizer = org.edranor.omnix.importer.ColnectVariantNormalizer())

        database.collectiblesQueries.insertCategory("cat1", "stamps", "Stamps", "[]", "[]", null)
        database.collectiblesQueries.insertCountry("co1", "United Kingdom", "GB", "UK")
        database.collectiblesQueries.insertDataSource("src_colnect", "Colnect", "colnect")
    }

    @Test
    fun testNormalizeMinorVariantRootsWithExplicitRoot() =
        runTest {
            // Root item with dataSourceItemId matching group ID
            val rootItem =
                ReferenceItemModel(
                    id = "root1",
                    categoryId = CategoryId("cat1"),
                    title = "Penny Black Root",
                    dataSourceId = DataSourceId("src_colnect"),
                    dataSourceItemId = "group_123",
                    details = emptyMap(),
                )
            // Variant item with ColnectGroupId pointing to group_123
            val variantItem =
                ReferenceItemModel(
                    id = "var1",
                    categoryId = CategoryId("cat1"),
                    title = "Penny Black Plate 1b",
                    dataSourceId = DataSourceId("src_colnect"),
                    dataSourceItemId = "item_456",
                    details = mapOf("ColnectGroupId" to "group_123", "Variant Note" to "Plate 1b"),
                )

            repository.insertReferenceItem(rootItem)
            repository.insertReferenceItem(variantItem)

            variantsRepository.normalizeMinorVariantRoots()

            val fetchedRoot = repository.getReferenceItemById("root1").first()
            val fetchedVar = repository.getReferenceItemById("var1").first()

            assertNotNull(fetchedRoot)
            assertNotNull(fetchedVar)
            assertEquals("group_123", fetchedRoot.minorVariantRootDataSourceItemId)
            assertEquals("group_123", fetchedVar.minorVariantRootDataSourceItemId)

            val minorVariants = variantsRepository.getMinorVariants("src_colnect", "group_123").first()
            assertEquals(2, minorVariants.size)
        }

    @Test
    fun testNormalizeMinorVariantRootsHeuristicSelection() =
        runTest {
            // Neither item has dataSourceItemId = group_xyz.
            // Item A has no Variant Year and earlier date, Item B has Variant Year.
            val itemA =
                ReferenceItemModel(
                    id = "item_a",
                    categoryId = CategoryId("cat1"),
                    title = "Base Stamp",
                    issueDate = "2000-01-01",
                    issueDateNum = 20000101L,
                    dataSourceId = DataSourceId("src_colnect"),
                    dataSourceItemId = "colnect_a",
                    details = mapOf("ColnectVariantGroupId" to "group_xyz"),
                )
            val itemB =
                ReferenceItemModel(
                    id = "item_b",
                    categoryId = CategoryId("cat1"),
                    title = "Overprint Variant",
                    issueDate = "2005-01-01",
                    issueDateNum = 20050101L,
                    dataSourceId = DataSourceId("src_colnect"),
                    dataSourceItemId = "colnect_b",
                    details = mapOf("ColnectVariantGroupId" to "group_xyz", "Variant Year" to "2005"),
                )

            repository.insertReferenceItem(itemA)
            repository.insertReferenceItem(itemB)

            variantsRepository.normalizeMinorVariantRoots()

            val fetchedA = repository.getReferenceItemById("item_a").first()
            val fetchedB = repository.getReferenceItemById("item_b").first()

            assertNotNull(fetchedA)
            assertNotNull(fetchedB)
            // Both point to itemA's dataSourceItemId ("colnect_a")
            assertEquals("colnect_a", fetchedA.minorVariantRootDataSourceItemId)
            assertEquals("colnect_a", fetchedB.minorVariantRootDataSourceItemId)
        }

    @Test
    fun testToggleTagPreservesVariants() =
        runTest {
            val item =
                ReferenceItemModel(
                    id = "item_tag",
                    categoryId = CategoryId("cat1"),
                    title = "Tagged Stamp",
                    dataSourceId = DataSourceId("src_colnect"),
                    dataSourceItemId = "colnect_tag",
                    minorVariantRootDataSourceId = DataSourceId("src_colnect"),
                    minorVariantRootDataSourceItemId = "root_min",
                    majorVariantRootDataSourceId = DataSourceId("src_colnect"),
                    majorVariantRootDataSourceItemId = "root_maj",
                    details = mapOf("Themes" to "Nature"),
                )
            repository.insertReferenceItem(item)

            val useCase = UpdateItemDetailsUseCase(repository)
            val rules = listOf(FieldDefinition(name = "Themes", type = FieldDataType.TEXT))

            val updated = useCase.toggleTag(item, rules, "Themes", "Animals", assign = true)
            assertNotNull(updated)
            assertEquals("root_min", updated.minorVariantRootDataSourceItemId)
            assertEquals("root_maj", updated.majorVariantRootDataSourceItemId)
            assertEquals("Nature, Animals", updated.details["Themes"])

            // Also verify from DB
            val fromDb = repository.getReferenceItemById("item_tag").first()
            assertNotNull(fromDb)
            assertEquals("root_min", fromDb.minorVariantRootDataSourceItemId)
            assertEquals("root_maj", fromDb.majorVariantRootDataSourceItemId)
        }

    @Test
    fun testPublisherToDomainModel() {
        val publisherEntity =
            org.edranor.omnix.database.Publisher(
                id = "pub_1",
                code = "SG",
                name = "Stanley Gibbons",
                is_pricing_catalog = 1L,
                default_edition_year = 2026L,
            )
        val domain = publisherEntity.toDomainModel()
        assertEquals("pub_1", domain.id)
        assertEquals("SG", domain.code)
        assertEquals("Stanley Gibbons", domain.name)
        assertTrue(domain.isPricingCatalog)
        assertEquals(2026, domain.defaultEditionYear)

        val nonPricingEntity =
            org.edranor.omnix.database.Publisher(
                id = "pub_2",
                code = "Col",
                name = "Colnect",
                is_pricing_catalog = 0L,
                default_edition_year = null,
            )
        assertFalse(nonPricingEntity.toDomainModel().isPricingCatalog)
    }
}
