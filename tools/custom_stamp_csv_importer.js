/**
 * Omnix Custom CSV Importer Example — Generic Stamp Collection Spreadsheet
 * ========================================================================
 *
 * Use this template to import your own Excel / Google Sheets / LibreOffice Calc
 * stamp collection CSV into Omnix without needing Node.js or Python.
 *
 * How to use in Omnix:
 *   1. Save your spreadsheet as CSV (UTF-8).
 *   2. Open Omnix -> Settings -> Importers -> Add Script.
 *   3. Click "Load from File" and choose this .js file (or paste its contents).
 *   4. Adjust the column names in COLUMNS below if your spreadsheet uses
 *      different headers, then click Save.
 *   5. Open Database -> Import Data..., select your CSV file, pick this script
 *      from the dropdown, and click Import.
 *
 * Example CSV header row:
 *   Country,Year,Issue Date,Title,Series,Face Value,Catalog Code,Condition,Location,Quantity,Purchase Price,Currency,Status,Notes
 *
 * Example CSV data row:
 *   Great Britain,1953,1953-06-03,"Coronation of Queen Elizabeth II","Coronation","2 1/2d","SG:532, Sc:313","MNH","GB Album 1",1,1.50,GBP,OWNED,"Plate block"
 *
 * Supported Status values (optional):
 *   OWNED (default when Condition/Location/Price is present), WANTED, FOR_SALE, SOLD, TRADED, IN_TRANSIT
 */

// Map Omnix fields to your CSV column headers (case-insensitive).
// Add aliases to any array to match your own spreadsheet headers.
var COLUMNS = {
    country:       ["Country", "Nation", "Territory"],
    year:          ["Year", "Issue Year"],
    issueDate:     ["Issue Date", "Date"],
    title:         ["Title", "Description", "Name", "Subject"],
    series:        ["Series", "Set"],
    faceValue:     ["Face Value", "Denomination", "Value"],
    catalogCodes:  ["Catalog Code", "Catalog Codes", "Catalog #", "Catalogue Number", "SG", "Scott"],
    color:         ["Color", "Colour"],
    perforation:   ["Perforation", "Perf"],
    watermark:     ["Watermark", "Wmk"],
    notes:         ["Notes", "Comments"],
    // Optional personal inventory columns (leave blank in CSV for catalog-only imports)
    condition:     ["Condition", "Grade"],
    location:      ["Location", "Album", "Stockbook"],
    quantity:      ["Quantity", "Qty"],
    purchasePrice: ["Purchase Price", "Cost", "Paid"],
    currency:      ["Currency"],
    status:        ["Status"]
};

var DEFAULT_CATEGORY = "Stamps";
var DEFAULT_CURRENCY = "USD";

/**
 * Main entry point invoked by Omnix's embedded QuickJS engine.
 *
 * @param {string} inputStr - JSON array of [{ filename: string, content: string }]
 * @returns {string} JSON string in Omnix Common Format (omnix_catalog_v1)
 */
function processCsvContents(inputStr) {
    var files = JSON.parse(inputStr);
    if (!Array.isArray(files) || files.length === 0) {
        return JSON.stringify({ error: "No input files provided." });
    }

    var file = files[0];
    var rows = parseCsv(file.content || "");
    if (rows.length < 2) {
        return JSON.stringify({ error: "CSV must contain a header row and at least one data row." });
    }

    var headers = rows[0].map(function (h) { return String(h || "").trim(); });
    var colIndex = buildColumnIndex(headers, COLUMNS);

    var items = [];
    for (var i = 1; i < rows.length; i++) {
        var row = rows[i];
        if (isBlankRow(row)) continue;

        var title = getCell(row, colIndex.title);
        var country = getCell(row, colIndex.country);
        var faceValue = getCell(row, colIndex.faceValue);
        var yearStr = getCell(row, colIndex.year);
        var issueDate = getCell(row, colIndex.issueDate);

        // Skip rows with no identifiable data
        if (!title && !faceValue && !country) continue;

        var item = {
            id: "csv_row_" + i,
            title: title || (country + (faceValue ? " " + faceValue : "") + (yearStr ? " (" + yearStr + ")" : "")),
            country: country || null,
            face_value: faceValue || null,
            series: getCell(row, colIndex.series) || null,
            catalog_codes: getCell(row, colIndex.catalogCodes) || null,
            description: getCell(row, colIndex.notes) || null
        };

        // Issue date (YYYY-MM-DD) or 4-digit year
        if (issueDate && /^\d{4}-\d{2}-\d{2}$/.test(issueDate)) {
            item.issue_date = issueDate;
        } else if (yearStr && /^\d{4}$/.test(yearStr)) {
            item.year = parseInt(yearStr, 10);
        } else if (issueDate && /^\d{4}$/.test(issueDate)) {
            item.year = parseInt(issueDate, 10);
        }

        // Optional stamp technical details
        var details = {};
        var color = getCell(row, colIndex.color);
        var perf = getCell(row, colIndex.perforation);
        var wmk = getCell(row, colIndex.watermark);
        if (color) details["Colors"] = color;
        if (perf) details["Perforation"] = perf;
        if (wmk) details["Watermark"] = wmk;
        if (Object.keys(details).length > 0) {
            item.details = details;
        }

        // Optional physical inventory record
        var condition = getCell(row, colIndex.condition);
        var location = getCell(row, colIndex.location);
        var qtyStr = getCell(row, colIndex.quantity);
        var priceStr = getCell(row, colIndex.purchasePrice);
        var status = getCell(row, colIndex.status).toUpperCase();
        var currency = getCell(row, colIndex.currency).toUpperCase() || DEFAULT_CURRENCY;

        if (status || condition || location || priceStr) {
            var inv = {
                status: status || "OWNED",
                currency: currency
            };
            if (condition) inv.condition_grade = condition;
            if (location) inv.location = location;

            var qty = parseInt(qtyStr, 10);
            if (!isNaN(qty) && qty >= 1) inv.quantity = qty;

            var price = parseFloat(priceStr.replace(/[^0-9.\-]/g, ""));
            if (!isNaN(price) && price >= 0) inv.purchase_price = price;

            item.inventory = inv;
        }

        items.push(item);
    }

    return JSON.stringify({
        format: "omnix_catalog_v1",
        source: "Custom CSV Import",
        category: DEFAULT_CATEGORY,
        preserve_titles: true,
        items: items
    });
}

// ---- CSV & Helper Utilities -----------------------------------------------

function buildColumnIndex(headers, columnMap) {
    var lowerHeaders = headers.map(function (h) { return h.toLowerCase(); });
    var index = {};
    for (var key in columnMap) {
        if (!columnMap.hasOwnProperty(key)) continue;
        index[key] = -1;
        var aliases = columnMap[key];
        for (var a = 0; a < aliases.length; a++) {
            var pos = lowerHeaders.indexOf(aliases[a].toLowerCase());
            if (pos !== -1) {
                index[key] = pos;
                break;
            }
        }
    }
    return index;
}

function getCell(row, idx) {
    if (idx < 0 || idx >= row.length || row[idx] === undefined || row[idx] === null) {
        return "";
    }
    return String(row[idx]).trim();
}

function isBlankRow(row) {
    for (var i = 0; i < row.length; i++) {
        if (String(row[i] || "").trim() !== "") return false;
    }
    return true;
}

/**
 * Lightweight RFC-4180 CSV parser (handles quoted commas, escaped "" quotes,
 * CRLF/LF line endings, and UTF-8 BOM).
 */
function parseCsv(text) {
    if (text.charCodeAt(0) === 0xFEFF) {
        text = text.slice(1);
    }
    var rows = [];
    var row = [];
    var field = "";
    var inQuotes = false;

    for (var i = 0; i < text.length; i++) {
        var ch = text.charAt(i);
        if (inQuotes) {
            if (ch === '"') {
                if (i + 1 < text.length && text.charAt(i + 1) === '"') {
                    field += '"';
                    i++;
                } else {
                    inQuotes = false;
                }
            } else {
                field += ch;
            }
        } else {
            if (ch === '"') {
                inQuotes = true;
            } else if (ch === ',') {
                row.push(field);
                field = "";
            } else if (ch === '\r') {
                if (i + 1 < text.length && text.charAt(i + 1) === '\n') i++;
                row.push(field);
                rows.push(row);
                row = [];
                field = "";
            } else if (ch === '\n') {
                row.push(field);
                rows.push(row);
                row = [];
                field = "";
            } else {
                field += ch;
            }
        }
    }

    if (field.length > 0 || row.length > 0) {
        row.push(field);
        rows.push(row);
    }
    return rows;
}
