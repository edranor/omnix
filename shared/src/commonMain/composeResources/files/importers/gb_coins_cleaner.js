/**
 * Omnix Importer Cleansing Hook: British Coins (Pre/Post-Decimal Normalizer)
 *
 * Disambiguates British penny denominations into "British penny" (d) vs
 * "British new pence" (p), identifies transitional decimal coins (e.g. 1968 5p/10p KM#911/912,
 * 1969 50p KM#913), and calculates numeric pence (faceValueNum) for traditional coin denominations.
 */
function cleanItem(entry) {
    var it = (entry && entry.item) ? entry.item : entry;
    if (!it) {
        return entry;
    }

    var year = it.issueYear ? parseInt(it.issueYear, 10) : null;
    var title = (it.title || '').toLowerCase();
    var denomName = (entry.denomination && entry.denomination.name) ? entry.denomination.name.toLowerCase() : '';
    var faceVal = (it.faceValue || '').toLowerCase().trim();

    // 1. Gather catalog codes (e.g. KM#911, KM#912, KM#913)
    var catCodes = [(it.catalogCode || '').toLowerCase()];
    if (it.allCatalogs && Array.isArray(it.allCatalogs)) {
        for (var i = 0; i < it.allCatalogs.length; i++) {
            var cat = it.allCatalogs[i];
            var codeVal = (cat && (cat.value || cat.code)) ? String(cat.value || cat.code).toLowerCase() : '';
            if (codeVal) catCodes.push(codeVal);
        }
    }

    // 2. Detect transitional decimal coins issued before Decimal Day 1971
    var isNewDecimal = false;
    if (year && year >= 1971) {
        isNewDecimal = true;
    } else if (title.indexOf('(new)') !== -1 || title.indexOf('new pence') !== -1 || title.indexOf('new penny') !== -1) {
        isNewDecimal = true;
    } else if (title.indexOf('5 pence') !== -1 || title.indexOf('10 pence') !== -1 || title.indexOf('50 pence') !== -1) {
        isNewDecimal = true;
    } else {
        var transitionalKm = ["km911", "km912", "km913", "km#911", "km# 911", "km#912", "km# 912", "km#913", "km# 913"];
        for (var j = 0; j < transitionalKm.length; j++) {
            if (catCodes.indexOf(transitionalKm[j]) !== -1) {
                isNewDecimal = true;
                break;
            }
        }
    }

    // 3. Disambiguate British penny / pence denomination
    var isPenny = denomName.indexOf('penny') !== -1 || denomName.indexOf('pence') !== -1 || denomName === 'd' || denomName === 'p' ||
                  title.indexOf('penny') !== -1 || title.indexOf('pence') !== -1 || faceVal.indexOf('penny') !== -1 || faceVal.indexOf('pence') !== -1;

    if (isPenny && entry.denomination) {
        entry.denomination.name = isNewDecimal ? "British new pence" : "British penny";
        entry.denomination.symbol = isNewDecimal ? "p" : "d";
        entry.denomination.displayName = isNewDecimal ? "New Pence" : "Penny";
    }

    // 4. Calculate numeric pence (faceValueNum) for traditional British coin denominations
    var namedCoinPence = {
        "farthing": 0.25,
        "halfpenny": 0.5,
        "half penny": 0.5,
        "1/2 penny": 0.5,
        "penny": 1.0,
        "one penny": 1.0,
        "1 penny": 1.0,
        "threepence": 3.0,
        "three pence": 3.0,
        "3 pence": 3.0,
        "3d": 3.0,
        "sixpence": 6.0,
        "six pence": 6.0,
        "6 pence": 6.0,
        "6d": 6.0,
        "shilling": 12.0,
        "one shilling": 12.0,
        "1 shilling": 12.0,
        "1/-": 12.0,
        "florin": 24.0,
        "two shillings": 24.0,
        "2 shillings": 24.0,
        "2/-": 24.0,
        "half crown": 30.0,
        "half-crown": 30.0,
        "2/6": 30.0,
        "crown": 60.0,
        "5/-": 60.0,
        "half sovereign": 120.0,
        "10/-": 120.0,
        "sovereign": 240.0,
        "one pound": 240.0,
        "£1": 240.0
    };

    var lookupKey = faceVal || denomName;
    if (namedCoinPence.hasOwnProperty(lookupKey)) {
        it.faceValueNum = namedCoinPence[lookupKey];
    } else if (isPenny) {
        var numMatch = (it.faceValue || '').match(/^(\d+(?:\.\d+)?)/);
        if (numMatch) {
            it.faceValueNum = parseFloat(numMatch[1]);
        }
    }

    return entry;
}
