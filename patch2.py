with open('tools/bake_layouts.py', 'r') as f:
    code = f.read()

code = code.replace(
    'val BASE_SCHEMA = \\"\\"\\"" + BASE_SCHEMA + "\\"\\"\\""',
    'val GENERIC_SCHEMA = \\"\\"\\"" + GENERIC_SCHEMA + "\\"\\"\\""\n\n    val BASE_SCHEMA = \\"\\"\\"" + BASE_SCHEMA + "\\"\\"\\""'
)

with open('tools/bake_layouts.py', 'w') as f:
    f.write(code)
