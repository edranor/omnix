with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/SchemaEditorView.kt", "r") as f:
    content = f.read()

section_btn = """            var showAddSection by remember { mutableStateOf(false) }
            
            TooltipBox(
                positionProvider =
                    TooltipDefaults.rememberTooltipPositionProvider(
                        positioning = androidx.compose.material3.TooltipAnchorPosition.Above,
                    ),
                tooltip = { PlainTooltip { Text("Add Section") } },
                state = rememberTooltipState(),
            ) {
                Button(onClick = { showAddSection = true }) {
                    Text("+Section")
                }
            }"""
content = content.replace(section_btn, "")
with open("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/SchemaEditorView.kt", "w") as f:
    f.write(content)
