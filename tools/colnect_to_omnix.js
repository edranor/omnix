if (typeof cleanItem === 'undefined') {
    var cleanItem = function(item) {
        return item;
    };
}

if (typeof processOcfContents === 'undefined' && typeof require === 'function') {
    try {
        var ocfMod = require('./ocf_to_omnix.js');
        if (ocfMod && typeof ocfMod.processOcfContents === 'function') {
            var processOcfContents = ocfMod.processOcfContents;
        }
    } catch (e) {}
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
    cleaned = cleaned.replace(/\(\s+/g, "(").replace(/\s+\)/g, ")");
    cleaned = cleaned.trim().replace(/^%+/, '');
    cleaned = cleaned.replace(/\s{2,}/g, ' ').trim();
    return cleaned;
}

function normalizeStampPerforation(rawPerf) {
    if (!rawPerf) return "";
    let perf = sanitizeValue(rawPerf);
    if (!perf) return "";
    perf = perf.replace(/(\d+)\s+1\/2\b/g, "$1½")
        .replace(/(\d+)\s+1\/4\b/g, "$1¼")
        .replace(/(\d+)\s+3\/4\b/g, "$1¾")
        .replace(/(\d+)\s+1\/3\b/g, "$1⅓")
        .replace(/(\d+)\s+2\/3\b/g, "$1⅔");
    perf = perf.replace(/(\d+(?:[.,]\d+|[½¼¾⅓⅔])?)\s*[xX]\s*(\d+(?:[.,]\d+|[½¼¾⅓⅔])?)/g, "$1 × $2");
    perf = perf.replace(/^imperforate\b/i, "Imperforate")
        .replace(/^imperf(?:\.|\b)/i, "Imperforate")
        .replace(/^comb\b/i, "Comb")
        .replace(/^line\b/i, "Line")
        .replace(/^harrow\b/i, "Harrow")
        .replace(/^roulette\b/i, "Roulette")
        .replace(/^serpentine\b/i, "Serpentine")
        .replace(/^die\s*cut\b/i, "Die Cut")
        .replace(/^syncopated\b/i, "Syncopated")
        .replace(/^pin\b/i, "Pin");
    return perf.replace(/\s{2,}/g, " ").trim();
}

function normalizeCommaList(rawList) {
    if (!rawList) return "";
    const parts = sanitizeValue(rawList).split(",");
    const seen = {};
    const out = [];
    for (let i = 0; i < parts.length; i++) {
        const token = parts[i].trim();
        if (!token) continue;
        const key = token.toLowerCase();
        if (!seen[key]) {
            seen[key] = true;
            out.push(token);
        }
    }
    return out.join(", ");
}

// Precompiled stamp normalization constants (avoid per-row allocations)
var STAMP_FV_TRAILING_REGEX = /\s*[-–—,:]\s*(?:(?:£|\$|€)\s*\d+(?:[.,]\d+|\s+\d+\/\d+|\/\d+|[½¼¾⅓⅔])?|\d+\s+\d+\s*\/\s*\d+\s*(?:d|p|c|ct|cts|s|f|fr|pf|kr)?|\d+\s*\/\s*\d+(?:\s*(?:d|p|s))?|[½¼¾⅓⅔]\s*(?:d|p|c|s)?|\d+(?:[.,]\d+|[½¼¾⅓⅔])?\s*(?:d|p|c|ct|cts|s|f|fr|pf|kr|st|nd))\s*$/i;
var STAMP_FV_LEADING_DASH_REGEX = /^(?:(?:£|\$|€)\s*\d+(?:[.,]\d+|\s+\d+\/\d+|\/\d+|[½¼¾⅓⅔])?|\d+\s+\d+\s*\/\s*\d+\s*(?:d|p|c|ct|cts|s|f|fr|pf|kr)?|\d+\s*\/\s*\d+(?:\s*(?:d|p|s))?|[½¼¾⅓⅔]\s*(?:d|p|c|s)?|\d+(?:[.,]\d+|[½¼¾⅓⅔])?\s*(?:d|p|c|ct|cts|s|f|fr|pf|kr|st|nd))\s*[-–—,:]\s+/i;
var STAMP_FV_LEADING_SPACE_REGEX = /^(?:(?:£|\$|€)\s*\d+(?:[.,]\d+|\s+\d+\/\d+|\/\d+|[½¼¾⅓⅔])?|\d+\s+\d+\s*\/\s*\d+\s*(?:d|p|c|ct|cts|s|f|fr|pf|kr)?|\d+\s*\/\s*\d+(?:\s*(?:d|p|s))?|[½¼¾⅓⅔]\s*(?:d|p|c|s)?|\d+(?:[.,]\d+|[½¼¾⅓⅔])?\s*(?:d|p|c|ct|cts|s|f|fr|pf|kr|st|nd))\s+/i;
var STAMP_FV_PURE_REGEX = /^(?:(?:£|\$|€)\s*\d+(?:[.,]\d+|\s+\d+\/\d+|\/\d+|[½¼¾⅓⅔])?|\d+\s+\d+\s*\/\s*\d+\s*(?:d|p|c|ct|cts|s|f|fr|pf|kr)?|\d+\s*\/\s*\d+(?:\s*(?:d|p|s))?|[½¼¾⅓⅔]\s*(?:d|p|c|s)?|\d+(?:[.,]\d+|[½¼¾⅓⅔])?\s*(?:d|p|c|ct|cts|s|f|fr|pf|kr|st|nd))$/i;
var STAMP_ERA_PREFIX_REGEX = /^(?:pre-?decimal|decimal)\s+/i;
var STAMP_MONARCH_PREFIX_REGEX = /^(?:(?:king\s+)?(?:george\s+(?:vi|v|iv|iii|ii|i)|edward\s+(?:viii|vii|vi)|william\s+iv|charles\s+iii)|(?:queen\s+)?(?:elizabeth\s+ii|victoria))\s*[-–—:]\s+/i;
var STAMP_VARIETY_KEYWORDS_SRC = "\\b(?:watermark(?:ed)?|wmk\\.?|phosphor(?:ized)?|graphite|perf(?:oration)?\\.?(?=\\s*\\d|\\b)|imperf(?:orate|\\.)?|overprint(?:ed)?|ovpt\\.?|surcharg(?:e|ed)|booklet\\s+pane|coil\\s+(?:strip|join|leader|stamp)|mini(?:ature)?\\s*sheet|se-tenant|gutter\\s+(?:pair|block)|plate\\s*\\d+|die\\s+[ivx\\d]+|type\\s+[ivx\\d]+|sideways\\s+watermark|inverted\\s+(?:watermark|overprint|center|frame)|upright\\s+watermark|chalky\\s+paper|ordinary\\s+paper|glazed\\s+paper|(?:original|mint|no|arabic|pva|dextrin|tropical)\\s+gum|fluorescent\\s+paper|tête-bêche|tete-beche|(?:horizontal|vertical|gutter|se-tenant|coil|imperforate)\\s+pair|block\\s+of\\s+\\d+|strip\\s+of\\s+\\d+|fdc|bisect(?:ed)?|half\\s+on\\s+cover|on\\s+cover|on\\s+piece)\\b";
var STAMP_VARIETY_PAREN_REGEX = new RegExp("\\(\\s*([^()]*" + STAMP_VARIETY_KEYWORDS_SRC + "[^()]*)\\s*\\)", "gi");
var STAMP_VARIETY_DASH_REGEX = new RegExp("(?:\\s+[-–—]\\s+|\\s*[–—]\\s*)([^-–—]*" + STAMP_VARIETY_KEYWORDS_SRC + "[^-–—]*)\\s*$", "i");
var STAMP_KNOWN_EMISSIONS = {
    "postage due": "Postage Due",
    "to pay": "Postage Due",
    "definitive": "Definitive",
    "commemorative": "Commemorative",
    "air mail": "Air Mail",
    "airmail": "Air Mail",
    "official": "Official",
    "semi-postal": "Semi-Postal",
    "parcel post": "Parcel Post",
    "newspaper": "Newspaper",
    "express": "Express",
    "special delivery": "Special Delivery",
    "registration": "Registration",
    "war tax": "War Tax",
    "revenue": "Revenue"
};

var STAMP_TECHNICAL_SUBJECT_REGEX = /^(?:overprint(?:ed)?|ovpt\.?|surcharg(?:e|ed)|provisional|specimen|perfin|precancel(?:led|ed)?|watermark(?:ed)?|wmk\.?|perforat(?:ion|ed)|imperforate|booklet\s+pane|mini(?:ature)?\s*sheet|se-tenant|gutter\s+pair|tête-bêche|tete-beche|bisect(?:ed)?|half\s+on\s+cover|diagonal\s+half\s+on\s+cover|inverted\s+(?:overprint|watermark)|double\s+overprint|sideways\s+watermark|black\s+overprint|red\s+overprint|blue\s+overprint)\b/i;

function resolveStampName(rawName, series, emission, faceValue) {
    let candidate = sanitizeValue(rawName || "");
    if (!candidate || candidate.toLowerCase() === "unknown item") {
        return { subject: null, additionalText: null, inferredEmission: null };
    }

    let additionalParts = [];
    candidate = candidate.replace(STAMP_VARIETY_PAREN_REGEX, function (_full, inner) {
        const trimmed = (inner || "").trim();
        if (trimmed) additionalParts.push(trimmed);
        return "";
    }).replace(/\s{2,}/g, " ").trim();

    const varMatch = candidate.match(STAMP_VARIETY_DASH_REGEX);
    if (varMatch && varMatch.index > 0) {
        const beforeVar = candidate.slice(0, varMatch.index).trim();
        const varTail = varMatch[1].trim();
        if (beforeVar && varTail) {
            additionalParts.push(varTail);
            candidate = beforeVar;
        }
    }

    const monarchMatch = candidate.match(STAMP_MONARCH_PREFIX_REGEX);
    if (monarchMatch) {
        const rem = candidate.slice(monarchMatch[0].length).trim();
        if (rem) candidate = rem;
    }

    const leadDashMatch = candidate.match(STAMP_FV_LEADING_DASH_REGEX);
    if (leadDashMatch) {
        const rem = candidate.slice(leadDashMatch[0].length).trim();
        if (rem) candidate = rem;
    } else {
        const leadSpMatch = candidate.match(STAMP_FV_LEADING_SPACE_REGEX);
        if (leadSpMatch) {
            const rem = candidate.slice(leadSpMatch[0].length).trim();
            if (rem) candidate = rem.replace(STAMP_ERA_PREFIX_REGEX, "").trim() || rem;
        }
    }

    // Strip trailing face-value clauses like "King George VI - 1/2d", "Fly Agaric - 10p", "Stamp - 2/6"
    const stripped = candidate.replace(STAMP_FV_TRAILING_REGEX, "").trim();
    if (stripped.length > 0) {
        candidate = stripped;
    }

    const additionalJoined = additionalParts.length > 0 ? additionalParts.join("; ") : null;

    // If the entire remaining candidate is just a face value or matches the item's faceValue, drop it
    if (STAMP_FV_PURE_REGEX.test(candidate)) {
        return { subject: null, additionalText: additionalJoined, inferredEmission: null };
    }
    if (faceValue) {
        const fvClean = String(faceValue).trim().toLowerCase();
        if (fvClean && candidate.toLowerCase() === fvClean) {
            return { subject: null, additionalText: additionalJoined, inferredEmission: null };
        }
    }

    const candLower = candidate.toLowerCase();
    const emissionLower = sanitizeValue(emission || "").toLowerCase();
    if ((emissionLower && candLower === emissionLower) || STAMP_KNOWN_EMISSIONS[candLower]) {
        return { subject: null, additionalText: additionalJoined, inferredEmission: STAMP_KNOWN_EMISSIONS[candLower] || null };
    }

    const seriesLower = sanitizeValue(series || "").toLowerCase();
    if (seriesLower) {
        const seriesNoEra = seriesLower.replace(/\b(?:pre-?decimal|decimal)\s+/g, "");
        if (
            candLower === seriesLower ||
            candLower === seriesNoEra ||
            seriesLower.indexOf(candLower + " -") === 0 ||
            seriesLower.indexOf(candLower + " –") === 0 ||
            seriesLower.indexOf(candLower + ":") === 0 ||
            seriesLower.endsWith("- " + candLower) ||
            seriesLower.endsWith("– " + candLower) ||
            seriesNoEra.endsWith("- " + candLower) ||
            seriesNoEra.endsWith("– " + candLower)
        ) {
            return { subject: null, additionalText: additionalJoined, inferredEmission: null };
        }
    }

    if (STAMP_TECHNICAL_SUBJECT_REGEX.test(candidate)) {
        additionalParts.push(candidate);
        return { subject: null, additionalText: additionalParts.join("; "), inferredEmission: null };
    }

    return { subject: candidate, additionalText: additionalJoined, inferredEmission: null };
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

function convertColnectRowToOcfItem(row, categoryId, categoryName) {
    const name = sanitizeValue(row["Name"] || "Unknown Item");
    let countryName = sanitizeValue(row["Country"] || "Unknown Country");
    if (!countryName) countryName = "Unknown Country";

    const issuedOn = sanitizeValue(row["Issued on"] || "");
    let rawFaceValue = (row["FaceValue"] || "").replace(/\*/g, " x ").replace(/\+/g, " + ").trim();
    if (/['’‘´]/.test(rawFaceValue)) {
        rawFaceValue = rawFaceValue.replace(/['’‘´]/g, "/");
        rawFaceValue = rawFaceValue.replace(/^£?(\d+)\/(\d+(?:[½¼¾]|\.\d+|\/\d+)?)[sSdD]?$/, "$1/$2");
    } else {
        rawFaceValue = rawFaceValue.replace(/^£?(\d+)\/(\d+(?:[½¼¾]|\.\d+|\/\d+)?)[sS]$/, "$1/$2");
    }
    const faceValue = rawFaceValue.trim() ? rawFaceValue : null;

    const currency = (row["Currency"] || "").trim() || null;
    const link = row["Link"] || "";

    const issueYearMatch = issuedOn.match(/\d{4}/);
    const issueYear = issueYearMatch ? parseInt(issueYearMatch[0], 10) : null;

    let colnectId = extractColnectId(link);

    if (colnectId && ["coins", "banknotes", "medals", "tokens"].includes(categoryId)) {
        const combined = `${row['Name']||''}_${row['FaceValue']||''}_${row['Variant']||''}_${row['Issued on']||''}_${row['Description']||''}_${row['Composition']||''}_${row['Catalog Codes']||''}_${row['Variant Year']||''}_${row['Variant Mint Mark']||''}_${row['Variant Note']||''}`;
        const h = md5(combined).substring(0, 8);
        colnectId = `${colnectId}_${h}`;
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
            let sanitized = sanitizeValue(row[k]);
            if (categoryId === "stamps" && sanitized) {
                if (k === "Perforation") {
                    sanitized = normalizeStampPerforation(sanitized);
                } else if (k === "Colors" || k === "Themes") {
                    sanitized = normalizeCommaList(sanitized);
                }
            }
            if (sanitized) {
                details[k] = sanitized;
            }
        }
    }

    let resolvedTitle = name;
    let resolvedSubject = null;
    let resolvedAdditionalText = null;
    if (categoryId === "stamps") {
        resolvedTitle = null;
        const stampNameResult = resolveStampName(
            row["Name"],
            details["Series"] || row["Series"],
            details["Emission"] || row["Emission"],
            faceValue
        );
        resolvedSubject = stampNameResult.subject;
        resolvedAdditionalText = stampNameResult.additionalText;
        if (!details["Emission"] && stampNameResult.inferredEmission) {
            details["Emission"] = stampNameResult.inferredEmission;
        }
    }

    const rawCatCodes = (row["Catalog Codes"] || "").trim();

    // Optional personal collection / inventory fields from Colnect CSV
    const rawList = sanitizeValue(row["List"] || "");
    const rawQty = sanitizeValue(row["Quantity"] || "");
    const rawCond = sanitizeValue(row["Condition"] || "");
    const rawPubNote = sanitizeValue(row["Public Note"] || "");
    const rawPrivNote = sanitizeValue(row["Private Note"] || "");
    const parsedQty = rawQty ? parseInt(rawQty, 10) : 0;

    let inventoryPayload = null;
    if (rawList || rawCond || (!isNaN(parsedQty) && parsedQty > 0)) {
        let invStatus = "OWNED";
        if (/^(wish|wishlist|wanted)$/i.test(rawList)) {
            invStatus = "WANTED";
        } else if (/^(swap|trade|for[\s_]*sale|sell)$/i.test(rawList)) {
            invStatus = "FOR_SALE";
        }
        const noteParts = [];
        if (rawPrivNote) noteParts.push(rawPrivNote);
        if (rawPubNote) noteParts.push(rawPubNote);
        inventoryPayload = {
            "status": invStatus,
            "quantity": (!isNaN(parsedQty) && parsedQty > 0) ? parsedQty : 1,
            "condition_grade": rawCond || null,
            "disposition_notes": noteParts.length > 0 ? noteParts.join(" | ") : null
        };
    }

    return {
        "category": categoryName,
        "title": resolvedTitle,
        "subject": resolvedSubject,
        "additional_text": resolvedAdditionalText,
        "country": countryName,
        "issue_date": issuedOn,
        "issue_date_num": parseDateToNum(issuedOn),
        "year": issueYear,
        "face_value": faceValue,
        "denomination": currency,
        "source_id": "src_colnect",
        "source": "Colnect",
        "preserve_title": true,
        "source_ref": colnectId,
        "major_variant_ref": majorRoot,
        "minor_variant_ref": minorRoot,
        "overprint_variant_ref": overprintRoot,
        "catalog_codes": rawCatCodes || null,
        "details": details,
        "inventory": inventoryPayload
    };
}

function inferColnectCategoryFromPage(categoryInput, pageUrl) {
    const knownCategories = {
        "stamps": "Stamps",
        "stamp": "Stamps",
        "coins": "Coins",
        "coin": "Coins",
        "banknotes": "Banknotes",
        "banknote": "Banknotes",
        "postcards": "Postcards",
        "postcard": "Postcards",
        "comics": "Comics",
        "comic": "Comics",
        "medals": "Medals",
        "medal": "Medals",
        "tokens": "Tokens",
        "token": "Tokens",
        "phonecards": "Phonecards",
        "phonecard": "Phonecards"
    };

    const rawCat = sanitizeValue(categoryInput || "");
    if (rawCat) {
        const lower = rawCat.toLowerCase();
        if (knownCategories[lower]) {
            const name = knownCategories[lower];
            return { categoryId: name.toLowerCase().replace(/[^a-z0-9]/g, '_'), categoryName: name };
        }
        const name = rawCat.split(/\s+/).filter(w => w.length > 0)
            .map(w => w.charAt(0).toUpperCase() + w.slice(1).toLowerCase()).join(' ');
        return { categoryId: name.toLowerCase().replace(/[^a-z0-9]/g, '_'), categoryName: name };
    }

    if (pageUrl) {
        const urlMatch = String(pageUrl).match(/colnect\.com\/[^/]+\/([^/?#]+)/i);
        if (urlMatch && urlMatch[1]) {
            const seg = urlMatch[1].toLowerCase();
            if (knownCategories[seg]) {
                const name = knownCategories[seg];
                return { categoryId: name.toLowerCase().replace(/[^a-z0-9]/g, '_'), categoryName: name };
            }
            const name = seg.replace(/[_-]+/g, ' ').split(/\s+/).filter(w => w.length > 0)
                .map(w => w.charAt(0).toUpperCase() + w.slice(1).toLowerCase()).join(' ');
            if (name) {
                return { categoryId: name.toLowerCase().replace(/[^a-z0-9]/g, '_'), categoryName: name };
            }
        }
    }

    return { categoryId: "collectibles", categoryName: "Collectibles" };
}

function parseColnectHtmlFaceValue(rawValue) {
    const trimmed = sanitizeValue(rawValue || "");
    if (!trimmed) return { faceValue: "", currency: "" };
    if (/^no\s+face\s+value$/i.test(trimmed)) {
        return { faceValue: trimmed, currency: "" };
    }
    const match = trimmed.match(/^([0-9.,/½¼¾⅓⅔⅕⅖⅗⅘⅙⅚⅛⅜⅝⅞]+(?:\s*[xX*+]\s*[0-9.,/½¼¾]+)?)\s+(.+)$/);
    if (match) {
        const fv = match[1].trim();
        const curr = match[2].replace(/^[-–—]\s*/, "").trim();
        return { faceValue: fv, currency: curr };
    }
    return { faceValue: trimmed, currency: "" };
}

function normalizeColnectPageFields(pageItem) {
    const labelMap = {
        "name": "Name",
        "country": "Country",
        "country / territory": "Country",
        "series": "Series",
        "catalog codes": "Catalog Codes",
        "catalog code": "Catalog Codes",
        "issued on": "Issued on",
        "release date": "Issued on",
        "expiry date": "Expiry date",
        "face value": "FaceValue",
        "facevalue": "FaceValue",
        "currency": "Currency",
        "print run": "Print run",
        "perforation": "Perforation",
        "watermark": "Watermark",
        "colors": "Colors",
        "colours": "Colors",
        "themes": "Themes",
        "format": "Format",
        "emission": "Emission",
        "printing": "Printing",
        "paper": "Paper",
        "gum": "Gum",
        "width": "Width",
        "height": "Height",
        "size": "Size",
        "description": "Description",
        "composition": "Composition",
        "weight": "Weight",
        "diameter": "Diameter",
        "shape": "Shape",
        "orientation": "Orientation",
        "rim": "Rim",
        "link": "Link",
        "parent item": "Parent Item",
        "overprint variant": "Overprint Variant"
    };

    const row = {};
    const rawFields = (pageItem && pageItem.fields && typeof pageItem.fields === 'object') ? pageItem.fields : {};

    for (const rawKey in rawFields) {
        if (!Object.prototype.hasOwnProperty.call(rawFields, rawKey)) continue;
        const val = sanitizeValue(rawFields[rawKey] || "");
        if (!val) continue;
        const cleanKey = String(rawKey).replace(/:$/, "").trim();
        const lowerKey = cleanKey.toLowerCase();

        if (lowerKey === "variant" || lowerKey === "variants") {
            if (extractColnectId(val)) {
                row["Variant"] = val;
            }
            continue;
        }

        const mappedKey = labelMap[lowerKey] || cleanKey;
        if (mappedKey === "FaceValue") {
            const parsed = parseColnectHtmlFaceValue(val);
            row["FaceValue"] = parsed.faceValue;
            if (parsed.currency && !row["Currency"]) {
                row["Currency"] = parsed.currency;
            }
        } else if (mappedKey === "Size") {
            row["Size"] = val;
            const sizeMatch = val.match(/^([\d.]+)\s*[xX×]\s*([\d.]+)/);
            if (sizeMatch) {
                if (!row["Width"]) row["Width"] = sizeMatch[1];
                if (!row["Height"]) row["Height"] = sizeMatch[2];
            }
        } else if (mappedKey === "Colors" || mappedKey === "Themes") {
            row[mappedKey] = val.replace(/\s*\|\s*/g, ", ");
        } else {
            row[mappedKey] = val;
        }
    }

    if (!row["Name"] && pageItem && pageItem.title) {
        row["Name"] = sanitizeValue(pageItem.title);
    }
    if (!row["Link"] && pageItem && pageItem.pageUrl) {
        row["Link"] = String(pageItem.pageUrl).trim();
    }

    return row;
}

function convertColnectPageItemToOcf(pageItemJsonStr) {
    let pageItem;
    try {
        pageItem = JSON.parse(pageItemJsonStr);
    } catch (e) {
        return { error: "Invalid Colnect page item JSON" };
    }
    if (!pageItem || typeof pageItem !== 'object') {
        return { error: "Invalid Colnect page item payload" };
    }

    const row = normalizeColnectPageFields(pageItem);
    if (!row["Name"] && !row["Link"] && Object.keys(row).length === 0) {
        return { error: "Colnect page item has no usable fields" };
    }

    const cat = inferColnectCategoryFromPage(pageItem.category, pageItem.pageUrl || row["Link"]);
    const ocfItem = convertColnectRowToOcfItem(row, cat.categoryId, cat.categoryName);

    return {
        "format": "omnix_common_v1",
        "source": "Colnect",
        "source_id": "src_colnect",
        "preserve_titles": true,
        "category": cat.categoryName,
        "items": [ocfItem]
    };
}

function convertColnectCsvToOcf(inputContentsStr) {
    let inputContents;
    try {
        inputContents = JSON.parse(inputContentsStr);
    } catch (e) {
        return { error: "Invalid input" };
    }
    const ocfItems = [];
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
        const onMatch = firstCell.match(/^(.+?)\s+on\s+(.+?)$/i);
        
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
                let base = filePath.replace(/\.[^/.]+$/, '').replace(/^.*[\\\/]/, '');
                base = base.replace(/^(colnect|omnix)[_-]/i, '');
                base = base.replace(/[_-]\d{4}.*$/, '');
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

            ocfItems.push(convertColnectRowToOcfItem(row, categoryId, categoryName));
        }
    }

    return {
        "format": "omnix_common_v1",
        "source": "Colnect",
        "source_id": "src_colnect",
        "preserve_titles": true,
        "category": categoryNameGlobal,
        "items": ocfItems
    };
}

function runOcfProcessor(ocfPayload, options) {
    if (ocfPayload && ocfPayload.error) {
        return JSON.stringify(ocfPayload);
    }
    if (typeof processOcfContents === 'undefined' && typeof require !== 'undefined') {
        try {
            const ocfMod = require('./ocf_to_omnix.js');
            if (ocfMod && typeof ocfMod.processOcfContents === 'function') {
                return ocfMod.processOcfContents(JSON.stringify(ocfPayload), options);
            }
        } catch (e) {}
    }
    if (typeof processOcfContents === 'function') {
        return processOcfContents(JSON.stringify(ocfPayload), options);
    }
    return JSON.stringify({ error: "OCF processor (processOcfContents) is not loaded" });
}

function processColnectCsvContents(inputContentsStr, options) {
    const ocfPayload = convertColnectCsvToOcf(inputContentsStr);
    return runOcfProcessor(ocfPayload, options);
}

function processColnectPageItem(pageItemJsonStr, options) {
    const ocfPayload = convertColnectPageItemToOcf(pageItemJsonStr);
    return runOcfProcessor(ocfPayload, options);
}

if (typeof processCsvContents === 'undefined') {
    var processCsvContents = processColnectCsvContents;
}

if (typeof module !== 'undefined' && module.exports) {
    module.exports = {
        convertColnectCsvToOcf: convertColnectCsvToOcf,
        convertColnectPageItemToOcf: convertColnectPageItemToOcf,
        processColnectCsvContents: processColnectCsvContents,
        processColnectPageItem: processColnectPageItem,
        processCsvContents: processCsvContents
    };
}

if (typeof require !== 'undefined' && typeof module !== 'undefined' && require.main === module) {
    const fs = require('fs');
    const path = require('path');
    const args = process.argv.slice(2);
    let ocfOnly = false;
    let inputPaths = [];
    let outputPath = null;

    for (let aIdx = 0; aIdx < args.length; aIdx++) {
        const arg = args[aIdx];
        if (arg === '--ocf-only') {
            ocfOnly = true;
        } else if (arg === '-o' || arg === '--output') {
            outputPath = args[++aIdx];
        } else if (arg === '-i' || arg === '--input') {
            inputPaths.push(args[++aIdx]);
        } else if (!arg.startsWith('-')) {
            inputPaths.push(arg);
        }
    }

    if (!outputPath && inputPaths.length >= 2 && inputPaths[inputPaths.length - 1].toLowerCase().endsWith('.json')) {
        outputPath = inputPaths.pop();
    }

    const filesPayload = [];
    if (inputPaths.length > 0) {
        for (let fIdx = 0; fIdx < inputPaths.length; fIdx++) {
            const p = inputPaths[fIdx];
            filesPayload.push({
                filename: path.basename(p),
                content: fs.readFileSync(p, 'utf-8')
            });
        }
    } else {
        filesPayload.push({
            filename: 'stdin.csv',
            content: fs.readFileSync(0, 'utf-8')
        });
    }

    const inputStr = JSON.stringify(filesPayload);
    const resultStr = ocfOnly
        ? JSON.stringify(convertColnectCsvToOcf(inputStr), null, 2)
        : processColnectCsvContents(inputStr);

    if (outputPath) {
        fs.writeFileSync(outputPath, resultStr, 'utf-8');
    } else {
        process.stdout.write(resultStr + '\n');
    }
}
