#!/usr/bin/env bash
# Omnix Bash Plugin Sample
#
# This script reads a ReferenceItemModel JSON (either a single object or an array of objects)
# from standard input (stdin), processes them, and writes a PluginResponse JSON to standard output (stdout).
# Requires: jq

# 1. Read input JSON from stdin
INPUT_JSON=$(cat)

if [ -z "$INPUT_JSON" ]; then
    echo '{"success": false, "errorMessage": "No input provided"}'
    exit 1
fi

# Ensure input is an array
IS_ARRAY=$(echo "$INPUT_JSON" | jq 'type == "array"')
if [ "$IS_ARRAY" = "false" ]; then
    INPUT_JSON=$(echo "$INPUT_JSON" | jq '[.]')
fi

# 2. Perform custom logic and construct bulkUpdates
NOW=$(date +"%Y-%m-%d %H:%M:%S")
PLUGIN_TEST="Bash Sample Plugin run at $NOW"

# Create a map of item.id -> { "PluginTest": "..." }
BULK_UPDATES=$(echo "$INPUT_JSON" | jq -c --arg test "$PLUGIN_TEST" '
  map(select(.id != null)) | 
  map({key: .id, value: { "PluginTest": $test }}) | 
  from_entries
')

NUM_ITEMS=$(echo "$BULK_UPDATES" | jq 'length')
MESSAGE="Successfully processed $NUM_ITEMS item(s) using Bash and jq!"

# 4. Construct the output response
# 5. Output the result to stdout
jq -n -c \
  --arg msg "$MESSAGE" \
  --argjson updates "$BULK_UPDATES" \
  '{ success: true, action: "UPDATE_ITEMS", bulkUpdates: $updates, displayMessage: $msg, errorMessage: null }'

exit 0
