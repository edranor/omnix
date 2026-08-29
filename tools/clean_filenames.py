#!/usr/bin/env python3
import os
import sys
import re

def clean_name(name):
    # \w matches any alphanumeric character (including accented letters) and the underscore.
    # \s matches spaces. \. and \- match dot and hyphen.
    # This strips out emojis, special symbols, and non-standard punctuation.
    cleaned = re.sub(r'[^\w\s\.\-]', '', name)
    # Collapse multiple spaces into one and strip trailing/leading spaces
    cleaned = re.sub(r'\s+', ' ', cleaned).strip()
    return cleaned

def rename_in_path(target_path):
    if not os.path.exists(target_path):
        print(f"Path does not exist: {target_path}")
        return

    # Use bottom-up (topdown=False) so that we rename children before their parent directories.
    # If we renamed the parent first, the paths to the children would become invalid.
    for root, dirs, files in os.walk(target_path, topdown=False):
        for name in files:
            clean = clean_name(name)
            if clean and clean != name:
                old_path = os.path.join(root, name)
                new_path = os.path.join(root, clean)
                print(f"Renaming file: '{name}' -> '{clean}'")
                os.rename(old_path, new_path)
                
        for name in dirs:
            clean = clean_name(name)
            if clean and clean != name:
                old_path = os.path.join(root, name)
                new_path = os.path.join(root, clean)
                print(f"Renaming dir:  '{name}' -> '{clean}'")
                os.rename(old_path, new_path)

if __name__ == "__main__":
    if len(sys.argv) != 2:
        print("Usage: ./clean_filenames.py <target_directory_or_file>")
        sys.exit(1)
    
    target = sys.argv[1]
    
    if os.path.isfile(target):
        # Single file case
        dir_name = os.path.dirname(target)
        base_name = os.path.basename(target)
        clean = clean_name(base_name)
        if clean and clean != base_name:
            os.rename(target, os.path.join(dir_name, clean))
            print(f"Renaming file: '{base_name}' -> '{clean}'")
    else:
        # Directory case
        rename_in_path(target)
        # Also clean the root target directory itself if needed
        dir_name = os.path.dirname(os.path.abspath(target))
        base_name = os.path.basename(os.path.abspath(target))
        clean = clean_name(base_name)
        if clean and clean != base_name:
            os.rename(os.path.abspath(target), os.path.join(dir_name, clean))
            print(f"Renaming root dir: '{base_name}' -> '{clean}'")

    print("Done!")
