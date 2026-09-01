with open('tools/bake_layouts.py', 'r') as f:
    code = f.read()

target = 'val BASE_SCHEMA = \\"\\"\\"" + BASE_SCHEMA + "\\"\\"\\""'
if target in code:
    code = code.replace(
        target,
        'val GENERIC_SCHEMA = \\"\\"\\"" + GENERIC_SCHEMA + "\\"\\"\\""\n\n    ' + target
    )
else:
    print("Could not find target!")

with open('tools/bake_layouts.py', 'w') as f:
    f.write(code)
