import json

def convert_field(field):
    if 'visibility' in field:
        vis = field.pop('visibility')
        scopes = {}
        
        # In detail
        in_details = vis.get('in_details', 999)
        det_vis = True
        if in_details == -1 or in_details == False:
            det_vis = False
        
        det_scope = {}
        if not det_vis:
            det_scope['visible'] = False
        
        if 'editor_width' in vis:
            det_scope['width'] = vis['editor_width']
        if 'alignment' in vis:
            det_scope['alignment'] = vis['alignment']
        if 'show_if_empty' in vis:
            det_scope['show_if_empty'] = vis['show_if_empty']
            
        if 'wrap' in field:
            det_scope['wrap'] = field['wrap']
        
        if det_scope:
            scopes['detail'] = det_scope
            
        # In edit
        in_editor = vis.get('in_editor', 999)
        ed_vis = True
        if in_editor == -1 or in_editor == False:
            ed_vis = False
            
        ed_scope = {}
        if not ed_vis:
            ed_scope['visible'] = False
            
        if 'editor_width' in vis:
            ed_scope['width'] = vis['editor_width']
            
        if 'wrap' in field:
            ed_scope['multi_line'] = field['wrap']
            
        if ed_scope:
            scopes['edit'] = ed_scope
            
        # In list
        in_lists = vis.get('in_lists', 999)
        if in_lists == -1 or in_lists == False:
            scopes['list'] = {'visible': False}
            
        # In inventory
        in_inv = vis.get('in_inventory_raw', vis.get('in_inventory', in_lists))
        if in_inv == -1 or in_inv == False:
            scopes['inventory'] = {'visible': False}
            
        # ignored
        if vis.get('ignored'):
            field['ignored'] = True
            
        field['scopes'] = scopes
        
        # Remove wrap from root as it's now in scopes
        field.pop('wrap', None)
        
    return field

def convert_json(json_str):
    try:
        data = json.loads(json_str)
        if isinstance(data, list):
            return json.dumps([convert_field(f) for f in data], indent=2)
        return json_str
    except Exception as e:
        print("Error:", e)
        return json_str

import re

for filepath in ['shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/domain/SysCategoryDefaults.kt', 'tools/bake_layouts.py']:
    with open(filepath, 'r') as f:
        content = f.read()

    def replacer(match):
        prefix = match.group(1)
        json_str = match.group(2)
        return f'{prefix} = """\n{convert_json(json_str)}\n"""'

    content = re.sub(r'(val GENERIC_SCHEMA) = """(.*?)"""', replacer, content, flags=re.DOTALL)
    content = re.sub(r'(GENERIC_SCHEMA) = """(.*?)"""', replacer, content, flags=re.DOTALL)
    
    content = re.sub(r'(val BASE_SCHEMA) = """(.*?)"""', replacer, content, flags=re.DOTALL)
    content = re.sub(r'(BASE_SCHEMA) = """(.*?)"""', replacer, content, flags=re.DOTALL)

    with open(filepath, 'w') as f:
        f.write(content)

print("Migration complete!")
