import sys

file_path = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/ui/EditItemDialog.kt"
with open(file_path, "r") as f:
    content = f.read()

# 1. Update COUNTRY
old_country = """                                            org.edranor.timbrix.feature.catalog.domain.FixedFields.COUNTRY -> {
                                                OutlinedTextField(
                                                    value = item.displayCountry ?: "",
                                                    onValueChange = {},
                                                    label = { Text("Country") },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    enabled = false,
                                                )
                                            }"""

new_country = """                                            org.edranor.timbrix.feature.catalog.domain.FixedFields.COUNTRY -> {
                                                OutlinedTextField(
                                                    value = item.displayCountry ?: "",
                                                    onValueChange = {},
                                                    label = { Text("Country") },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    enabled = true,
                                                    readOnly = true,
                                                    trailingIcon = {
                                                        Icon(Icons.Default.Lock, contentDescription = "Read Only", modifier = Modifier.size(16.dp))
                                                    }
                                                )
                                            }"""
content = content.replace(old_country, new_country)

# 2. Update PUBLISHER
old_pub = """                                            org.edranor.timbrix.feature.catalog.domain.FixedFields.PUBLISHER -> {
                                                val publisherName = item.defaultCatalogFullName ?: item.defaultCatalogName ?: ""
                                                OutlinedTextField(
                                                    value = publisherName,
                                                    onValueChange = {},
                                                    label = { Text("Publisher") },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    enabled = false,
                                                )
                                            }"""

new_pub = """                                            org.edranor.timbrix.feature.catalog.domain.FixedFields.PUBLISHER -> {
                                                val publisherName = item.defaultCatalogFullName ?: item.defaultCatalogName ?: ""
                                                OutlinedTextField(
                                                    value = publisherName,
                                                    onValueChange = {},
                                                    label = { Text("Publisher") },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    enabled = true,
                                                    readOnly = true,
                                                    trailingIcon = {
                                                        Icon(Icons.Default.Lock, contentDescription = "Read Only", modifier = Modifier.size(16.dp))
                                                    }
                                                )
                                            }"""
content = content.replace(old_pub, new_pub)

# 3. Update CATALOG_REF
old_cat = """                                            org.edranor.timbrix.feature.catalog.domain.FixedFields.CATALOG_REF -> {
                                                OutlinedTextField(
                                                    value = item.catalogCode ?: "",
                                                    onValueChange = {},
                                                    label = { Text("Catalog Ref") },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    enabled = false,
                                                )
                                            }"""

new_cat = """                                            org.edranor.timbrix.feature.catalog.domain.FixedFields.CATALOG_REF -> {
                                                OutlinedTextField(
                                                    value = item.catalogCode ?: "",
                                                    onValueChange = {},
                                                    label = { Text("Catalog Ref") },
                                                    modifier = Modifier.fillMaxWidth(),
                                                    enabled = true,
                                                    readOnly = true,
                                                    trailingIcon = {
                                                        Icon(Icons.Default.Lock, contentDescription = "Read Only", modifier = Modifier.size(16.dp))
                                                    }
                                                )
                                            }"""
content = content.replace(old_cat, new_cat)

# 4. Update DENOMINATION check
old_denom_check = "if (ruleForRemovable?.autocomplete == true && !isReadOnly) {"
new_denom_check = "if (!isReadOnly) {"
content = content.replace(old_denom_check, new_denom_check)

with open(file_path, "w") as f:
    f.write(content)
