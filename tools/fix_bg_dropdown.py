filepath = "shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ColumnSettingsPanel.kt"
with open(filepath, "r") as f:
    content = f.read()

# Replace currentValue?.replaceFirstChar { it.uppercase() } ?: "Default (Schema)"
# with (currentValue ?: "black").replaceFirstChar { it.uppercase() }
content = content.replace(
    'currentValue?.replaceFirstChar { it.uppercase() } ?: "Default (Schema)"',
    '(currentValue ?: "black").replaceFirstChar { it.uppercase() }'
)

# Replace listOf(null, "black", "white", "transparent").forEach { bg ->
# with listOf("black", "white", "transparent").forEach { bg ->
content = content.replace(
    'listOf(null, "black", "white", "transparent").forEach { bg ->',
    'listOf("black", "white", "transparent").forEach { bg ->'
)

# Replace text = { androidx.compose.material3.Text(bg?.replaceFirstChar { it.uppercase() } ?: "Default (Schema)") }
# with text = { androidx.compose.material3.Text(bg.replaceFirstChar { it.uppercase() }) }
content = content.replace(
    'text = { androidx.compose.material3.Text(bg?.replaceFirstChar { it.uppercase() } ?: "Default (Schema)") }',
    'text = { androidx.compose.material3.Text(bg.replaceFirstChar { it.uppercase() }) }'
)

with open(filepath, "w") as f:
    f.write(content)
print("Fixed ImageBackgroundDropdown")
