import re

def clean_file(filepath):
    with open(filepath, "r") as f:
        content = f.read()

    # Manual string replacements for specific logic that uses scopes
    content = content.replace("field.scopes?.detail?.width ?: \"medium\"", "\"medium\"")
    content = content.replace("field.scopes?.detail?.width", "\"medium\"")
    content = content.replace("secDef.scopes?.detail?.width", "\"medium\"")
    content = content.replace("field.scopes?.detail?.wrap ?: false", "false")
    content = content.replace("field.scopes?.detail?.wrap", "false")
    content = content.replace("field.scopes?.detail?.alignment ?: \"center\"", "\"center\"")
    content = content.replace("field.scopes?.detail?.alignment", "\"center\"")
    content = content.replace("field.scopes?.detail?.showIfEmpty ?: false", "false")
    content = content.replace("field.scopes?.detail?.showIfEmpty", "false")
    content = content.replace("field.scopes?.detail?.visible != false", "true")

    # Replace `val sec = field.section?.takeIf { it.isNotBlank() } ?: defaultSection`
    content = content.replace("val sec = field.section?.takeIf { it.isNotBlank() } ?: defaultSection", "val sec = defaultSection")
    content = content.replace("val sec = field.section?.takeIf { s -> s.isNotBlank() } ?: defaultSection", "val sec = defaultSection")

    # Remove `scopes = ...` from FieldDefinition() blocks
    # We can just use a regex because the scopes blocks in these two files don't have nested commas that would break a simple regex,
    # wait, FieldScopes(...) has commas!
    # Let's write a simple parenthesis balancer!
    def remove_arg(text, arg_name):
        idx = 0
        while True:
            # Look for `arg_name = `
            match = re.search(r"\b" + arg_name + r"\s*=\s*", text[idx:])
            if not match:
                break
            start = idx + match.start()
            val_start = idx + match.end()
            
            # Find the end of the value
            # It ends at the first comma or closing parenthesis that is at the SAME nesting level as val_start.
            nesting = 0
            end = val_start
            while end < len(text):
                c = text[end]
                if c in "({[":
                    nesting += 1
                elif c in ")}]":
                    if nesting == 0:
                        break # Found the end of the argument list!
                    nesting -= 1
                elif c == ",":
                    if nesting == 0:
                        break # Found the next argument!
                end += 1
            
            # Now `start` is the beginning of `arg_name = `, `end` is the comma or closing parenthesis.
            # If it ended on a comma, we want to consume the comma too.
            if end < len(text) and text[end] == ",":
                end += 1
            
            # But wait, what if there was a comma BEFORE this argument, and this is the last argument?
            # Then we might leave a trailing comma. Kotlin allows trailing commas, so it's fine!
            
            text = text[:start] + text[end:]
            idx = start # resume from here
        return text

    content = remove_arg(content, "scopes")
    content = remove_arg(content, "section")
    content = remove_arg(content, "image_background")

    with open(filepath, "w") as f:
        f.write(content)

clean_file("shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ReferenceItemDetailsScreen.kt")
clean_file("shared/src/commonMain/kotlin/org/edranor/omnix/feature/referencedata/presentation/CategoriesViewModel.kt")

print("Cleaned args!")
