import re

def fix(filepath, has_settings):
    with open(filepath, "r") as f:
        content = f.read()

    # Fix launcher instantiation
    content = content.replace("launcher.getLayoutsDir()", "org.edranor.omnix.core.utils.ExternalToolsLauncher().getLayoutsDir()")
    content = content.replace("launcher.listJsonFiles", "org.edranor.omnix.core.utils.ExternalToolsLauncher().listJsonFiles")

    # Fix unresolved `it` in filter (use `filename -> filename.endsWith(...)`)
    content = content.replace("listJsonFiles(blueprintsDir).filter { it.endsWith(", "listJsonFiles(blueprintsDir).filter { filename -> filename.endsWith(")

    if not has_settings:
        content = content.replace("val customPath = databaseSettingsRepository?.getSetting", "val customPath = null // databaseSettingsRepository not available\n            // ")

    with open(filepath, "w") as f:
        f.write(content)

fix("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/data/CategoriesRepository.kt", True)
fix("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/data/CountriesRepository.kt", False)
