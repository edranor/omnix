with open('shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/SchemaEditorView.kt', 'r') as f:
    content = f.read()
    
# We want to wrap the inner column with CompositionLocalProvider(androidx.compose.material3.LocalMinimumInteractiveComponentSize provides 0.dp)
# But it's easier to just apply modifiers.
# Let's use LocalMinimumInteractiveComponentSize

# Wait, `LocalMinimumInteractiveComponentSize` is ExperimentalMaterial3Api in some versions, or standard in others.
# If I just change `TextButton` to `Row(modifier = Modifier.clickable { ... }.padding(...))`?
# Or maybe `Modifier.height(32.dp)` for `TextButton`?
# And for `Checkbox`, it's an internal thing.
