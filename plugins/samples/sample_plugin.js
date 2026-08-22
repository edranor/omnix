#!/usr/bin/env node
/**
 * Omnix Node.js Plugin Sample
 * 
 * This script reads a ReferenceItemModel JSON from standard input (stdin),
 * processes it, and writes a PluginResponse JSON to standard output (stdout).
 */
const fs = require('fs');

function main() {
    // 1. Read input JSON from stdin
    const inputData = fs.readFileSync(0, 'utf-8').trim();
    if (!inputData) {
        console.error(JSON.stringify({ success: false, errorMessage: "No input provided" }));
        process.exit(1);
    }

    try {
        const item = JSON.parse(inputData);
        
        // 2. Extract needed fields
        const title = item.title || "Unknown Item";
        const country = item.countryName || "Unknown Country";
        
        // 3. Perform your custom logic here!
        const now = new Date().toLocaleString();
        const message = `Successfully processed '${title}' from ${country} using Node.js!`;

        // 4. Construct the output response
        const response = {
            success: true,
            action: "UPDATE_ITEM",
            updates: {
                "PluginTest": `Node.js Sample Plugin run at ${now}`
            },
            displayMessage: message,
            errorMessage: null
        };
        
        // 5. Output the result to stdout
        console.log(JSON.stringify(response));
        process.exit(0);
        
    } catch (e) {
        console.log(JSON.stringify({ success: false, errorMessage: e.message }));
        process.exit(1);
    }
}

main();
