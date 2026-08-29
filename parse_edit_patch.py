with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/EditDetailsTab.kt", "r") as f:
    content = f.read()

legacy_block = """    val sections = mutableListOf<String>()
    val defaultSection = "General Information"
    for (rule in validationRules) {
        if (rule.type == "section") {
            sections.add(rule.name)
        }
    }
    val orderedSections = mutableListOf<String>()
    sections.forEach { if (it.lowercase() != defaultSection.lowercase()) orderedSections.add(it) }
    orderedSections.add(0, defaultSection)"""

new_block = """    val orderedSections = mutableListOf<String>()
    val defaultSection = "General Information"
    val fieldsBySection = mutableMapOf<String, MutableList<String>>()
    val layoutSpacers = mutableMapOf<String, MutableList<String>>() // sec -> list of element IDs in order
    
    if (editSettings != null && editSettings.layoutElements.isNotEmpty()) {
        var currentSec = defaultSection
        orderedSections.add(currentSec)
        fieldsBySection[currentSec] = mutableListOf()
        layoutSpacers[currentSec] = mutableListOf()
        
        editSettings.layoutElements.forEach { element ->
            if (element.startsWith("__section:")) {
                currentSec = element.removePrefix("__section:")
                if (!orderedSections.contains(currentSec)) {
                    orderedSections.add(currentSec)
                }
                fieldsBySection.putIfAbsent(currentSec, mutableListOf())
                layoutSpacers.putIfAbsent(currentSec, mutableListOf())
            } else if (element.startsWith("__spacer:")) {
                layoutSpacers[currentSec]?.add(element)
            } else if (element.startsWith("__image:")) {
                // Ignore image in edit form details tab? 
            } else {
                val fieldName = element.removePrefix("dyn_").removePrefix("fix_")
                fieldsBySection[currentSec]?.add(fieldName)
                layoutSpacers[currentSec]?.add(fieldName)
            }
        }
        
        // Remove empty sections
        val iterator = orderedSections.iterator()
        while (iterator.hasNext()) {
            val sec = iterator.next()
            if (fieldsBySection[sec].isNullOrEmpty() && layoutSpacers[sec].isNullOrEmpty()) {
                iterator.remove()
            }
        }
    } else {
        // Legacy fallback
        for (rule in validationRules) {
            if (rule.type == "section") {
                if (!orderedSections.contains(rule.name)) {
                    if (rule.name.lowercase() != defaultSection.lowercase()) orderedSections.add(rule.name)
                }
            }
        }
        orderedSections.add(0, defaultSection)
    }"""
    
content = content.replace(legacy_block, new_block)
with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/EditDetailsTab.kt", "w") as f:
    f.write(content)
