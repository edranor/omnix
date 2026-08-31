import re

file_path = "/home/robert/IdeaProjects/omnix/shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt"
with open(file_path, "r") as f:
    content = f.read()

replacement = """                    is org.edranor.omnix.ui.components.table.ImageNode -> {
                        if (fieldsBySection[currentSec] == null) {
                            fieldsBySection[currentSec] = mutableListOf()
                            if (!finalSections.contains(currentSec)) finalSections.add(currentSec)
                        }
                        fieldsBySection[currentSec]?.add(
                            org.edranor.omnix.feature.catalog.domain.FieldDefinition(
                                name = "ImageGallery",
                                type = "image",
                                label = element.caption,
                                visibility = org.edranor.omnix.feature.catalog.domain.FieldVisibility(
                                    editor_width = element.width,
                                    alignment = element.alignment
                                )
                            )
                        )
                    }"""

pattern = re.compile(r'is org\.edranor\.omnix\.ui\.components\.table\.ImageNode -> \{\s*if \(fieldsBySection\[currentSec\] == null\) \{\s*fieldsBySection\[currentSec\] = mutableListOf\(\)\s*if \(!finalSections\.contains\(currentSec\)\) finalSections\.add\(currentSec\)\s*\}\s*fieldsBySection\[currentSec\]\?\.add\(\s*org\.edranor\.omnix\.feature\.catalog\.domain\.FieldDefinition\(name = "ImageGallery", type = "image", visibility = org\.edranor\.omnix\.feature\.catalog\.domain\.FieldVisibility\(editor_width = "full"\)\)\s*\)\s*\}')
content = pattern.sub(replacement, content)

with open(file_path, "w") as f:
    f.write(content)

print("Patched ReferenceItemDetailsScreen!")
