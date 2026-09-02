import re

filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/EditDetailsTab.kt"
with open(filepath, "r") as f:
    content = f.read()

# Replace validationRules.map { it.section ... }
content = re.sub(
    r"val allSections = validationRules\.map \{ it\.section\?\.takeIf \{ s -> s\.isNotBlank\(\) \} \?: defaultSection \}\.distinct\(\)\.toMutableSet\(\)",
    r"val allSections = (editSettings?.layoutElements?.filterIsInstance<org.edranor.omnix.ui.components.table.SectionNode>()?.map { it.name } ?: listOf(defaultSection)).distinct().toMutableSet()",
    content
)

# Replace validationRules.forEach { rule -> ... rule.section ... }
content = re.sub(
    r"val orderedSections = mutableListOf<String>\(\)\n\s*validationRules\.forEach \{ rule ->\n\s*val sec = rule\.section\?\.takeIf \{ it\.isNotBlank\(\) \} \?: defaultSection\n\s*if \(!orderedSections\.any \{ it\.equals\(sec, ignoreCase = true\) \}\) \{\n\s*orderedSections\.add\(sec\)\n\s*\}\n\s*\}",
    r"val orderedSections = allSections.toMutableList()",
    content
)

# Replace validationRules.firstOrNull { it.type == "section" ... it.scopes?.edit?.visible
content = re.sub(
    r"val sectionDef = validationRules\.firstOrNull \{ it\.type == \"section\" && it\.name\.equals\(sectionName, ignoreCase = true\) \}\n\s*val isSectionVisible = sectionDef\?\.let \{ it\.scopes\?\.edit\?\.visible != false \} \?: true\n\s*if \(!isSectionVisible\) return@forEach",
    r"",
    content
)

# Replace val sec = it.section?.takeIf { s -> s.isNotBlank() } ?: defaultSection
content = re.sub(
    r"val sec = it\.section\?\.takeIf \{ s -> s\.isNotBlank\(\) \} \?: defaultSection\n\n\s*val isVisibleInEditor =\n\s*if \(it\.scopes\?\.edit\?\.visible == false\) \{\n\s*false\n\s*\} else if \(editSettings != null && editSettings\.layoutElements\.isNotEmpty\(\)\) \{.*?\n\s*\} else \{\n\s*true\n\s*\}\n\s*it\.type != \"section\" && isVisibleInEditor &&\n\s*sec\.lowercase\(\) == sectionName\.lowercase\(\)",
    r"""
                    val isVisibleInEditor =
                        if (editSettings != null && editSettings.layoutElements.isNotEmpty()) {
                            val dynId = "dyn_${it.name}"
                            val fixId = "fix_${it.name.lowercase().replace(" ", "_")}"
                            var currentSec = defaultSection
                            var foundInSection = false
                            for (el in editSettings.layoutElements) {
                                if (el is org.edranor.omnix.ui.components.table.SectionNode) {
                                    currentSec = el.name
                                } else if (el is org.edranor.omnix.ui.components.table.FieldNode) {
                                    if ((el.id == dynId || el.id.equals(fixId, ignoreCase = true)) && currentSec.equals(sectionName, ignoreCase = true)) {
                                        foundInSection = true
                                        break
                                    }
                                }
                            }
                            foundInSection
                        } else {
                            true
                        }
                    it.type != "section" && isVisibleInEditor
    """,
    content,
    flags=re.DOTALL
)

content = content.replace("ruleForRemovable?.scopes?.edit?.width?.lowercase() ?: \"medium\"", "\"medium\"")
content = content.replace("ruleForRemovable?.scopes?.edit?.multiLine ?: false", "false")
content = content.replace("rule?.scopes?.edit?.multiLine ?: false", "false")
content = content.replace("rule.scopes?.edit?.multiLine ?: false", "false")
content = content.replace("ruleForRemovable?.scopes?.edit?.visible == false", "false")
content = content.replace("it.scopes?.edit?.visible == false", "false")

with open(filepath, "w") as f:
    f.write(content)
print("Cleaned EditDetailsTab!")
