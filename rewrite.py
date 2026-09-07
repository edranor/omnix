import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/presentation/CatalogViewModel.kt", "r") as f:
    content = f.read()

# 1. Remove the first init { ... } which contains customToolsManager?.tools?.collect...
content = re.sub(r'    init \{\n        viewModelScope\.launch \{\n            customToolsManager\?\.tools\?\.collect \{ tools ->\n                _customTools\.value = tools\n            \}\n        \}\n    \}\n', '', content)

# 2. Remove all the old mutable state flows
content = re.sub(r'    private val _customTools = kotlinx\.coroutines\.flow\.MutableStateFlow<List<org\.edranor\.omnix\.core\.domain\.tools\.CustomTool>>\(emptyList\(\)\)\n    val customTools: StateFlow<List<org\.edranor\.omnix\.core\.domain\.tools\.CustomTool>> = _customTools\.asStateFlow\(\)\n', '', content)
content = re.sub(r'    private val _searchQuery = MutableStateFlow\(""\)\n\n    /\*\* State representing the current search query string\. \*/\n    val searchQuery: StateFlow<String> = _searchQuery\.asStateFlow\(\)\n', '', content)
content = re.sub(r'    private val _currentPage = MutableStateFlow\(0\)\n\n    /\*\* State representing the current page index for pagination\. \*/\n    val currentPage: StateFlow<Int> = _currentPage\.asStateFlow\(\)\n', '', content)
content = re.sub(r'    private val _categories = MutableStateFlow<List<CategoryModel>>\(emptyList\(\)\)\n\n    /\*\* State representing the available categories\. \*/\n    val categories: StateFlow<List<CategoryModel>> = _categories\.asStateFlow\(\)\n', '', content)
content = re.sub(r'    private val _activeCategoryId = MutableStateFlow<String\?>\(null\)\n\n    /\*\* State representing the currently active category ID\. \*/\n    val activeCategoryId: StateFlow<String\?> = _activeCategoryId\.asStateFlow\(\)\n', '', content)
content = re.sub(r'    private val _sortQuery = MutableStateFlow\(""\)\n    val sortQuery: StateFlow<String> = _sortQuery\.asStateFlow\(\)\n', '', content)

# 3. Remove the old init { ... categoriesRepository?.getAllCategories() ... } block
content = re.sub(r'    init \{\n        viewModelScope\.launch \{\n            categoriesRepository\?\.getAllCategories\(\)\?\.collect \{ cats ->\n                _categories\.value = cats\n                if \(_activeCategoryId\.value == null && cats\.isNotEmpty\(\)\) \{\n                    setActiveCategory\(cats\.first\(\)\.id\)\n                \}\n            \}\n        \}\n    \}\n', '', content)

# 4. Remove the totalItems and items flow properties
content = re.sub(r'    /\*\* Stream of the total count of catalog items matching the search query and active category\. \*/\n    @OptIn\(ExperimentalCoroutinesApi::class\)\n    val totalItems =\n        combine\(_searchQuery, _activeCategoryId\) \{ query, categoryId ->\n            Pair\(query, categoryId\)\n        \}\.flatMapLatest \{ \(query, categoryId\) ->\n            if \(query\.isBlank\(\)\) \{\n                repository\?\.getReferenceItemsCount\(categoryId\) \?: flowOf\(0L\)\n            \} else \{\n                try \{\n                    val ast =\n                        org\.edranor\.omnix\.domain\.query\.QueryParser\(query\)\.parse\(\)\n                            \?: throw IllegalArgumentException\("Empty parse result"\)\n                    kotlinx\.coroutines\.flow\.flow \{\n                        emit\(repository\?\.searchByAstCount\(ast, categoryId\) \?: 0L\)\n                    \}\n                \} catch \(e: Exception\) \{\n                    repository\?\.searchReferenceItemsCount\(query, categoryId\) \?: flowOf\(0L\)\n                \}\n            \}\n        \}\n', '', content)

content = re.sub(r'    @OptIn\(ExperimentalCoroutinesApi::class\)\n    val items: kotlinx\.coroutines\.flow\.Flow<List<ReferenceItemModel>> =\n        combine\(\n            _state\.map \{ org\.edranor\.omnix\.domain\.query\.SortQueryState\(it\.searchQuery, 0, it\.activeCategoryId, it\.sortQuery\) \}\.distinctUntilChanged\(\),\n            totalItems,\n            refreshTrigger,\n        \) \{ searchState, _, _ -> searchState \}\.flatMapLatest \{ searchState ->\n            _state\.update \{ it\.copy\(currentPage = 0\) \}\n            _state\.map \{ it\.currentPage \}\.distinctUntilChanged\(\)\.map \{ page ->\n                val offset = page \* pageSize\n                val sortAst = try \{ org\.edranor\.omnix\.domain\.query\.SortParser\(searchState\.sortQuery\)\.parse\(\) \?: emptyList\(\) \} catch\(e:Exception\) \{ emptyList\(\) \}\n\n                val newItems =\n                    if \(searchState\.query\.isBlank\(\)\) \{\n                        repository\?\.searchByAstPaged\(null, pageSize, offset, searchState\.categoryId, sortAst\)\n                            \?: emptyList<ReferenceItemModel>\(\)\n                    \} else \{\n                        try \{\n                            val ast =\n                                org\.edranor\.omnix\.domain\.query\.QueryParser\(searchState\.query\)\n                                    \.parse\(\)\n                                    \?: throw IllegalArgumentException\("Empty parse result"\)\n                            repository\?\.searchByAstPaged\(ast, pageSize, offset, searchState\.categoryId, sortAst\)\n                                \?: emptyList<ReferenceItemModel>\(\)\n                        \} catch \(e: Exception\) \{\n                            println\("Search parse error: \$\{e\.message\}, falling back to legacy search\."\)\n                            repository\?\.searchReferenceItemsPaged\(searchState\.query, pageSize, offset, searchState\.categoryId\)\n                                \?\.first\(\)\n                                \?: emptyList<ReferenceItemModel>\(\)\n                        \}\n                    \}\n                Pair\(page, newItems\)\n            \}\.scan\(emptyList<ReferenceItemModel>\(\)\) \{ acc, \(page, newItems\) ->\n                if \(page == 0\) newItems else acc \+ newItems\n            \}\n        \}\n', '', content)

# 5. Fix the constructor to make sure _state and refreshTrigger are defined at the very top of the class
# It currently has:
# class CatalogViewModel(...) : ViewModel() {
# ... all the fields I deleted ...
#     private val _state = MutableStateFlow(CatalogViewState())
#     val state: StateFlow<CatalogViewState> = _state.asStateFlow()
#     val pageSize = 100L
#     private val refreshTrigger = MutableStateFlow(0)
#     init { ... }

# Wait, since I deleted everything above it, they will just be at the top!
# Wait! I also need to make sure the NEW unified init block has everything it needs.
# The new init block sets up:
# customToolsManager, categoriesRepository, settingsRepository, databaseTotalItems
# Let's insert those into the init block if they aren't there.

# Actually, I'll write the script, run it, and see what the file looks like.

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/presentation/CatalogViewModel.kt", "w") as f:
    f.write(content)
