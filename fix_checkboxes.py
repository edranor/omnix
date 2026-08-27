with open('shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/SchemaEditorView.kt', 'r') as f:
    content = f.read()

# I want to replace:
#                                     if (!isSection) {
#                                         Column(
# with just:
#                                         Column(
# And then find the closing brace of that block and remove it.

# Let's do it using regex
import re
match = re.search(r'if \(!isSection\) \{\s*(Column\(\s*modifier = Modifier\.fillMaxWidth\(\),\s*verticalArrangement = Arrangement\.spacedBy\(4\.dp\),\s*\)\s*\{.*?)\n\s*\}\s*\}\s*\}', content, re.DOTALL)
if match:
    # Wait, the closing brace is hard to find with regex without proper nesting.
    # It's better to just replace the specific string:
    pass

