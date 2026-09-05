with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/presentation/CatalogLayoutViewModel.kt", "r") as f:
    lines = f.readlines()

for i in range(len(lines)-1, -1, -1):
    if lines[i].strip() == "}":
        lines.insert(i, """
    fun toggleCardRepeatedTitleColumn(column: org.edranor.omnix.ui.components.table.TableColumn) {
        val current = _state.value.cardSettings.repeatedTitleColumnIds.toMutableSet()
        if (current.contains(column.id)) current.remove(column.id) else current.add(column.id)
        _state.update { it.copy(cardSettings = it.cardSettings.copy(repeatedTitleColumnIds = current)) }
    }

    fun toggleTableRepeatedTitleColumn(column: org.edranor.omnix.ui.components.table.TableColumn) {
        val current = _state.value.tableSettings.repeatedTitleColumnIds.toMutableSet()
        if (current.contains(column.id)) current.remove(column.id) else current.add(column.id)
        _state.update { it.copy(tableSettings = it.tableSettings.copy(repeatedTitleColumnIds = current)) }
    }
""")
        break

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/presentation/CatalogLayoutViewModel.kt", "w") as f:
    f.writelines(lines)
