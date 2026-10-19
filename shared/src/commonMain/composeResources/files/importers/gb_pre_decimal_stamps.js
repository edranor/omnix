/**
 * Omnix Importer Cleansing Hook: British Pre-Decimal Stamps (£ s. d. Normalizer)
 *
 * Normalizes British pre-decimal stamp face values and calculates numeric pence
 * (faceValueNum) so stamps sort accurately by monetary value across all views.
 *
 * Formats handled:
 * - Pence: 1d, 6d, 1/2d, 1 1/2d, 2 1/2d -> calculates numeric pence (e.g. 1/2d -> 0.5)
 * - Shillings: 10s, 10/- -> formats as 10/- and calculates 120.0 pence
 * - Shillings & Pence: 2/6, 2'6, 2'6s, 2/6d -> formats as 2/6 and calculates 30.0 pence
 * - Pounds: £1, £5, £1/10/- -> calculates 240.0, 1200.0, 360.0 pence
 */
function cleanItem(entry) {
    var it = (entry && entry.item) ? entry.item : entry;
    if (!it || !it.faceValue) {
        return entry;
    }

    var fv = String(it.faceValue).trim();
    if (!fv) {
        return entry;
    }

    // 1. Normalize typography & apostrophes (e.g. 2'6 -> 2/6)
    var clean = fv.replace(/['’‘´]/g, '/');

    var pence = null;
    var canonicalFaceValue = clean;

    // Match Pounds: £1, £5
    var m = clean.match(/^£(\d+(?:\.\d+)?)$/);
    if (m) {
        pence = parseFloat(m[1]) * 240.0;
        canonicalFaceValue = '£' + m[1];
    }

    // Match Pounds, Shillings & Pence: £1/10/-, £1/10/6
    if (pence === null) {
        m = clean.match(/^£(\d+)\/(\d+)(?:\/(\d+(?:\.\d+)?))?[sd]?$/i);
        if (m) {
            var pounds = parseFloat(m[1]);
            var shillings = parseFloat(m[2]);
            var p = m[3] ? parseFloat(m[3]) : 0.0;
            pence = (pounds * 240.0) + (shillings * 12.0) + p;
            canonicalFaceValue = p > 0 ? ('£' + m[1] + '/' + m[2] + '/' + m[3]) : ('£' + m[1] + '/' + m[2] + '/-');
        }
    }

    // Match Fractional Pence: 1/2d, 1/4d, 3/4d, 1 1/2d, 2 1/2d, ½d, ¼d, ¾d
    var fracMatch = clean.match(/^(\d+)\s+([13]\/[24])d?$/i);
    if (fracMatch) {
        var whole = parseFloat(fracMatch[1]);
        var frac = fracMatch[2] === '1/2' ? 0.5 : (fracMatch[2] === '1/4' ? 0.25 : 0.75);
        pence = whole + frac;
        canonicalFaceValue = fracMatch[1] + ' ' + fracMatch[2] + 'd';
    } else if (clean.match(/^1\/2d?$/i) || clean.match(/^½d?$/i)) {
        pence = 0.5;
        canonicalFaceValue = '1/2d';
    } else if (clean.match(/^1\/4d?$/i) || clean.match(/^¼d?$/i)) {
        pence = 0.25;
        canonicalFaceValue = '1/4d';
    } else if (clean.match(/^3\/4d?$/i) || clean.match(/^¾d?$/i)) {
        pence = 0.75;
        canonicalFaceValue = '3/4d';
    }

    // Match Shillings & Pence: 2/6, 2'6s, 2/6s, 2/6d
    if (pence === null) {
        m = clean.match(/^(\d+)\/(\d+(?:\.\d+)?)[sd]?$/i);
        if (m) {
            var shillings = parseFloat(m[1]);
            var p = parseFloat(m[2]);
            pence = (shillings * 12.0) + p;
            canonicalFaceValue = m[1] + '/' + m[2];
        }
    }

    // Match Whole Shillings: 10/-, 10s
    if (pence === null) {
        m = clean.match(/^(\d+)(?:\/-|[sS])$/);
        if (m) {
            pence = parseFloat(m[1]) * 12.0;
            canonicalFaceValue = m[1] + '/-';
        }
    }

    // Match Pence: 1d, 6d, 5p
    if (pence === null) {
        var penceMatch = clean.match(/^(\d+(?:\.\d+)?)[dp]?$/i);
        if (penceMatch) {
            var isDecimalYear = it.issueYear && it.issueYear >= 1971;
            pence = parseFloat(penceMatch[1]);
            canonicalFaceValue = penceMatch[1] + (isDecimalYear ? 'p' : 'd');
        }
    }

    it.faceValue = canonicalFaceValue;
    if (pence !== null) {
        it.faceValueNum = pence;
    }

    // Disambiguate pre-decimal (d) vs decimal (p) British pennies based on year
    if (entry && entry.denomination) {
        var denomName = (entry.denomination.name || '').toLowerCase();
        var title = (it.title || '').toLowerCase();
        var isPenny = denomName.indexOf('penn') !== -1 || denomName.indexOf('pence') !== -1 || denomName === 'd' || denomName === 'p' || title.indexOf('penny') !== -1 || title.indexOf('pence') !== -1;
        
        var year = it.issueYear;
        if (isPenny && year) {
            var isNewDecimal = year >= 1971;
            entry.denomination.name = isNewDecimal ? "British new pence" : "British penny";
            entry.denomination.symbol = isNewDecimal ? "p" : "d";
            entry.denomination.displayName = isNewDecimal ? "New Pence" : "Penny";
        }
    }

    return entry;
}
