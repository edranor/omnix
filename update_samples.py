import re

# Update Python
with open('plugins/samples/sample_plugin.py', 'r') as f:
    py_content = f.read()

py_content = re.sub(
    r'(# 3\. Perform your custom logic here!.*?)message = f"Successfully processed',
    r'# 3. Perform your custom logic here!\n        # (e.g., querying an API, opening a browser, parsing data)\n        import datetime\n        now = datetime.datetime.now().strftime("%Y-%m-%d %H:%M:%S")\n        message = f"Successfully processed',
    py_content,
    flags=re.DOTALL
)

py_content = py_content.replace(
    '"success": True,\n            "displayMessage": message,',
    '"success": True,\n            "action": "UPDATE_ITEM",\n            "updates": {\n                "PluginTest": f"Python Sample Plugin run at {now}"\n            },\n            "displayMessage": message,'
)
with open('plugins/samples/sample_plugin.py', 'w') as f:
    f.write(py_content)


# Update JS
with open('plugins/samples/sample_plugin.js', 'r') as f:
    js_content = f.read()

js_content = re.sub(
    r'(# 3\. Perform your custom logic here!.*?)const message = `Successfully processed',
    r'// 3. Perform your custom logic here!\n        // (e.g., querying an API, opening a browser, parsing data)\n        const now = new Date().toLocaleString();\n        const message = `Successfully processed',
    js_content,
    flags=re.DOTALL
)
# wait, the regex was looking for # instead of //, let's just use string replace.
