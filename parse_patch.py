with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt", "r") as f:
    content = f.read()

legacy_block = """        for (field in schema) {
            if (field.type == "section") {
                sections.add(field.name)
            }
            val dynId = "dyn_${field.name}"
            val mappedId =
                when (field.name.lowercase()) {
                    "issue date" -> "fix_issued"
                    "catalog ref" -> "fix_catalog"
                    "variant description" -> "fix_variant"
                    "face value" -> "fix_face_value"
                    "source ref" -> "fix_source_ref"
                    "data source" -> "fix_data_source"
                    else -> field.name.lowercase().replace(" ", "_").let { "fix_$it" }
                }
            val fixedId =
                org.edranor.omnix.ui.components.table.TableColumn.availableStaticColumns.find {
                        c ->
                    c.id.equals(mappedId, ignoreCase = true)
                }?.id

            val isVisible =
                if (detailSettings != null && (detailSettings.generalFields.isNotEmpty() || detailSettings.specificsFields.isNotEmpty())) {
                    detailSettings.generalFields.contains(dynId) || detailSettings.specificsFields.contains(dynId) ||
                        (fixedId != null && (detailSettings.generalFields.contains(fixedId) || detailSettings.specificsFields.contains(fixedId)))
                } else {
                    true
                }

            if (field.type != "section" && field.visibility.in_details >= 0 && isVisible) {
                val sec = field.section?.takeIf { it.isNotBlank() } ?: defaultSection
                fieldsBySection.getOrPut(sec) { mutableListOf() }.add(field)
            }
        }

        // Sort fields by their position index within each section
        for (sec in fieldsBySection.keys) {
            fieldsBySection[sec]?.sortBy { it.visibility.in_details }
        }

        val orphanKeys =
            item.details.keys.filter { key ->
                val isVisible =
                    if (detailSettings != null && (detailSettings.generalFields.isNotEmpty() || detailSettings.specificsFields.isNotEmpty())) {
                        val dynId = "dyn_$key"
                        detailSettings.generalFields.contains(dynId) || detailSettings.specificsFields.contains(dynId)
                    } else {
                        true
                    }
                key != "_user_added_keys" &&
                    schema.none {
                        it.name.equals(key, ignoreCase = true) || it.import_aliases?.any {
                                a ->
                            a.equals(key, ignoreCase = true)
                        } == true
                    } &&
                    isVisible
            }.sorted()
        if (orphanKeys.isNotEmpty()) {
            orphanKeys.forEach { key ->
                fieldsBySection.getOrPut(
                    defaultSection,
                ) { mutableListOf() }.add(org.edranor.omnix.feature.catalog.domain.FieldDefinition(name = key))
            }
        }

        val orderedSections = mutableListOf<String>()
        sections.forEach { if (it.lowercase() != defaultSection.lowercase()) orderedSections.add(it) }

        if (sections.isNotEmpty() || !fieldsBySection[defaultSection].isNullOrEmpty()) {
            orderedSections.add(0, defaultSection)
        }
        val hasImages = orderedSections.any { it.equals("Images", ignoreCase = true) } || schema.any { it.type == "image" }
        val finalSections = orderedSections.toMutableList()
        if (!hasImages) {
            if (finalSections.isNotEmpty()) {
                finalSections.add(1, "Images")
            } else {
                finalSections.add("Images")
            }
        }"""

new_block = """        val finalSections = mutableListOf<String>()
        
        if (detailSettings != null && detailSettings.layoutElements.isNotEmpty()) {
            var currentSec = defaultSection
            fieldsBySection[currentSec] = mutableListOf()
            finalSections.add(currentSec)
            
            detailSettings.layoutElements.forEach { element ->
                if (element.startsWith("__section:")) {
                    currentSec = element.removePrefix("__section:")
                    if (!finalSections.contains(currentSec)) {
                        finalSections.add(currentSec)
                    }
                    fieldsBySection.putIfAbsent(currentSec, mutableListOf())
                } else if (element.startsWith("__spacer:")) {
                    fieldsBySection[currentSec]?.add(org.edranor.omnix.feature.catalog.domain.FieldDefinition(name = "Spacer_${element}", type = "spacer"))
                } else if (element.startsWith("__image:")) {
                    if (!finalSections.contains("Images")) {
                        finalSections.add("Images")
                    }
                } else {
                    val fieldName = element.removePrefix("dyn_").removePrefix("fix_")
                    val field = schema.find { it.name.equals(fieldName, ignoreCase = true) }
                    if (field != null) {
                        fieldsBySection[currentSec]?.add(field)
                    } else {
                        // fallback
                        fieldsBySection[currentSec]?.add(org.edranor.omnix.feature.catalog.domain.FieldDefinition(name = fieldName))
                    }
                }
            }
            
            // Cleanup empty sections (except Images which has its own rendering block)
            val iterator = finalSections.iterator()
            while (iterator.hasNext()) {
                val sec = iterator.next()
                if (sec != "Images" && fieldsBySection[sec].isNullOrEmpty()) {
                    iterator.remove()
                }
            }
        } else {
            // Legacy default layout logic if no layout elements are defined
            for (field in schema) {
                if (field.type == "section") {
                    sections.add(field.name)
                }
                
                if (field.type != "section" && field.visibility.in_details >= 0) {
                    val sec = field.section?.takeIf { it.isNotBlank() } ?: defaultSection
                    fieldsBySection.getOrPut(sec) { mutableListOf() }.add(field)
                }
            }

            for (sec in fieldsBySection.keys) {
                fieldsBySection[sec]?.sortBy { it.visibility.in_details }
            }

            val orphanKeys =
                item.details.keys.filter { key ->
                    key != "_user_added_keys" &&
                        schema.none {
                            it.name.equals(key, ignoreCase = true) || it.import_aliases?.any { a -> a.equals(key, ignoreCase = true) } == true
                        }
                }.sorted()
            if (orphanKeys.isNotEmpty()) {
                orphanKeys.forEach { key ->
                    fieldsBySection.getOrPut(defaultSection) { mutableListOf() }.add(org.edranor.omnix.feature.catalog.domain.FieldDefinition(name = key))
                }
            }

            val orderedSections = mutableListOf<String>()
            sections.forEach { if (it.lowercase() != defaultSection.lowercase()) orderedSections.add(it) }

            if (sections.isNotEmpty() || !fieldsBySection[defaultSection].isNullOrEmpty()) {
                orderedSections.add(0, defaultSection)
            }
            val hasImages = orderedSections.any { it.equals("Images", ignoreCase = true) } || schema.any { it.type == "image" }
            finalSections.addAll(orderedSections)
            if (!hasImages) {
                if (finalSections.isNotEmpty()) {
                    finalSections.add(1, "Images")
                } else {
                    finalSections.add("Images")
                }
            }
        }"""
        
content = content.replace(legacy_block, new_block)

with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt", "w") as f:
    f.write(content)

