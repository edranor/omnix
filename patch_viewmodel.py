import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/presentation/CatalogViewModel.kt", "r") as f:
    content = f.read()

init_insert = """
        viewModelScope.launch {
            _state.map { Pair(it.searchQuery, it.activeCategoryId) }.distinctUntilChanged()
                .flatMapLatest { (query, categoryId) ->
                    if (query.isBlank()) {
                        repository?.getReferenceItemsCount(categoryId) ?: kotlinx.coroutines.flow.flowOf(0L)
                    } else {
                        try {
                            val ast =
                                org.edranor.omnix.domain.query.QueryParser(query).parse()
                                    ?: throw IllegalArgumentException("Empty parse result")
                            kotlinx.coroutines.flow.flow {
                                emit(repository?.searchByAstCount(ast, categoryId) ?: 0L)
                            }
                        } catch (e: Exception) {
                            repository?.searchReferenceItemsCount(query, categoryId) ?: kotlinx.coroutines.flow.flowOf(0L)
                        }
                    }
                }.collect { count ->
                    _state.update { it.copy(totalItems = count) }
                }
        }

        viewModelScope.launch {
            kotlinx.coroutines.flow.combine(
                _state.map { org.edranor.omnix.domain.query.SortQueryState(it.searchQuery, 0, it.activeCategoryId, it.sortQuery) }.distinctUntilChanged(),
                _state.map { it.totalItems }.distinctUntilChanged(),
                refreshTrigger,
            ) { searchState, _, _ -> searchState }.flatMapLatest { searchState ->
                _state.update { it.copy(currentPage = 0) }
                _state.map { it.currentPage }.distinctUntilChanged().map { page ->
                    val offset = page * pageSize
                    val sortAst = try { org.edranor.omnix.domain.query.SortParser(searchState.sortQuery).parse() ?: emptyList() } catch(e:Exception) { emptyList() }

                    val newItems =
                        if (searchState.query.isBlank()) {
                            repository?.searchByAstPaged(null, pageSize, offset, searchState.categoryId, sortAst)
                                ?: emptyList<ReferenceItemModel>()
                        } else {
                            try {
                                val ast =
                                    org.edranor.omnix.domain.query.QueryParser(searchState.query)
                                        .parse()
                                        ?: throw IllegalArgumentException("Empty parse result")
                                repository?.searchByAstPaged(ast, pageSize, offset, searchState.categoryId, sortAst)
                                    ?: emptyList<ReferenceItemModel>()
                            } catch (e: Exception) {
                                println("Search parse error: ${e.message}, falling back to legacy search.")
                                repository?.searchReferenceItemsPaged(searchState.query, pageSize, offset, searchState.categoryId)
                                    ?.first()
                                    ?: emptyList<ReferenceItemModel>()
                            }
                        }
                    Pair(page, newItems)
                }.scan(emptyList<ReferenceItemModel>()) { acc, (page, newItems) ->
                    if (page == 0) newItems else acc + newItems
                }
            }.collect { newItemsList ->
                _state.update { it.copy(items = newItemsList) }
            }
        }
"""

content = content.replace("    init {", "    init {\n" + init_insert)

items_regex = re.compile(r"    @OptIn\(ExperimentalCoroutinesApi::class\)\s*val totalItems =.*?val items: kotlinx\.coroutines\.flow\.Flow<List<ReferenceItemModel>> =.*?}\n        }", re.DOTALL)

content = items_regex.sub("", content)

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/presentation/CatalogViewModel.kt", "w") as f:
    f.write(content)
