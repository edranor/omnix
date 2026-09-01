with open('generic_schema.json', 'r') as f:
    generic_schema = f.read().strip()

with open('tools/bake_layouts.py', 'r') as f:
    py_code = f.read()

py_code = py_code.replace(
    'kt_code = """@file:Suppress', 
    f'GENERIC_SCHEMA = """{generic_schema}"""\n\nkt_code = """@file:Suppress'
)
py_code = py_code.replace(
    'val BASE_SCHEMA = \\"""""" + BASE_SCHEMA + """\\"""',
    'val GENERIC_SCHEMA = \\"""""" + GENERIC_SCHEMA + """\\"""\n\n    val BASE_SCHEMA = \\"""""" + BASE_SCHEMA + """\\"""'
)

with open('tools/bake_layouts.py', 'w') as f:
    f.write(py_code)
