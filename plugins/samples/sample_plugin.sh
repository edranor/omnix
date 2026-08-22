#!/usr/bin/env bash
# Omnix Bash Plugin Sample
#
# This script reads a ReferenceItemModel JSON from standard input (stdin),
# processes it using 'jq', and writes a PluginResponse JSON to standard output (stdout).
# Requires: jq

# 1. Read input JSON from stdin
INPUT_JSON=$(cat)

if [ -z "$INPUT_JSON" ]; then
    echo '{"success": false, "errorMessage": "No input provided"}'
    exit 1
fi

# 2. Extract needed fields using jq
# -r removes quotes around the string output
TITLE=$(echo "$INPUT_JSON" | jq -r '.title // "Unknown Item"')
COUNTRY=$(echo "$INPUT_JSON" | jq -r '.countryName // "Unknown Country"')

# 3. Perform your custom logic here!
MESSAGE="Successfully processed '${TITLE}' from ${COUNTRY} using Bash and jq!"
NOW=$(date +"%Y-%m-%d %H:%M:%S")
PLUGIN_TEST="Bash Sample Plugin run at $NOW"

# 4. Construct the output response
# 5. Output the result to stdout
jq -n \
  --arg msg "$MESSAGE" \
  --arg test "$PLUGIN_TEST" \
  '{ success: true, action: "UPDATE_ITEM", updates: { "PluginTest": $test }, displayMessage: $msg, errorMessage: null }'

exit 0
