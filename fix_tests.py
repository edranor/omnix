import os
import re

def add_import_if_missing(content, import_stmt):
    if import_stmt not in content:
        # Find the last import statement or the package declaration
        last_import = content.rfind('import ')
        if last_import != -1:
            end_of_line = content.find('\n', last_import)
            content = content[:end_of_line + 1] + import_stmt + '\n' + content[end_of_line + 1:]
        else:
            pkg_idx = content.find('package ')
            if pkg_idx != -1:
                end_of_line = content.find('\n', pkg_idx)
                content = content[:end_of_line + 1] + '\n' + import_stmt + '\n' + content[end_of_line + 1:]
    return content

def process_file(filepath):
    with open(filepath, 'r') as f:
        content = f.read()

    orig_content = content

    content = re.sub(r'categoryId\s*=\s*"([^"]+)"', r'categoryId = CategoryId("\1")', content)
    content = re.sub(r'countryId\s*=\s*"([^"]+)"', r'countryId = CountryId("\1")', content)
    content = re.sub(r'denominationId\s*=\s*"([^"]+)"', r'denominationId = DenominationId("\1")', content)
    content = re.sub(r'sourceId\s*=\s*"([^"]+)"', r'sourceId = SourceId("\1")', content)
    
    # Replace details JsonObject creation
    content = re.sub(r'details\s*=\s*kotlinx\.serialization\.json\.buildJsonObject\s*\{[^\}]*\}', r'details = emptyMap()', content)
    content = re.sub(r'details\s*=\s*JsonObject\s*\(\s*emptyMap\s*\(\)\s*\)', r'details = emptyMap()', content)
    content = re.sub(r'details\s*=\s*JsonObject\s*\(\s*emptyMap<String,\s*JsonElement>\(\)\s*\)', r'details = emptyMap()', content)
    
    if "ParseJsonToStateTest.kt" in filepath:
        content = content.replace('val sectionVal = rawObj["section"] ?: "other"', 'val sectionVal = rawObj["section"]?.jsonPrimitive?.content ?: "other"')
        content = add_import_if_missing(content, 'import kotlinx.serialization.json.jsonPrimitive')

    if "CategoryId(" in content:
        content = add_import_if_missing(content, 'import org.edranor.omnix.feature.catalog.domain.CategoryId')
    if "CountryId(" in content:
        content = add_import_if_missing(content, 'import org.edranor.omnix.feature.catalog.domain.CountryId')
    if "DenominationId(" in content:
        content = add_import_if_missing(content, 'import org.edranor.omnix.feature.catalog.domain.DenominationId')
    if "SourceId(" in content:
        content = add_import_if_missing(content, 'import org.edranor.omnix.feature.catalog.domain.SourceId')

    if content != orig_content:
        with open(filepath, 'w') as f:
            f.write(content)

def main():
    test_dir = 'shared/src/jvmTest/kotlin'
    for root, dirs, files in os.walk(test_dir):
        for file in files:
            if file.endswith('.kt'):
                process_file(os.path.join(root, file))

if __name__ == "__main__":
    main()
