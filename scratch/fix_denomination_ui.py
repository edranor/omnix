import sys

file_path = "shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/ui/EditItemDialog.kt"
with open(file_path, "r") as f:
    content = f.read()

# 1. Inside EditDetailsTab (around line 636)
content = content.replace("denominationText = newValue", "onDenominationTextChange(newValue)")
# 2. Inside EditDetailsTab (around line 666)
content = content.replace("denominationText = selectionOption", "onDenominationTextChange(selectionOption)")
# 3. Inside EditDetailsTab (around line 677)
content = content.replace("denominationText = it", "onDenominationTextChange(it)")

# 4. Where EditDetailsTab is called (around line 306)
old_call = """                            EditDetailsTab(
                                title = title,
                                onTitleChange = { title = it },
                                issueDate = issueDate,
                                onIssueDateChange = { issueDate = it },
                                faceValue = faceValue,
                                onFaceValueChange = { faceValue = it },"""

new_call = """                            EditDetailsTab(
                                title = title,
                                onTitleChange = { title = it },
                                issueDate = issueDate,
                                onIssueDateChange = { issueDate = it },
                                faceValue = faceValue,
                                onFaceValueChange = { faceValue = it },
                                denominationText = denominationText,
                                onDenominationTextChange = { denominationText = it },"""

if old_call in content:
    content = content.replace(old_call, new_call)
else:
    print("WARNING: Could not find EditDetailsTab call")

with open(file_path, "w") as f:
    f.write(content)
