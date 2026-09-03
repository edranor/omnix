import re

with open("shared/src/commonMain/kotlin/org/edranor/omnix/di/AppModule.kt", "r") as f:
    content = f.read()

replacement = """        factory { CategoriesViewModel(get(), get(), get(), coreSchemaManager = getOrNull()) }
        factory { org.edranor.omnix.feature.referencedata.presentation.ImportOverridesViewModel() }"""

content = content.replace("        factory { CategoriesViewModel(get(), get(), get(), coreSchemaManager = getOrNull()) }", replacement)

with open("shared/src/commonMain/kotlin/org/edranor/omnix/di/AppModule.kt", "w") as f:
    f.write(content)
