import re

file_path = "/home/robert/IdeaProjects/omnix/shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/LayoutElementsEditor.kt"
with open(file_path, "r") as f:
    content = f.read()

replacement = """                                        OutlinedTextField(
                                            value = element.caption ?: "",
                                            onValueChange = { newValue ->
                                                val newLayout = layoutElements.map {
                                                    if (it.id == element.id) element.copy(caption = newValue.takeIf { s -> s.isNotBlank() }) else it
                                                }
                                                onUpdateLayoutElements(newLayout)
                                            },
                                            label = { Text("Caption Expression") },
                                            placeholder = { Text("e.g. \\${item.catalog_ref}") },
                                            modifier = Modifier.fillMaxWidth().height(56.dp),
                                            textStyle = MaterialTheme.typography.bodySmall,
                                            singleLine = true
                                        )

                                        Spacer(modifier = Modifier.height(12.dp))

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Size", style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(80.dp))
                                            
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                val widths = listOf("small", "medium", "large", "x-large", "full")
                                                widths.forEach { w ->
                                                    FilterChip(
                                                        selected = element.width == w,
                                                        onClick = {
                                                            val newLayout = layoutElements.map {
                                                                if (it.id == element.id) element.copy(width = w) else it
                                                            }
                                                            onUpdateLayoutElements(newLayout)
                                                        },
                                                        label = { Text(w, style = MaterialTheme.typography.labelSmall) },
                                                        modifier = Modifier.height(24.dp)
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(8.dp))

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text("Alignment", style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(80.dp))
                                            
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                TooltipIconButton("Left", onClick = {
                                                    val newLayout = layoutElements.map { if (it.id == element.id) element.copy(alignment = "left") else it }
                                                    onUpdateLayoutElements(newLayout)
                                                }, modifier = Modifier.size(32.dp)) {
                                                    Icon(Icons.AutoMirrored.Outlined.FormatAlignLeft, contentDescription = "Left", tint = if (element.alignment == "left") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                                                }
                                                TooltipIconButton("Center", onClick = {
                                                    val newLayout = layoutElements.map { if (it.id == element.id) element.copy(alignment = "center") else it }
                                                    onUpdateLayoutElements(newLayout)
                                                }, modifier = Modifier.size(32.dp)) {
                                                    Icon(Icons.Outlined.FormatAlignCenter, contentDescription = "Center", tint = if (element.alignment == "center") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                                                }
                                                TooltipIconButton("Right", onClick = {
                                                    val newLayout = layoutElements.map { if (it.id == element.id) element.copy(alignment = "right") else it }
                                                    onUpdateLayoutElements(newLayout)
                                                }, modifier = Modifier.size(32.dp)) {
                                                    Icon(Icons.AutoMirrored.Outlined.FormatAlignRight, contentDescription = "Right", tint = if (element.alignment == "right") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                                                }
                                            }
                                        }"""

pattern = re.compile(r'Text\(\s*"Additional gallery settings coming soon...",\s*style = MaterialTheme\.typography\.bodySmall,\s*color = MaterialTheme\.colorScheme\.onSurfaceVariant,?\s*\)')
content = pattern.sub(replacement, content)

with open(file_path, "w") as f:
    f.write(content)

print("Patched!")
