import sys
import re

file_path = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/ui/EditItemDialog.kt"
with open(file_path, "r") as f:
    content = f.read()

# Replace the sorting logic
old_sorting = """        val allSections = validationRules.values.map { it.section ?: "other" }.distinct().toMutableSet()
        allSections.add("other")

        val sortedSections =
            allSections.sortedBy {
                when (it.lowercase()) {
                    "core" -> 1
                    "details" -> 2
                    "other" -> 3
                    else -> 4
                }
            }"""

new_sorting = """        val orderedSections = mutableListOf<String>()
        validationRules.values.forEach { rule ->
            val sec = rule.section?.takeIf { it.isNotBlank() } ?: "other"
            if (!orderedSections.contains(sec)) {
                orderedSections.add(sec)
            }
        }
        if (!orderedSections.contains("other")) orderedSections.add("other")
        val sortedSections = orderedSections"""

content = content.replace(old_sorting, new_sorting)

# Replace the beginning of the section rendering
old_loop_start = """            if (sectionRules.isEmpty() && orphanKeysInDetails.isEmpty() && sectionName.lowercase() != "other") return@forEach

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {"""

new_loop_start = """            if (sectionRules.isEmpty() && orphanKeysInDetails.isEmpty() && sectionName.lowercase() != "other") return@forEach

            androidx.compose.material3.Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = Dimens.paddingMedium),
                colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(Dimens.paddingMedium)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {"""

content = content.replace(old_loop_start, new_loop_start)

# Replace the end of the loop
old_loop_end = """                }
            }
            HorizontalDivider(modifier = Modifier.padding(vertical = Dimens.paddingMedium))
        }"""

new_loop_end = """                }
            }
        }
        }"""

content = content.replace(old_loop_end, new_loop_end)

with open(file_path, "w") as f:
    f.write(content)
