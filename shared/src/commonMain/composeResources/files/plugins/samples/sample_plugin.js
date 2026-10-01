#!/usr/bin/env node
/**
 * Omnix Node.js Plugin Sample
 * 
 * This script reads a ReferenceItemModel JSON (either a single object or an array of objects)
 * from standard input (stdin), processes them, and writes a PluginResponse JSON to standard output (stdout).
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
        const parsedData = JSON.parse(inputData);
        const items = Array.isArray(parsedData) ? parsedData : (typeof parsedData === 'object' ? [parsedData] : []);
        
        const bulkUpdates = {};

        // 2. Process each item in the payload
        for (let item of items) {
            if (!item.id) continue;
            
            const title = item.title || "Unknown Item";
            const country = item.countryName || "Unknown Country";
            
            // 3. Perform your custom logic here!
            const now = new Date().toLocaleString();
            
            // Construct the mutated properties to be updated
            const updates = {
                "PluginTest": `Node.js Sample Plugin run at ${now}`
            };
            
            bulkUpdates[item.id] = updates;
        }

        // 4. Construct the output response
        const response = {
            success: true,
            action: "UPDATE_ITEMS",
            bulkUpdates: bulkUpdates,
            displayMessage: `Successfully processed ${Object.keys(bulkUpdates).length} item(s) using Node.js!`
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
