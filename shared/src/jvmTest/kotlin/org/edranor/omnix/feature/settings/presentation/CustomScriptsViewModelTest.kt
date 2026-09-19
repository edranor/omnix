package org.edranor.omnix.feature.settings.presentation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.edranor.omnix.feature.settings.domain.CustomScriptModel
import org.edranor.omnix.importer.CustomScriptRepository
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class CustomScriptsViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    class FakeCustomScriptRepository(
        initialScripts: List<CustomScriptModel> = emptyList(),
    ) : CustomScriptRepository {
        private val scripts = initialScripts.toMutableList()
        private var nextId = (initialScripts.maxOfOrNull { it.id } ?: 0L) + 1L

        override fun getAllScripts(): List<CustomScriptModel> = scripts.toList()

        override fun getScriptById(id: Long): CustomScriptModel? = scripts.find { it.id == id }

        override fun addScript(
            name: String,
            scriptContent: String,
        ) {
            scripts.add(CustomScriptModel(nextId++, name, scriptContent))
        }

        override fun updateScript(
            id: Long,
            name: String,
            scriptContent: String,
        ) {
            val idx = scripts.indexOfFirst { it.id == id }
            if (idx != -1) {
                scripts[idx] = CustomScriptModel(id, name, scriptContent)
            }
        }

        override fun deleteScript(id: Long) {
            scripts.removeAll { it.id == id }
        }
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun testInitialLoad() =
        runTest(testDispatcher) {
            val fakeRepo =
                FakeCustomScriptRepository(
                    listOf(CustomScriptModel(1L, "Parser 1", "content 1")),
                )
            val viewModel = CustomScriptsViewModel(fakeRepo)
            advanceUntilIdle()

            assertEquals(1, viewModel.state.value.scripts.size)
            assertEquals("Parser 1", viewModel.state.value.scripts[0].name)
        }

    @Test
    fun testAddScript() =
        runTest(testDispatcher) {
            val fakeRepo = FakeCustomScriptRepository()
            val viewModel = CustomScriptsViewModel(fakeRepo)
            advanceUntilIdle()

            assertEquals(0, viewModel.state.value.scripts.size)

            viewModel.processIntent(CustomScriptsIntent.AddScript("New Script", "console.log('hi');"))
            advanceUntilIdle()

            assertEquals(1, viewModel.state.value.scripts.size)
            assertEquals("New Script", viewModel.state.value.scripts[0].name)
            assertEquals("console.log('hi');", viewModel.state.value.scripts[0].scriptContent)
        }

    @Test
    fun testUpdateScript() =
        runTest(testDispatcher) {
            val fakeRepo =
                FakeCustomScriptRepository(
                    listOf(CustomScriptModel(1L, "Original", "old content")),
                )
            val viewModel = CustomScriptsViewModel(fakeRepo)
            advanceUntilIdle()

            viewModel.processIntent(CustomScriptsIntent.UpdateScript(1L, "Renamed", "new content"))
            advanceUntilIdle()

            assertEquals(1, viewModel.state.value.scripts.size)
            assertEquals("Renamed", viewModel.state.value.scripts[0].name)
            assertEquals("new content", viewModel.state.value.scripts[0].scriptContent)
        }

    @Test
    fun testRemoveScript() =
        runTest(testDispatcher) {
            val fakeRepo =
                FakeCustomScriptRepository(
                    listOf(
                        CustomScriptModel(1L, "Script 1", "content 1"),
                        CustomScriptModel(2L, "Script 2", "content 2"),
                    ),
                )
            val viewModel = CustomScriptsViewModel(fakeRepo)
            advanceUntilIdle()
            assertEquals(2, viewModel.state.value.scripts.size)

            viewModel.processIntent(CustomScriptsIntent.RemoveScript(1L))
            advanceUntilIdle()

            assertEquals(1, viewModel.state.value.scripts.size)
            assertEquals(2L, viewModel.state.value.scripts[0].id)
        }

    @Test
    fun testLoadScriptsIntent() =
        runTest(testDispatcher) {
            val fakeRepo = FakeCustomScriptRepository()
            val viewModel = CustomScriptsViewModel(fakeRepo)
            advanceUntilIdle()
            assertEquals(0, viewModel.state.value.scripts.size)

            fakeRepo.addScript("External Script", "content")
            viewModel.processIntent(CustomScriptsIntent.LoadScripts)
            advanceUntilIdle()

            assertEquals(1, viewModel.state.value.scripts.size)
            assertEquals("External Script", viewModel.state.value.scripts[0].name)
        }
}
