with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/presentation/CatalogLayoutViewModel.kt", "r") as f:
    lines = f.readlines()

with open("saveCurrentLayoutAsDefault.kt", "r") as f:
    func_lines = f.readlines()

func_lines = func_lines[:53] # up to the closing brace

for i in range(len(lines)-1, -1, -1):
    if lines[i].strip() == "}":
        lines.insert(i, "".join(func_lines))
        break

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/presentation/CatalogLayoutViewModel.kt", "w") as f:
    f.writelines(lines)
