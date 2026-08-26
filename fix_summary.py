import re

with open('shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt', 'r') as f:
    code = f.read()

code = code.replace(
'''                        Text(
                            "Status: ${summary.status ?: "UNKNOWN"}",
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                            maxLines = if (wrapValue) Int.MAX_VALUE else 1,
                            overflow = if (wrapValue) androidx.compose.ui.text.style.TextOverflow.Clip else androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )''',
'''                        Text(
                            "Status: ${summary.status ?: "UNKNOWN"}",
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )'''
)

with open('shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt', 'w') as f:
    f.write(code)

