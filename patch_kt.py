import sys

kotlin_file = 'shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/SysCategoryDefaults.kt'
with open('generic_schema.json', 'r') as f:
    generic_schema = f.read().strip()

with open(kotlin_file, 'r') as f:
    kt_code = f.read()

kt_code = kt_code.replace('    val BASE_SCHEMA =', f'    val GENERIC_SCHEMA = """{generic_schema}"""\n\n    val BASE_SCHEMA =')

with open(kotlin_file, 'w') as f:
    f.write(kt_code)
