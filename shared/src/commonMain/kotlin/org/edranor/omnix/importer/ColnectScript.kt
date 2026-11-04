package org.edranor.omnix.importer

/**
 * Provides the embedded JavaScript source code executed by QuickJS for Colnect CSV parsing.
 */
object ColnectScript {
    /**
     * JavaScript source code string implementing `processColnectCsvContents`.
     */
    val SCRIPT = """
if (typeof cleanItem === 'undefined') {
    var cleanItem = function(item) {
        return item;
    };
}

function extractColnectId(urlOrId) {
    if (!urlOrId || String(urlOrId) === "0") return null;
    const parts = String(urlOrId).split('/');
    const lastPart = parts[parts.length - 1];
    const match = lastPart.match(/\d+/);
    return match ? match[0] : null;
}

function parseDateToNum(dateStr) {
    if (!dateStr) return null;
    const parts = dateStr.split(/[\-/. ]+/);
    if (parts.length === 0) return null;
    const yearPart = parts[0].replace(/\D/g, '');
    if (!yearPart) return null;
    if (parts.length === 1 && yearPart.length === 8) {
        const year = parseInt(yearPart.substring(0, 4), 10);
        let month = parseInt(yearPart.substring(4, 6), 10);
        let day = parseInt(yearPart.substring(6, 8), 10);
        if (month < 1) month = 1;
        if (month > 12) month = 12;
        if (day < 1) day = 1;
        if (day > 31) day = 31;
        return year * 10000 + month * 100 + day;
    }
    const year = parseInt(yearPart, 10);
    let month = 1;
    let day = 1;
    if (parts.length > 1) {
        const monthPart = parts[1].replace(/\D/g, '');
        if (monthPart) {
            month = parseInt(monthPart, 10);
            if (month < 1) month = 1;
            if (month > 12) month = 12;
        }
    }
    if (parts.length > 2) {
        const dayPart = parts[2].replace(/\D/g, '');
        if (dayPart) {
            day = parseInt(dayPart, 10);
            if (day < 1) day = 1;
            if (day > 31) day = 31;
        }
    }
    return year * 10000 + month * 100 + day;
}

function parseToDouble(valueStr) {
    if (!valueStr) return null;
    const clean = String(valueStr).replace(/,/g, ".");
    
    const trimmed = clean.trim();
    if (trimmed !== '') {
        const num = Number(trimmed);
        if (!isNaN(num)) {
            return num;
        }
    }

    const opMatch = clean.trim().match(/^([\d.]+)\s*([xX*+])\s*([\d.]+)$/);
    if (opMatch) {
        const part1 = parseFloat(opMatch[1]);
        const op = opMatch[2].toLowerCase();
        const part2 = parseFloat(opMatch[3]);
        if (!isNaN(part1) && !isNaN(part2)) {
            return op === "+" ? part1 + part2 : part1 * part2;
        }
    }

    const unicodeFractions = {
        "¼": 0.25, "½": 0.5, "¾": 0.75, "⅓": 0.333333, "⅔": 0.666667,
        "⅕": 0.2, "⅖": 0.4, "⅗": 0.6, "⅘": 0.8, "⅙": 0.166667,
        "⅚": 0.833333, "⅛": 0.125, "⅜": 0.375, "⅝": 0.625, "⅞": 0.875
    };

    if (unicodeFractions.hasOwnProperty(clean)) {
        return unicodeFractions[clean];
    }

    if (clean && clean.length > 0 && unicodeFractions.hasOwnProperty(clean[clean.length - 1])) {
        const wholePart = clean.slice(0, -1).trim();
        if (wholePart) {
            const whole = parseFloat(wholePart);
            if (!isNaN(whole)) {
                return whole + unicodeFractions[clean[clean.length - 1]];
            }
        }
    }

    const parts = clean.trim().split(/\s+/);
    if (parts.length === 2) {
        const whole = parseFloat(parts[0]);
        if (!isNaN(whole)) {
            if (unicodeFractions.hasOwnProperty(parts[1])) {
                return whole + unicodeFractions[parts[1]];
            }
            const slashParts = parts[1].split('/');
            if (slashParts.length === 2) {
                const num = parseFloat(slashParts[0]);
                const den = parseFloat(slashParts[1]);
                if (!isNaN(num) && !isNaN(den) && den !== 0) {
                    return whole + (num / den);
                }
            }
        }
    }

    const slashParts = clean.split('/');
    if (slashParts.length === 2) {
        const num = parseFloat(slashParts[0]);
        const den = parseFloat(slashParts[1]);
        if (!isNaN(num) && !isNaN(den) && den !== 0) {
            return num / den;
        }
    }

    return null;
}

function parseCatalogCode(code) {
    if (!code) return { prefix: null, number: null, suffix: null };
    const trimmed = String(code).trim();
    const match = trimmed.match(/^(.*?)(\d+(?:\.\d+)?)(.*)$/);
    if (!match) {
        return { prefix: trimmed, number: null, suffix: null };
    }
    const prefix = match[1].trim() || null;
    const number = parseFloat(match[2]);
    const suffix = match[3].trim() || null;
    return { prefix, number: isNaN(number) ? null : number, suffix };
}

function sanitizeValue(inputVal) {
    if (!inputVal) return "";
    let cleaned = String(inputVal);
    cleaned = cleaned.replace(/&amp;/g, "&").replace(/&quot;/g, '"').replace(/&lt;/g, "<").replace(/&gt;/g, ">");
    cleaned = cleaned.replace(/<br\s*\/?>/gi, ' ');
    cleaned = cleaned.replace(/<[^>]*>/g, '');
    cleaned = cleaned.replace(/\[\/?(b|i|u|url|img|color|size|font|quote|code|list|\*)(=[^\]]+)?\]/gi, '');
    cleaned = cleaned.trim().replace(/^%+/, '');
    cleaned = cleaned.replace(/\s{2,}/g, ' ').trim();
    return cleaned;
}

function parseCSVLine(line, delimiter) {
    if (!delimiter) delimiter = ',';
    const result = [];
    let current = '';
    let inQuotes = false;
    let fieldStart = true;
    for (let i = 0; i < line.length; i++) {
        const char = line[i];
        if (inQuotes) {
            if (char === '"') {
                if (i + 1 < line.length && line[i + 1] === '"') {
                    current += '"';
                    i++;
                } else {
                    inQuotes = false;
                }
            } else {
                current += char;
            }
            fieldStart = false;
        } else {
            if (char === '"') {
                if (fieldStart) {
                    inQuotes = true;
                } else {
                    current += '"';
                }
            } else if (char === delimiter) {
                result.push(current);
                current = '';
                fieldStart = true;
                continue;
            } else {
                current += char;
            }
            fieldStart = false;
        }
    }
    result.push(current);
    return result;
}

function md5(string) {
    let hash = 0;
    for (let i = 0; i < string.length; i++) {
        const char = string.charCodeAt(i);
        hash = (hash << 5) - hash + char;
        hash = hash & hash;
    }
    return (hash >>> 0).toString(16).padStart(8, '0');
}

function uuidv4() {
    return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, function(c) {
        const r = Math.random() * 16 | 0, v = c === 'x' ? r : (r & 0x3 | 0x8);
        return v.toString(16);
    });
}

function processColnectCsvContents(inputContentsStr) {
    let inputContents;
    try {
        inputContents = JSON.parse(inputContentsStr);
    } catch (e) {
        return JSON.stringify({ error: "Invalid input" });
    }
    const items = [];
    let categoryNameGlobal = "Unknown";

    for (let k = 0; k < inputContents.length; k++) {
        const fileObj = inputContents[k];
        const filePath = fileObj.filename;
        let rawContent = fileObj.content;

        let cleanContent = rawContent.replace(/^\uFEFF/, '').replace(/\r\n/g, '\n').replace(/\r/g, '\n');
        const headerRegex = /(?:^|\n)\s*(["']?Name["']?\s*([,;\t])\s*["']?Country["']?\s*\2\s*["']?Series["']?[^\n]*)/i;
        const headerMatch = cleanContent.match(headerRegex);
        if (!headerMatch) {
            continue;
        }
        const delimiter = headerMatch[2] || ',';
        const matchedLineStart = headerMatch.index + (headerMatch[0].startsWith('\n') ? 1 : 0);
        const headerStart = matchedLineStart;

        const footerRegex = /["']?END of Colnect list/i;
        const footerMatch = cleanContent.substring(headerStart).match(footerRegex);
        let validCsv = footerMatch 
            ? cleanContent.substring(headerStart, headerStart + footerMatch.index).trim() 
            : cleanContent.substring(headerStart).trim();

        const firstLine = cleanContent.split('\n')[0].trim();
        const parsedFirstCells = parseCSVLine(firstLine, delimiter);
        const firstCell = parsedFirstCells[0] ? parsedFirstCells[0].replace(/"/g, '').trim() : '';
        const onMatch = firstCell.match(/^(.+?)\s+on\s+(.+?)${'$'}/i);
        
        let categoryId, categoryName;
        if (onMatch) {
            const rawCat = onMatch[1].trim();
            categoryName = rawCat.split(' ').filter(w => w.length > 0).map(w => w.charAt(0).toUpperCase() + w.slice(1).toLowerCase()).join(' ');
            categoryId = categoryName.toLowerCase().replace(/[^a-z0-9]/g, '_');
        } else {
            const fn = filePath.toLowerCase();
            if (fn.includes("comic")) {
                categoryId = "comics";
                categoryName = "Comics";
            } else if (fn.includes("coin")) {
                categoryId = "coins";
                categoryName = "Coins";
            } else if (fn.includes("banknote")) {
                categoryId = "banknotes";
                categoryName = "Banknotes";
            } else if (fn.includes("postcard")) {
                categoryId = "postcards";
                categoryName = "Postcards";
            } else if (fn.includes("stamp")) {
                categoryId = "stamps";
                categoryName = "Stamps";
            } else {
                let base = filePath.replace(/\.[^/.]+${'$'}/, '').replace(/^.*[\\\/]/, '');
                base = base.replace(/^(colnect|omnix)[_-]/i, '');
                base = base.replace(/[_-]\d{4}.*${'$'}/, '');
                base = base.replace(/[_-]+/g, ' ').trim();
                if (base.length > 0) {
                    categoryName = base.split(' ').map(w => w.charAt(0).toUpperCase() + w.slice(1).toLowerCase()).join(' ');
                    categoryId = categoryName.toLowerCase().replace(/[^a-z0-9]/g, '_');
                } else {
                    categoryId = "collectibles";
                    categoryName = "Collectibles";
                }
            }
        }

        categoryNameGlobal = categoryName;

        const lines = validCsv.split('\n').map(l => l.trim()).filter(l => l.length > 0);
        if (lines.length === 0) continue;

        const headers = parseCSVLine(lines[0], delimiter);
        for (let i = 1; i < lines.length; i++) {
            const values = parseCSVLine(lines[i], delimiter);
            const row = {};
            for (let j = 0; j < headers.length; j++) {
                row[headers[j]] = values[j] || "";
            }

            const name = sanitizeValue(row["Name"] || "Unknown Item");
            let countryName = sanitizeValue(row["Country"] || "Unknown Country");
            if (!countryName) countryName = "Unknown Country";

            const issuedOn = sanitizeValue(row["Issued on"] || "");
            let rawFaceValue = (row["FaceValue"] || "").replace(/\*/g, " x ").replace(/\+/g, " + ").trim();
            // Normalize pre-decimal British apostrophes and erroneous s/d suffix on shillings & pence (e.g. 2'6s -> 2/6, 2'6 -> 2/6)
            rawFaceValue = rawFaceValue.replace(/['’‘´]/g, "/");
            rawFaceValue = rawFaceValue.replace(/^£?(\d+)\/(\d+(?:[½¼¾]|\.\d+|\/\d+)?)[sSdD]${'$'}/, "${'$'}1/${'$'}2");
            const faceValue = rawFaceValue.trim() ? rawFaceValue : null;
            
            const currency = (row["Currency"] || "").trim() || null;
            const link = row["Link"] || "";
            
            let faceValueNum = null;
                
            const issueYearMatch = issuedOn.match(/\d{4}/);
            const issueYear = issueYearMatch ? parseInt(issueYearMatch[0], 10) : null;
            
            let colnectId = extractColnectId(link);
            
            if (colnectId && ["coins", "banknotes", "medals", "tokens"].includes(categoryId)) {
                const combined = `${'$'}{row['Name']||''}_${'$'}{row['FaceValue']||''}_${'$'}{row['Variant']||''}_${'$'}{row['Issued on']||''}_${'$'}{row['Description']||''}_${'$'}{row['Composition']||''}_${'$'}{row['Catalog Codes']||''}_${'$'}{row['Variant Year']||''}_${'$'}{row['Variant Mint Mark']||''}_${'$'}{row['Variant Note']||''}`;
                const h = md5(combined).substring(0, 8);
                colnectId = `${'$'}{colnectId}_${'$'}{h}`;
            }
                
            const majorRoot = extractColnectId(row["Variant"] || "");
            const minorRoot = extractColnectId(row["Parent Item"] || "");
            const overprintRoot = extractColnectId(row["Overprint Variant"] || "");

            const details = { "Source": "Colnect" };
            const rawUrlId = extractColnectId(link);
            if (rawUrlId) details["ColnectGroupId"] = rawUrlId;
            if (minorRoot) details["ColnectVariantGroupId"] = minorRoot;
            if (majorRoot) details["ColnectMajorVariantGroupId"] = majorRoot;
                
            const excludedKeys = ["Name", "Country", "Issued on", "FaceValue", "Currency", "List", "Quantity", "Condition", "Public Note", "Private Note", "Catalog Codes"];
            for (const k in row) {
                if (!excludedKeys.includes(k) && row[k]) {
                    const sanitized = sanitizeValue(row[k]);
                    if (sanitized) {
                        details[k] = sanitized;
                    }
                }
            }

            const rawCatCodes = row["Catalog Codes"] || "";
            const allCatalogs = [];
            if (rawCatCodes.trim()) {
                for (const codePair of rawCatCodes.split(",")) {
                    const parts = codePair.split(":");
                    if (parts.length === 2) {
                        const val = parts[1].trim();
                        const parsed = parseCatalogCode(val);
                        allCatalogs.push({
                            "code": parts[0].trim(),
                            "name": parts[0].trim(),
                            "value": val,
                            "prefix": parsed.prefix,
                            "number": parsed.number,
                            "suffix": parsed.suffix
                        });
                    }
                }
            }

            const itemId = uuidv4();
            const exportItem = {
                "item": {
                    "id": itemId,
                    "categoryId": categoryId,
                    "categoryCode": categoryId,
                    "categoryName": categoryName,
                    "countryId": null,
                    "countryName": countryName,
                    "countryShortName": null,
                    "title": name,
                    "issueYear": issueYear,
                    "issueDate": issuedOn,
                    "issueDateNum": parseDateToNum(issuedOn),
                    "faceValue": faceValue,
                    "faceValueNum": faceValueNum,
                    "faceValueInscription": null,
                    "additionalText": null,
                    "denominationId": null,
                    "denominationName": null,
                    "denominationSymbol": null,
                    "denominationDisplayName": null,
                    "denominationIsSymbolPrefix": false,
                    "sourceId": "src_colnect",
                    "sourceRef": colnectId,
                    "majorVariantRootSourceId": majorRoot ? "src_colnect" : null,
                    "majorVariantRootSourceRef": majorRoot,
                    "minorVariantRootSourceId": minorRoot ? "src_colnect" : null,
                    "minorVariantRootSourceRef": minorRoot,
                    "overprintRootSourceId": overprintRoot ? "src_colnect" : null,
                    "overprintRootSourceRef": overprintRoot,
                    "catalogCode": null,
                    "defaultCatalogName": null,
                    "allCatalogs": allCatalogs,
                    "details": details
                },
                "exportCategory": null,
                "country": {
                    "id": `co_${'$'}{md5(countryName).substring(0, 8)}`, 
                    "name": countryName,
                    "code": null,
                    "displayName": null,
                    "shortName": null
                },
                "denomination": currency ? {
                    "id": `den_${'$'}{md5(countryName + "_" + currency).substring(0, 8)}`,
                    "countryId": `co_${'$'}{md5(countryName).substring(0, 8)}`,
                    "name": currency,
                    "symbol": null,
                    "displayName": null,
                    "isSymbolPrefix": false,
                    "baseMultiplier": 1.0
                } : null,
                "source": {
                    "id": "src_colnect",
                    "name": "Colnect",
                    "code": "colnect"
                }
            };
            var processedItem = (typeof cleanItem === 'function') ? cleanItem(exportItem) : exportItem;
            if (processedItem) {
                items.push(processedItem);
            }
        }
    }

    const outputData = {
        "source": "Omnix",
        "version": "1.0",
        "dbSchemaVersion": 2,
        "categoryName": categoryNameGlobal,
        "items": items
    };
    
    return JSON.stringify(outputData);
}

if (typeof processCsvContents === 'undefined') {
    var processCsvContents = processColnectCsvContents;
}
"""
}
