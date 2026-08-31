import re

file_path = "/home/robert/IdeaProjects/omnix/shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/LayoutElementsEditor.kt"
with open(file_path, "r") as f:
    content = f.read()

replacement = """                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Size", style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(80.dp))
                                            
                                            androidx.compose.foundation.layout.Box(modifier = Modifier.weight(1f)) {
                                                var expanded by remember { mutableStateOf(false) }
                                                androidx.compose.material3.OutlinedButton(
                                                    onClick = { expanded = true },
                                                    modifier = Modifier.fillMaxWidth().height(40.dp),
                                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(element.width, style = MaterialTheme.typography.labelMedium)
                                                        Icon(Icons.Outlined.ArrowDropDown, contentDescription = "Select Size")
                                                    }
                                                }
                                                androidx.compose.material3.DropdownMenu(
                                                    expanded = expanded,
                                                    onDismissRequest = { expanded = false }
                                                ) {
                                                    val widths = listOf("tiny", "x-small", "small", "medium", "large", "x-large", "full")
                                                    widths.forEach { w ->
                                                        androidx.compose.material3.DropdownMenuItem(
                                                            text = { Text(w) },
                                                            onClick = {
                                                                val newLayout = layoutElements.map {
                                                                    if (it.id == element.id) element.copy(width = w) else it
                                                                }
                                                                onUpdateLayoutElements(newLayout)
                                                                expanded = false
                                                            }
                                                        )
                                                    }
                                                }
                                            }
                                        }"""

pattern = re.compile(r'Row\(\s*verticalAlignment = Alignment\.CenterVertically,\s*modifier = Modifier\.fillMaxWidth\(\)\s*\)\s*\{\s*Text\("Size", style = MaterialTheme\.typography\.bodySmall, modifier = Modifier\.width\(80\.dp\)\)\s*Row\(\s*modifier = Modifier\.weight\(1f\),\s*horizontalArrangement = Arrangement\.spacedBy\(4\.dp\)\s*\)\s*\{\s*val widths = listOf\("tiny", "small", "medium", "large", "x-large", "full"\)\s*widths\.forEach \{ w ->\s*FilterChip\(\s*selected = element\.width == w,\s*onClick = \{\s*val newLayout = layoutElements\.map \{\s*if \(it\.id == element\.id\) element\.copy\(width = w\) else it\s*\}\s*onUpdateLayoutElements\(newLayout\)\s*\},\s*label = \{ Text\(w, style = MaterialTheme\.typography\.labelSmall\) \},\s*modifier = Modifier\.height\(24\.dp\)\s*\)\s*\}\s*\}\s*\}')
content = pattern.sub(replacement, content)

with open(file_path, "w") as f:
    f.write(content)

print("Patched ImageNode size dropdown!")
