#!/usr/bin/env python3
"""
Omnix Numismatic Data Sanitization Engine
=========================================
Standalone, reusable engine for cleaning, normalizing, and standardizing messy coin data.

Used by:
  1. Migration Pipeline: cleans raw JSON dumped from legacy sources (e.g. Drupal/MySQL).
  2. Omnix Desktop Plugin: runs inside Omnix to clean entered records or batch-imported items.
"""

import html
import re
from typing import Any, Dict, List, Optional, Tuple


class CoinSanitizer:
    """Core normalization rules for numismatic titles, denominations, and face values."""

    # Canonical pre-decimal coin denominations and their standard numeric pence value
    CANONICAL_PRE_DECIMAL: Dict[str, Tuple[str, str, float]] = {
        # regex_key: (canonical_name, standard_face_value, pence_num)
        r"\bquarter\s*farthingd?\b": ("Quarter Farthing", "¼ Farthing", 0.0625),
        r"\b(?:1/4|¼)\s*farthing\b": ("Quarter Farthing", "¼ Farthing", 0.0625),
        r"\b1/16\s*d\b": ("Quarter Farthing", "¼ Farthing", 0.0625),
        r"\bthird\s*farthingd?\b": ("Third Farthing", "⅓ Farthing", 0.083333),
        r"\b(?:1/3|⅓)\s*farthing\b": ("Third Farthing", "⅓ Farthing", 0.083333),
        r"\b1/12\s*d\b": ("Third Farthing", "⅓ Farthing", 0.083333),
        r"\bhalf\s*farthingd?\b": ("Half Farthing", "½ Farthing", 0.125),
        r"\b(?:1/2|½)\s*farthing\b": ("Half Farthing", "½ Farthing", 0.125),
        r"\b1/8\s*d\b": ("Half Farthing", "½ Farthing", 0.125),
        r"\bfarthingd?\b": ("Farthing", "1 Farthing", 0.25),
        r"\b1/4\s*d\b": ("Farthing", "1 Farthing", 0.25),
        r"\b(?:one\s+)?tenth\s*pennyd?\b": ("One Tenth Penny", "1/10d", 0.1),
        r"\b(?:one\s+)?tenth\s*of\s*a\s*penny\b": ("One Tenth Penny", "1/10d", 0.1),
        r"\b1/10\s*d\b": ("One Tenth Penny", "1/10d", 0.1),
        r"\b1/10\s*penny\b": ("One Tenth Penny", "1/10d", 0.1),
        r"\b(?<!new\s)half\s*pence\b": ("Halfpenny", "½d", 0.5),
        r"\b(?<!new\s)halfpence\b": ("Halfpenny", "½d", 0.5),
        r"\b(?<!new\s)half\s*pennyd?\b": ("Halfpenny", "½d", 0.5),
        r"\b(?<!new\s)halfpennyd?\b": ("Halfpenny", "½d", 0.5),
        r"\b(?<!new\s)ha['’]penny\b": ("Halfpenny", "½d", 0.5),
        r"\b(?:1/2|½)\s*d\b": ("Halfpenny", "½d", 0.5),
        r"\bpenny\b": ("Penny", "1d", 1.0),
        r"\bpennyd\b": ("Penny", "1d", 1.0),
        r"\bpennies\b": ("Penny", "1d", 1.0),
        r"\b1\s*d\b": ("Penny", "1d", 1.0),
        r"\bthreepenny\b": ("Threepence", "3d", 3.0),
        r"\bthree\s*pence\b": ("Threepence", "3d", 3.0),
        r"\bthreepence\b": ("Threepence", "3d", 3.0),
        r"\bthreepenced?\b": ("Threepence", "3d", 3.0),
        r"\b3\s*d\b": ("Threepence", "3d", 3.0),
        r"\bfourpence\b": ("Fourpence", "4d", 4.0),
        r"\bfour\s*pence\b": ("Fourpence", "4d", 4.0),
        r"\bgroat\b": ("Fourpence", "4d", 4.0),
        r"\bsix\s*pence\b": ("Sixpence", "6d", 6.0),
        r"\bsixpence\b": ("Sixpence", "6d", 6.0),
        r"\bsixpenced?\b": ("Sixpence", "6d", 6.0),
        r"\b6\s*d\b": ("Sixpence", "6d", 6.0),
        r"\bquarter\s*crowns?\b": ("Quarter Crown", "1/4 Crown", 15.0),
        r"\b1/4\s*crowns?\b": ("Quarter Crown", "1/4 Crown", 15.0),
        r"\bhalf\s*crowns?\b": ("Half Crown", "2/6", 30.0),
        r"\b(?:two|2)\s*shillings?\s*(?:&|and)\s*(?:sixpence|6\s*d)\b": ("Half Crown", "2/6", 30.0),
        r"\b2\s*s\s*(?:&|and)\s*6\s*d\b": ("Half Crown", "2/6", 30.0),
        r"\b2['/’]6s?\b": ("Half Crown", "2/6", 30.0),
        r"\bcrowns?\b": ("Crown", "5/-", 60.0),
        r"\b5\s*/\s*-\b": ("Crown", "5/-", 60.0),
        r"\b5\s*s\b": ("Crown", "5/-", 60.0),
        r"\bdouble\s*florin\b": ("Double Florin", "4/-", 48.0),
        r"\b4\s*/\s*-\b": ("Double Florin", "4/-", 48.0),
        r"\b(?:two|2)\s*shillings?\b": ("Two Shillings", "2/-", 24.0),
        r"\b2\s*/\s*-\b": ("Two Shillings", "2/-", 24.0),
        r"\b2\s*s\b": ("Two Shillings", "2/-", 24.0),
        r"\bflorin\b": ("Florin", "2/-", 24.0),
        r"\bshillings?\b": ("Shilling", "1/-", 12.0),
        r"\b1\s*/\s*-\b": ("Shilling", "1/-", 12.0),
        r"\b1\s*s\b": ("Shilling", "1/-", 12.0),
        r"\bhalf\s*sovereigns?\b": ("Half Sovereign", "10/-", 120.0),
        r"\bsovereigns?\b": ("Sovereign", "£1", 240.0),
    }

    # Canonical British decimal denominations
    CANONICAL_DECIMAL: Dict[str, Tuple[str, str, float]] = {
        r"\b(?:fifty\s*pence|50\s*pence|50\s*p)\b": ("Fifty Pence", "50p", 50.0),
        r"\b(?:twenty\s*five\s*pence|25\s*pence|25\s*p)\b": ("Twenty Five Pence", "25p", 25.0),
        r"\b(?:twenty\s*pence|20\s*pence|20\s*p)\b": ("Twenty Pence", "20p", 20.0),
        r"\b(?:ten\s*pence|10\s*pence|10\s*p)\b": ("Ten Pence", "10p", 10.0),
        r"\b(?:five\s*pence|5\s*pence|5\s*p)\b": ("Five Pence", "5p", 5.0),
        r"\b(?:half\s*new\s*penny|new\s*half\s*penny|new\s*half\s*pence|half\s*new\s*pence|new\s*halfpence|(?:1/2|½)\s*p)\b": ("Half Penny", "½p", 0.5),
        r"\b(?:two\s*pence|two\s*new\s*pence|2\s*new\s*pence|2\s*pence|(?<![/0-9])2\s*p)\b": ("Two Pence", "2p", 2.0),
        r"\b(?:one\s*penny|one\s*new\s*penny|1\s*new\s*pence|one\s*new\s*pence|1\s*penny|(?<![/0-9])1\s*p)\b": ("One Penny", "1p", 1.0),
        r"\b(?:five\s*pounds?|5\s*pounds?|£5)\b": ("Five Pounds", "£5", 500.0),
        r"\b(?:two\s*pounds?|2\s*pounds?|£2)\b": ("Two Pounds", "£2", 200.0),
        r"\b(?:one\s*pound|1\s*pound|£1)\b": ("One Pound", "£1", 100.0),
    }

    # Country demonyms and spelling variations for title canonicalization
    COUNTRY_ALIASES: Dict[str, str] = {
        "argentina": r"Argentina|Argentine|Argentinian",
        "france": r"France|French(?:\s*Vichy)?",
        "germany": r"(?:Federal\s*Republic\s*of\s*)?Germany|German(?:\s*(?:States|Empire|Democratic\s*Republic))?|Prussia|Preussen|Bavaria|BRD|FRG",
        "german states": r"German(?:\s*States)?|Germany|Prussia|Preussen",
        "german empire": r"German(?:\s*Empire)?|Germany|Prussia|Preussen",
        "prussia": r"Prussia|Preussen|German(?:\s*States)?|Germany",
        "honduras": r"Honduras|British\s*Honduras",
        "british honduras": r"British\s*Honduras|Honduras",
        "channel islands": r"Channel\s*Islands?|Guernsey|Jersey",
        "guernsey": r"Guernsey|Channel\s*Islands?",
        "jersey": r"Jersey|Channel\s*Islands?",
        "switzerland": r"Switzerland|Swiss",
        "austria": r"Austria|Austrian",
        "netherlands": r"Netherlands|Dutch|Holland",
        "netherlands antilles": r"Netherlands\s*Antilles|Netherlands",
        "greece": r"Greece|Greek",
        "spain": r"Spain|Spanish|Espana|España",
        "italy": r"Italy|Italian|Italy\s*&\s*States|Italy\s*and\s*States",
        "italy & states": r"Italy|Italian|Italy\s*&\s*States|Italy\s*and\s*States",
        "russia": r"Russia|Russian|USSR|Soviet",
        "belgium": r"Belgium(?:\s*\(\s*(?:Belgique|Belgie|België|Belges|Belgen|Der Belgen|Belge|Belique|Begie|Un Belga)\s*\))?|\(\s*(?:Belgique|Belgie|België|Belges|Belgen|Der Belgen|Belge|Belique|Begie|Un Belga)\s*\)|Belgium|Belgian|Belgique|Belgie|België|Belges|Belgen",
        "ireland": r"Ireland|Irish|Eire",
        "portugal": r"Portugal|Portuguese",
        "denmark": r"Denmark|Danish",
        "sweden": r"Sweden|Swedish",
        "norway": r"Norway|Norwegian",
        "poland": r"Poland|Polish",
        "finland": r"Finland|Finnish",
        "brazil": r"Brazil|Brasil|Brazilian|Brasuil",
        "australia": r"Australia|Australian|Austraia|Aiustralia",
        "canada": r"Canada|Canadian",
        "great britain": r"Great Britain|United Kingdom|UK|British",
        "united kingdom": r"Great Britain|United Kingdom|UK|British",
        "united states": r"United\s*States(?:\s*of\s*America)?|USA|U\.S\.A\.|US|U\.S\.|American",
        "usa": r"United\s*States(?:\s*of\s*America)?|USA|U\.S\.A\.|US|U\.S\.|American",
        "us": r"United\s*States(?:\s*of\s*America)?|USA|U\.S\.A\.|US|U\.S\.|American",
        "uruguay": r"Uruguay|Uruguayan",
        "venezuela": r"Venezuela|Venezuelan",
        "new zealand": r"New Zealand|Newzealand",
        "newzealand": r"New Zealand|Newzealand",
        "south africa": r"South Africa(?:\s*\(\s*Suid(?:\s*Afrika)?\s*\))?|\(\s*Suid(?:\s*Afrika)?\s*\)|South Africa|South African|Suid-Afrika|Suid Afrika|Southafrica",
        "mexico": r"Mexico|Mexican",
        "philippines": r"Philippines|Philippine|Philipines|Phillipines",
        "philipines": r"Philippines|Philippine|Philipines|Phillipines",
        "phillipines": r"Philippines|Philippine|Philipines|Phillipines",
        "hungary": r"Hungary|Hungarian",
        "turkey": r"Turkey|Turkish|Ottoman(?:\s*Empire)?|Turkiye|Türkiye",
        "cyprus": r"Cyprus|Cypriot",
        "egypt": r"Egypt(?:\s*\(\s*(?:Utd\s+Arab\s+Rep|Arab\s+Rep)\s*\))?|Egypt|Egyptian|United Arab Republic|UAR",
        "india": r"India|Indian|East\s*India(?:\s*(?:Co(?:mpany|\.)?))?|Kutch|Cutch",
        "japan": r"Japan|Japanese",
        "cameroon": r"Cameroon|Cameroun",
        "cayman islands": r"Cayman\s*Islands?|Caymen\s*Islands?|Cayman|Caymen",
        "china": r"China(?:\s*Peoples?\s*(?:Rep(?:ublic|\.)?))?|China|Chinese",
        "china peoples rep": r"China(?:\s*Peoples?\s*(?:Rep(?:ublic|\.)?))?|China|Chinese",
        "congo democratic republic": r"Congo(?:\s*Demor?cratic\s*Republic)?|Congo|DRC",
        "curacao": r"Curacao|Curaçao|Caracao",
        "british west africa": r"British West Africa|West Africa",
        "central african states": r"Central African States",
        "falklands": r"Falkland\s*Islands?|Falklands",
        "falkland islands": r"Falkland\s*Islands?|Falklands",
        "hong kong": r"Hong\s*Kong|Hongkong",
        "hongkong": r"Hong\s*Kong|Hongkong",
        "trinidad & tobago": r"Trinidad(?:\s*(?:&|and)?\s*Tobago)?",
        "jordan": r"Jordan|Jordon",
        "malaya": r"Malaya|Malaysia",
        "malaysia": r"Malaysia|Malaya",
        "malaya & british borneo": r"Malaya(?:\s*(?:&|and)?\s*Brit(?:ish)?\s*Borneo)?|Malay\s*Brit(?:ish)?\s*Borneo",
        "malay brit borneo": r"Malaya(?:\s*(?:&|and)?\s*Brit(?:ish)?\s*Borneo)?|Malay\s*Brit(?:ish)?\s*Borneo",
        "latvia": r"Latvia|Latvian",
        "lithuania": r"Lithuania|Lithuanian",
        "macedonia": r"(?:North\s*)?Macedonia|Macedonian",
        "maldives": r"Maldives|Maldive|Maldivian",
        "morocco": r"Morocco|Moroccan",
        "muscat & oman": r"Muscat(?:\s*(?:&|and)\s*O[bm]an)?|Oman|Sultanate\s*of\s*Oman",
        "muscat & oban": r"Muscat(?:\s*(?:&|and)\s*O[bm]an)?|Oman|Sultanate\s*of\s*Oman",
        "oman": r"Muscat(?:\s*(?:&|and)\s*O[bm]an)?|Oman|Sultanate\s*of\s*Oman",
        "myanmar": r"Myanmar|Burma|Burmese",
        "burma": r"Myanmar|Burma|Burmese",
        "nepal": r"Nepal|Nepalese",
        "netherlands east indies": r"Netherland(?:s)?\s*East\s*Indies|Dutch\s*East\s*Indies",
        "netherland east indies": r"Netherland(?:s)?\s*East\s*Indies|Dutch\s*East\s*Indies",
        "dutch east indies": r"Netherland(?:s)?\s*East\s*Indies|Dutch\s*East\s*Indies",
        "nicaragua": r"Nicaragua|Nicaraguan",
        "north korea": r"North\s*Korea|DPRK|Democratic\s*People(?:'s|\s*s)?\s*Republic\s*of\s*Korea|North\s*Korean",
        "pakistan": r"Pakistan|Pakistani",
        "panama": r"Panama|Panamanian",
        "peru": r"Peru|Peruvian",
        "romania": r"Romania|Rumania|Roumania|Romanian",
        "rumania": r"Romania|Rumania|Roumania|Romanian",
        "samoa": r"(?:Western\s*)?Samoa|Samoan",
        "western samoa": r"(?:Western\s*)?Samoa|Samoan",
        "san marino": r"San\s*Marino|Sanmarino",
        "sanmarino": r"San\s*Marino|Sanmarino",
        "saudi arabia": r"Saudi(?:\s*Arabia)?|Saudi\s*Arabian",
        "sierra leone": r"Sierra\s*Leone",
        "slovakia": r"Slovak(?:ia|\s*Republic)?|Sloakia",
        "sloakia": r"Slovak(?:ia|\s*Republic)?|Sloakia",
        "slovenia": r"Slovenia|Slovenian|Slovene",
        "solomon islands": r"Solomon\s*Islands?",
        "solomon island": r"Solomon\s*Islands?",
        "south korea": r"(?:South\s*)?Korea|Republic\s*of\s*Korea|ROK|Korean",
        "korea": r"(?:South\s*)?Korea|Republic\s*of\s*Korea|ROK|Korean",
        "st. helena & ascension": r"St\.?\s*Helena(?:\s*(?:&|and)\s*Ascension)?|Saint\s*Helena",
        "st. helena": r"St\.?\s*Helena(?:\s*(?:&|and)\s*Ascension)?|Saint\s*Helena",
        "st helena": r"St\.?\s*Helena(?:\s*(?:&|and)\s*Ascension)?|Saint\s*Helena",
        "straits settlements": r"Straights?\s*Settlements?|Straits?\s*Settlements?",
        "suriname": r"Suriname|Surinam|Surinamese",
        "surinam": r"Suriname|Surinam|Surinamese",
        "syria": r"Syria(?:\s*United\s*Arab\s*Rep(?:ublic)?)?|Syrian(?:\s*Arab\s*Republic)?|UAR\s*Syria|Syrian",
        "syrian arab republic": r"Syria(?:\s*United\s*Arab\s*Rep(?:ublic)?)?|Syrian(?:\s*Arab\s*Republic)?|UAR\s*Syria|Syrian",
        "taiwan": r"Taiwan|Republic\s*of\s*China|Taiwanese",
        "republic of china": r"Taiwan|Republic\s*of\s*China|Taiwanese",
        "thailand": r"Thailand|Siam|Thai|Siamese",
        "siam": r"Thailand|Siam|Thai|Siamese",
        "tonga": r"Tonga|Tongan",
        "united arab emirates": r"United\s*Arab(?:\s*Emirates)?(?!\s*Rep)|UAE|U\.A\.E\.",
        "united arab": r"United\s*Arab(?:\s*Emirates)?(?!\s*Rep)|UAE|U\.A\.E\.",
        "uae": r"United\s*Arab(?:\s*Emirates)?(?!\s*Rep)|UAE|U\.A\.E\.",
        "east africa": r"East\s*Africa(?:n)?(?:\s*(?:&|and)\s*Uganda)?(?:\s*Protectorate)?",
        "east africa & uganda": r"East\s*Africa(?:n)?(?:\s*(?:&|and)\s*Uganda)?(?:\s*Protectorate)?",
        "east germany": r"East\s*German(?:y)?|German\s*Democratic\s*Republic|GDR|DDR",
        "east german": r"East\s*German(?:y)?|German\s*Democratic\s*Republic|GDR|DDR",
        "german democratic republic": r"East\s*German(?:y)?|German\s*Democratic\s*Republic|GDR|DDR",
        "dominica": r"Dominica(?!\s*n)",
        "dominican republic": r"Dominican(?:\s*Rep(?:ublic|\.)?)?",
        "czech socialist republic": r"Czech(?:\s*Socialist)?(?:\s*Rep(?:ublic)?)?|Czechoslovakia|Czechoslovakian",
        "czech slovak fed rep": r"Czech(?:\s*(?:Slovak|Socialist))?(?:\s*Fed(?:eral|erative|\.)?)?(?:\s*Rep(?:ublic)?)?|Czechoslovakia|Czechoslovakian",
        "czech republic": r"Czech(?:\s*Socialist)?(?:\s*Rep(?:ublic)?)?|Czechoslovakia|Czechoslovakian",
        "czechoslovakia": r"Czechoslovakia|Czechoslovakian|Czech(?:\s*Socialist)?(?:\s*Rep(?:ublic)?)?",
        "uganda": r"Uganda",
        "gibraltar": r"Gibraltar|Gibralter",
        "afghanistan": r"Afghanistan|Afganistan|Afghan",
        "british caribbean terr": r"Brit(?:ish)?\s*Car(?:i|ri)?b(?:b)?(?:ea|e|a)?n?\s*Terr(?:itories|\.)?",
        "british caribbean territories": r"Brit(?:ish)?\s*Car(?:i|ri)?b(?:b)?(?:ea|e|a)?n?\s*Terr(?:itories|\.)?",
        "east caribbean states": r"East(?:ern)?\s*Car(?:i|ri)?b(?:b)?(?:ea|e|a)?n?\s*States?",
        "east caribbean territories": r"East(?:ern)?\s*Car(?:i|ri)?b(?:b)?(?:ea|e|a)?n?\s*Terr(?:itories|\.)?|Brit(?:ish)?\s*Car(?:i|ri)?b(?:b)?(?:ea|e|a)?n?\s*Terr(?:itories|\.)?",
        "french polynesia": r"French\s*Polynesia|Polynesia|French\s*Oceania|Oceania",
        "french equatorial africa": r"French\s*Equatorial\s*Africa",
        "french west africa": r"French\s*West\s*Africa|West\s*African\s*States",
        "french indo china": r"French\s*Indo(?:-|\s*)?China|French\s*Cochin(?:-|\s*)?China",
        "french overseas terr": r"French\s*Overseas\s*Terr(?:itories|\.)?",
        "french overseas terr.": r"French\s*Overseas\s*Terr(?:itories|\.)?",
        "french somalia": r"French\s*(?:Somalia|Somaliland|Afars(?:\s*and|\s*&)?\s*Issas)",
        "french guiana": r"French\s*Guiana",
        "fiji": r"Fiji",
        "vatican city": r"Vatican(?:\s*City)?",
        "vatican": r"Vatican(?:\s*City)?",
    }

    # Title-to-country inference rules for unclassified items or missing raw taxonomy
    COUNTRY_INFERENCE = [
        (r"\b(?:Australia|Australian|Austraia|Aiustralia)\b", "Australia"),
        (r"\b(?:Austria|Austrian)\b", "Austria"),
        (r"\b(?:Bavaria)\b", "Germany"),
        (r"\b(?:Belgium|Belgian|Belgique|Belgie)\b", "Belgium"),
        (r"\b(?:Bermuda)\b", "Bermuda"),
        (r"\b(?:Brazil|Brasil|Brasuil)\b", "Brazil"),
        (r"\b(?:Brit(?:ish)?\s*Car(?:i|ri)?b(?:b)?(?:ea|e|a)?n?\s*Terr(?:itories|\.)?|Brit\s*Carib\s*Terr\.?|British\s*Carb\s*Terr\.?)\b", "British Caribbean Terr"),
        (r"\b(?:Cameroun|Cameroon)\b", "Cameroon"),
        (r"\b(?:Canada|Canadian)\b", "Canada"),
        (r"\b(?:Congo(?:\s*Demor?cratic\s*Republic)?|DRC)\b", "Congo Democratic Republic"),
        (r"\b(?:Ceylon)\b", "Ceylon"),
        (r"\b(?:Cayman(?:\s*Islands?)?|Caymen(?:\s*Islands?)?)\b", "Cayman Islands"),
        (r"\b(?:Czech\s*Slovak\s*Federal\s*Republic)\b", "Czech Slovak Fed Rep"),
        (r"\b(?:Dominica(?!\s*n))\b", "Dominica"),
        (r"\b(?:Dominican(?:\s*Rep(?:ublic|\.)?)?)\b", "Dominican Republic"),
        (r"\b(?:East\s*German(?:y)?|German\s*Democratic\s*Republic|GDR|DDR)\b", "East Germany"),
        (r"\b(?:East\s*Africa(?:n)?(?:\s*(?:&|and)\s*Uganda)?(?:\s*Protectorate)?)\b", "East Africa"),
        (r"\b(?:East India\s*(?:Co\.?)?)\b", "India"),
        (r"\b(?:Egypt|Egyptian)\b", "Egypt"),
        (r"\b(?:Falkland\s*Islands?|Falklands)\b", "Falkland Islands"),
        (r"\b(?:Fiji)\b", "Fiji"),
        (r"\b(?:French\s*Polynesia|Polynesia|French\s*Oceania)\b", "French Polynesia"),
        (r"\b(?:French\s*Equatorial\s*Africa)\b", "French Equatorial Africa"),
        (r"\b(?:French\s*West\s*Africa)\b", "French West Africa"),
        (r"\b(?:French\s*Indo(?:-|\s*)?China|French\s*Cochin(?:-|\s*)?China)\b", "French Indo China"),
        (r"\b(?:French\s*Overseas\s*Terr(?:itories|\.)?)\b", "French Overseas Terr"),
        (r"\b(?:French\s*Somalia|French\s*Somaliland)\b", "French Somalia"),
        (r"\b(?:French\s*Guiana)\b", "French Guiana"),
        (r"\b(?:France|French)\b", "France"),
        (r"\b(?:German(?:\s*(?:States|Empire))?|Germany|Prussia|Preussen)\b", "Germany"),
        (r"\b(?:British\s*Honduras|Honduras)\b", "Honduras"),
        (r"\b(?:Greece|Greek)\b", "Greece"),
        (r"\b(?:India|Indian)\b", "India"),
        (r"\b(?:Kutch|Cutch)\b", "India"),
        (r"\b(?:Iran|Iranian|Persia|Persian)\b", "Iran"),
        (r"\b(?:Italy|Italian)\b", "Italy"),
        (r"\b(?:Japan|Japanese)\b", "Japan"),
        (r"\b(?:Latvia|Latvian)\b", "Latvia"),
        (r"\b(?:Lithuania|Lithuanian)\b", "Lithuania"),
        (r"\b(?:North\s*Macedonia|Macedonia|Macedonian)\b", "Macedonia"),
        (r"\b(?:Malaya\s*(?:&|and)?\s*Brit(?:ish)?\s*Borneo|Malay\s*Brit(?:ish)?\s*Borneo)\b", "Malaya & British Borneo"),
        (r"\b(?:Maldives|Maldive|Maldivian)\b", "Maldives"),
        (r"\b(?:Morocco|Moroccan)\b", "Morocco"),
        (r"\b(?:Muscat\s*(?:&|and)\s*O[bm]an|Oman)\b", "Muscat & Oman"),
        (r"\b(?:Myanmar|Burma|Burmese)\b", "Myanmar"),
        (r"\b(?:Nepal|Nepalese)\b", "Nepal"),
        (r"\b(?:Netherland(?:s)?\s*East\s*Indies|Dutch\s*East\s*Indies)\b", "Netherlands East Indies"),
        (r"\b(?:Nicaragua|Nicaraguan)\b", "Nicaragua"),
        (r"\b(?:Pakistan|Pakistani)\b", "Pakistan"),
        (r"\b(?:Peru|Peruvian)\b", "Peru"),
        (r"\b(?:Romania|Rumania|Roumania|Romanian)\b", "Romania"),
        (r"\b(?:Western\s*Samoa|Samoa|Samoan)\b", "Samoa"),
        (r"\b(?:San\s*Marino|Sanmarino)\b", "San Marino"),
        (r"\b(?:Saudi\s*Arabia|Saudi)\b", "Saudi Arabia"),
        (r"\b(?:Sierra\s*Leone)\b", "Sierra Leone"),
        (r"\b(?:Slovakia|Slovak\s*Republic|Sloakia)\b", "Slovakia"),
        (r"\b(?:Slovenia|Slovenian|Slovene)\b", "Slovenia"),
        (r"\b(?:Solomon\s*Islands?)\b", "Solomon Islands"),
        (r"\b(?:North\s*Korea|DPRK)\b", "North Korea"),
        (r"\b(?:South\s*Korea|ROK|Korea)\b", "South Korea"),
        (r"\b(?:St\.?\s*Helena(?:\s*(?:&|and)\s*Ascension)?|Saint\s*Helena)\b", "St. Helena & Ascension"),
        (r"\b(?:Straights?\s*Settlements?|Straits?\s*Settlements?)\b", "Straits Settlements"),
        (r"\b(?:Suriname|Surinam|Surinamese)\b", "Suriname"),
        (r"\b(?:Syria(?:\s*United\s*Arab\s*Rep(?:ublic)?)?|Syrian(?:\s*Arab\s*Republic)?|Syrian)\b", "Syria"),
        (r"\b(?:Taiwan|Republic\s*of\s*China|Taiwanese)\b", "Taiwan"),
        (r"\b(?:Thailand|Siam|Thai|Siamese)\b", "Thailand"),
        (r"\b(?:Tonga|Tongan)\b", "Tonga"),
        (r"\b(?:United\s*Arab\s*Emirates|UAE|U\.A\.E\.)\b", "United Arab Emirates"),
        (r"\b(?:Turkey|Turkish|Turkiye|Türkiye|Ottoman(?:\s*Empire)?)\b", "Turkey"),
        (r"\b(?:Netherlands|Dutch|Holland)\b", "Netherlands"),
        (r"\b(?:New Zealand)\b", "New Zealand"),
        (r"\b(?:Norway|Norwegian)\b", "Norway"),
        (r"\b(?:Panama|Panamanian)\b", "Panama"),
        (r"\b(?:Papua(?:\s*and)?\s*New\s*Guinea)\b", "Papua New Guinea"),
        (r"\b(?:Russia|Russian|Soviet|USSR)\b", "Russia"),
        (r"\b(?:South Africa|South African|Suid-Afrika)\b", "South Africa"),
        (r"\b(?:Spain|Spanish)\b", "Spain"),
        (r"\b(?:Sweden|Swedish)\b", "Sweden"),
        (r"\b(?:Switzerland|Swiss)\b", "Switzerland"),
        (r"\b(?:United\s*States(?:\s*of\s*America)?|USA|U\.S\.A\.|US|American)\b", "United States"),
        (r"\b(?:Uruguay|Uruguayan)\b", "Uruguay"),
        (r"\b(?:Vatican)\b", "Vatican City"),
        (r"\b(?:Venezuela|Venezuelan)\b", "Venezuela"),
        (r"\b(?:Afganistan|Afghanistan)\b", "Afghanistan"),
        (r"\b(?:Gibraltar|Gibralter)\b", "Gibraltar"),
        (r"\b(?:Guernsey)\b", "Guernsey"),
        (r"\b(?:Jersey)\b", "Jersey"),
        (r"\b(?:Isle of Man|IOM)\b", "Isle of Man"),
        (r"\b(?:Ireland|Irish|Eire)\b", "Ireland"),
        (r"\b(?:New Caledonia)\b", "New Caledonia"),
        (r"\b(?:Uganda)\b", "Uganda"),
        (r"\b(?:Victoria|George\s*(?:V|VI|III|IV|II|I|\d+th|\d+rd|\d+nd|\d+st)|Edward\s*(?:VII|VIII|\d+th)|Elizabeth|Eliz(?!\s*Terr)|William\s*(?:IV|\d+th)|Bun\s*Penny|Brass\s*Threepence)\b", "Great Britain"),
        (r"\b(?:Halfcrown|Crown|Farthing|Halfpenny|Threepence|Sixpence|One\s*Pound|Two\s*Pounds|Five\s*Pounds|New\s*Halfpence|Fifty\s*Pence|Twenty\s*Pence|Ten\s*Pence|Five\s*Pence|Two\s*Pence|One\s*Penny)\b", "Great Britain"),
        (r"\b(?:Great Britain|United Kingdom|UK|GB|England)\b", "Great Britain"),
    ]

    # World currency units
    WORLD_CURRENCY_UNITS = (
        r"POISHA|CENTS?|CENTAVOS?|CENTIMES?|CENTIMOS?|DOLLARS?|FRANCS?|FRNCS?|FRABCS?|FRANK(?:EN)?|MARKS?|PFENNIG(?:E)?|"
        r"RENTENPFENNIG|KRONER?|KRONA|KRONEN|KROON|ORE|ÖRE|LIRA|LIRE|PES[EA]TAS?|ESCUDOS?|"
        r"DINAR(?:A|S)?|DRACH?MA(?:I|ES)?|PIASTRES?|ROUBLES?|RUBLES?|KOPE(?:CK|[CK])S?|GULDEN|GUILDER|"
        r"RAPPEN|GRO[SZ]{1,2}[CY]?(?:Y|E)?|KORUN[AUY]?|HALER(?:OV|OVY|[EUAI])?|HALERA|STOTINKI|STOTINKA|LE[UI]|BAN[I]?|LEVA|FORINT|FILLER|"
        r"YEN|YUAN|J[AI][AI]O|FEN|RUPEES?|RUPIAH|PAISA|ANNAS?|MILS?|MILLIM|FILS?|SOL(?:ES)?|RIALS?|"
        r"RIYALS?|DIRHAMS?|KURUSH|QIRSH|GHIRSH|PARA|SANTIM(?:I|S|U)?|SANTIMAT|SEN|SENE|LIPA|WON|BAHT|SATANG|"
        r"ZLOTY|RAND|REIS|REISS|R[EÉ]IS|REAL|REAIS|AUSTRAL(?:ES)?|SUCRES?|DONG|PESOS?|BOLIVIANOS?|BOLIANOS?|"
        r"CHHERTUM|CCHERTUM|NGULTRUM|LEK|LEK[EË]|QINDARK(?:A|E)?|"
        r"GROSCHEN|SCHILLING(?:E|S)?|PAISE|PFENNIG(?:E|S)?|RENTENPFENNIG|REICHS?PFENNIG(?:E|S)?|AGOROT|LEPTA|PENNI[A]?|DRACH?M(?:A|ES|AI)|"
        r"ZLOTYCH|SENTI|CENTISIMI|CENTESIMI|DOUBLES?|KURU[SŞ]|HELLER|KOPE(?:CK|[CK])S?|MARK?KA[A]?|KUNA|KORUNY|"
        r"KOBO|NGWEE|AURAR|KRONOR|MILI?EMES?|DALASI|TAMBALA|SENITI|THEBE|BUTUT|"
        r"KWANZA[S]?|LWEI|KWACHA|KINA|TOEA|CEDI[S]?|PESEWA[S]?|LEONE[S]?|PICE|KREUZER|COLON(?:ES)?|"
        r"HALALA[S]?|BUTUTS?|BOL[IÍ]VAR(?:ES)?|BOLIVARS?|CRUZEIRO[S]?|CRUZIERO[S]?|CRUZADOS?\s*NOVOS?|CRUZADOS?|BAISA[S]?|AGORA|SHILINGI|SHILLINGI|"
        r"SENGI[S]?|RINGG?ITT?|TOLAR(?:JEV|JA|JV)?|PRUT(?:A|OT|AT)?|SHEQ(?:EL|ALIM)|CORDOBA[S]?|AVOS|LILANGENI|EMALANGENI|"
        r"NAIRA|CHIAO|CENT[EIÉ]SIMO[S]?|C[EÉ]NTIMO[S]?|CUARTILLO[S]?|HALER[A]?|HALIEROV|MILLIM[S]?|MILLIENE|GUARANI(?:ES)?|PYAS|"
        r"PATACA[S]?|MAKUTA|LIKUTA|PUL[S]?|CENTA[SIU]?|RUFIYAA|KOPIY(?:KA|OK)|LAT[ISU]?|DIRHEM|INTI[S]?|"
        r"PENG[OÖŐ]S?|PENGOE|EYRIR|RUPPIAH|DHINGLO[S]?|DINGLO[S]?|DOKDO[S]?|DOKDA[S]?|TRAMBIYO[S]?|TRAMBIYA[S]?|PAYALO[S]?|KORI[S]?|"
        r"PAHLAVI|KRANS?|RIN|LAARI|MAZUNA[S]?|FALUS|KYAT[S]?|DENAR(?:I|S)?|DENI|LITA[SIU]?|"
        r"DAM[S]?|SUKA[S]?|MOHAR[S]?|DUIT(?:EN)?|STUI?Y?VER[S]?|ROEPJAH[S]?|CHON|DINERO[S]?|"
        r"THALER[S]?|TALER[S]?|SILBERGROSCHEN|VEREINSTHALER[S]?|REICHTHALER[S]?|"
        r"TALA[S]?|HALIER(?:E|OV)?|STOTIN(?:OV|I|U)?|MARAVEDI[S]?|SALUNG|FUANG|ATT[S]?|SOLOT|PA'?ANGA[S]?|HAU|LIRASI|"
        r"PULA|TENGE|TIYIN|KRONUR|ZLOTE|PENNA|BALBOA[S]?|SENTIMO[S]?|LISENTE|SENTE|THETRI|LIVRE[S]?|AFGHANI[S]?|POUNDS?"
    )

    NUM_WORDS = {
        "ONE": "1", "TWO": "2", "THREE": "3", "FOUR": "4", "FIVE": "5",
        "SIX": "6", "SEVEN": "7", "EIGHT": "8", "NINE": "9", "TEN": "10",
        "ELEVEN": "11", "TWELVE": "12", "THIRTEEN": "13", "FOURTEEN": "14", "FIFTEEN": "15",
        "SIXTEEN": "16", "SEVENTEEN": "17", "EIGHTEEN": "18", "NINETEEN": "19",
        "TWENTY": "20", "TWENTY FIVE": "25", "TWENTY-FIVE": "25",
        "THIRTY": "30", "FORTY": "40", "FIFTY": "50",
        "SIXTY": "60", "SEVENTY": "70", "EIGHTY": "80", "NINETY": "90",
        "ONE HUNDRED": "100", "ONE-HUNDRED": "100", "ONEHUNDRED": "100",
        "TWO HUNDRED": "200", "TWO-HUNDRED": "200", "TWOHUNDRED": "200",
        "THREE HUNDRED": "300", "THREE-HUNDRED": "300", "THREEHUNDRED": "300",
        "FOUR HUNDRED": "400", "FOUR-HUNDRED": "400", "FOURHUNDRED": "400",
        "FIVE HUNDRED": "500", "FIVE-HUNDRED": "500", "FIVEHUNDRED": "500",
        "HUNDRED": "100", "HALF": "1/2", "QUARTER": "1/4",
        "THIRD": "1/3", "FOURTH": "1/4", "FIFTH": "1/5", "TENTH": "1/10",
        "TWELFTH": "1/12", "TWELTH": "1/12",
    }

    # Common typographical errors in titles/denominations
    TYPO_REPLACEMENTS = [
        # (regex, replacement, description)
        (r"(?i)\bpennyd\b", "Penny", "Fixed 'pennyd' typo"),
        (r"(?i)\bhalfpennyd\b", "Halfpenny", "Fixed 'halfpennyd' typo"),
        (r"(?i)\bfarthingd\b", "Farthing", "Fixed 'farthingd' typo"),
        (r"(?i)\bthreepenced\b", "Threepence", "Fixed 'threepenced' typo"),
        (r"(?i)\bsixpenced\b", "Sixpence", "Fixed 'sixpenced' typo"),
        (r"(?i)\bshillingd\b", "Shilling", "Fixed 'shillingd' typo"),
        (r"(?i)\bbolianos?\b", "Boliviano", "Fixed 'boliano' typo to Boliviano"),
        (r"(?i)\b2['’]6s?\b", "2/6", "Normalized 2'6 to 2/6"),
        (r"(?i)\b1/2\s*d\.?\b", "1/2d", "Normalized 1/2d notation"),
        (r"(?i)\b1/4\s*d\.?\b", "1/4d", "Normalized 1/4d notation"),
        (r"(?i)\b3\s*d\.?\b", "3d", "Normalized 3d notation"),
        (r"(?i)\b6\s*d\.?\b", "6d", "Normalized 6d notation"),
        (r"(?i)\b1\s*/\s*-\s*s\b", "1/-", "Cleaned 1/- s notation"),
        (r"(?i)\bfinr\b", "FINE", "Fixed 'finr' typo to FINE"),
        (r"(?i)\breiss\b", "Reis", "Fixed 'reiss' typo to Reis"),
        (r"(?i)\bfrabcs?\b", "Francs", "Fixed 'frabc' typo to Francs"),
        (r"(?i)\bedwaed\b", (lambda m: "EDWARD" if m.group(0).isupper() else "Edward"), "Fixed 'edwaed' typo"),
        (r"(?i)\b(?:geoprge|georgen|geortge|geprge|grorge)\b", (lambda m: "GEORGE" if m.group(0).isupper() else "George"), "Fixed 'George' typo"),
        (r"(?i)\bfarhing\b", (lambda m: "FARTHING" if m.group(0).isupper() else "Farthing"), "Fixed 'farhing' typo to Farthing"),
        (r"(?i)\bpesatas\b", (lambda m: "PESETAS" if m.group(0).isupper() else "Pesetas"), "Fixed 'pesatas' typo"),
        (r"(?i)\boine\b", (lambda m: "ONE" if m.group(0).isupper() else "One"), "Fixed 'oine' typo to One"),
        (r"(?i)\btwentyy\b", (lambda m: "TWENTY" if m.group(0).isupper() else "Twenty"), "Fixed 'twentyy' typo to Twenty"),
        (r"(?i)\bkorunu\b", "1 Koruna", "Normalized 'korunu' to 1 Koruna"),
        (r"(?i)\bunitd\s+states\b", (lambda m: "UNITED STATES" if m.group(0).isupper() else "United States"), "Fixed 'unitd states' typo"),
        (r"(?i)\bshillimg\b", (lambda m: "SHILLING" if m.group(0).isupper() else "Shilling"), "Fixed 'shillimg' typo"),
        (r"(?i)\bywo\b", (lambda m: "TWO" if m.group(0).isupper() else "Two"), "Fixed 'ywo' typo"),
        (r"(?i)\bhalpenny\b", (lambda m: "HALFPENNY" if m.group(0).isupper() else "Halfpenny"), "Fixed 'halpenny' typo"),
        (r"(?i)\btwentyfive\b", (lambda m: "TWENTY FIVE" if m.group(0).isupper() else "Twenty Five"), "Separated 'twentyfive'"),
        (r"(?i)\bitalyfive\b", (lambda m: "ITALY FIVE" if m.group(0).isupper() else "Italy Five"), "Separated 'italyfive'"),
        (r"(?i)\bafganistan\b", (lambda m: "AFGHANISTAN" if m.group(0).isupper() else "Afghanistan"), "Fixed 'afganistan' misspelling to Afghanistan"),
        (r"(?i)\bgibralter\b", (lambda m: "GIBRALTAR" if m.group(0).isupper() else "Gibraltar"), "Fixed 'gibralter' misspelling to Gibraltar"),
        (r"(?i)\bdemorcratic\b", (lambda m: "DEMOCRATIC" if m.group(0).isupper() else "Democratic"), "Fixed 'demorcratic' typo to Democratic"),
        (r"(?i)\bruppiahs?\b", (lambda m: "RUPIAH" if m.group(0).isupper() else "Rupiah"), "Fixed 'ruppiah' typo to Rupiah"),
        (r"(?i)\bmuscat\s*(?:&|and)\s*oban\b", (lambda m: "MUSCAT & OMAN" if m.group(0).isupper() else "Muscat & Oman"), "Fixed 'Muscat & Oban' typo to Muscat & Oman"),
        (r"(?i)\bmalay\s*brit(?:ish)?\s*borneo\b", (lambda m: "MALAYA & BRITISH BORNEO" if m.group(0).isupper() else "Malaya & British Borneo"), "Standardized Malay Brit Borneo"),
        (r"(?i)\bmalaya\s*british\s*borneo\b", (lambda m: "MALAYA & BRITISH BORNEO" if m.group(0).isupper() else "Malaya & British Borneo"), "Standardized Malaya British Borneo"),
        (r"(?i)\bgroshen\b", (lambda m: "GROSCHEN" if m.group(0).isupper() else "Groschen"), "Fixed 'groshen' typo to Groschen"),
        (r"(?i)\bbrasuil\b", (lambda m: "BRAZIL" if m.group(0).isupper() else "Brazil"), "Fixed 'brasuil' typo to Brazil"),
        (r"(?i)\b(?:austraia|aiustralia)\b", (lambda m: "AUSTRALIA" if m.group(0).isupper() else "Australia"), "Fixed Australia typo"),
        (r"(?i)\bcruzieros\b", (lambda m: "CRUZEIROS" if m.group(0).isupper() else "Cruzeiros"), "Fixed 'cruzieros' typo to Cruzeiros"),
        (r"(?i)\bdracma(?:i|es)?\b", (lambda m: "DRACHMAI" if m.group(0).isupper() else "Drachmai"), "Fixed 'dracmai' typo to Drachmai"),
        (r"(?i)\bdracma\b", (lambda m: "DRACHMA" if m.group(0).isupper() else "Drachma"), "Fixed 'dracma' typo to Drachma"),
        (r"(?i)\bgrozs?c?y\b", (lambda m: "GROSZY" if m.group(0).isupper() else "Groszy"), "Fixed 'grozsy' typo to Groszy"),
        (r"(?i)\bmiliemes?\b", (lambda m: "MILLIEMES" if m.group(0).isupper() else "Milliemes"), "Fixed 'miliemes' typo to Milliemes"),
        (r"(?i)\bmarkaa\b", (lambda m: "MARKKAA" if m.group(0).isupper() else "Markkaa"), "Fixed 'markaa' typo to Markkaa"),
        (r"(?i)\bjaio\b", (lambda m: "JIAO" if m.group(0).isupper() else "Jiao"), "Fixed 'jaio' typo to Jiao"),
        (r"(?i)\btolarjv\b", (lambda m: "TOLARJEV" if m.group(0).isupper() else "Tolarjev"), "Fixed 'tolarjv' typo to Tolarjev"),
        (r"(?i)\bnetherands\b", (lambda m: "NETHERLANDS" if m.group(0).isupper() else "Netherlands"), "Fixed 'netherands' typo to Netherlands"),
        (r"(?i)\bmoroccco\b", (lambda m: "MOROCCO" if m.group(0).isupper() else "Morocco"), "Fixed 'moroccco' typo to Morocco"),
    ]

    # Known commemorative and portrait themes to extract from titles
    KNOWN_THEMES = [
        (r"(?i)\b(?:ST\.?\s*)?PAULS?\s*CATHED[E]?RAL\b", "St. Paul's Cathedral"),
        (r"(?i)\bWW\s*1\b|\bWORLD\s*WAR\s*(?:1|I)\b", "WW1 Outbreak"),
        (r"(?i)\bSCOTTISH\b", "Scottish Shilling"),
        (r"(?i)\bBRASS(?:\s*BIT|\s*COIN)?\b", "Brass 12-Sided"),
        (r"(?i)\bEEC\b", "EEC Commemorative"),
        (r"(?i)\b(?:SILVER\s*)?JUBIL[L]?EE(?:\s*X\s*6|\s*X6)?\b", "Silver Jubilee (x6)"),
        (r"(?i)\bHALFPENCES\s*X\s*APPROX\s*\d+\b", "Bulk Lot (~200 Halfpennies)"),
        (r"(?i)\bTEN\s*PENCES\s*X\s*\d+\b", "Bulk Lot (10 x 10p)"),
        (r"(?i)\bWORLD\s*CUP\b", "World Cup"),
        (r"(?i)\bBUN\s*HEAD\b|\bBUN\b(?!\s*PENNY)", "Bun Head"),
    ]

    # Redundant seller shorthand patterns that carry no catalog theme/subject
    REDUNDANT_TITLE_PATTERNS = [
        re.compile(r"^(?:ELIZ|eliz|QE\s*II|QE2|ELIZABETH\s*(?:II|2ND)?)(?:\s+(?:COIN[S]?|£|POUND[S]?|POUND\s+COIN|SHILL[I]?NGS?|NEW\s*PENCE|NEWPENCE|POSS|\d+))?$", re.IGNORECASE),
        re.compile(r"^(?:POUND|POUND\s+COIN|COIN|COINS)$", re.IGNORECASE),
        re.compile(r"^(?:ELIZ|eliz)\s+\d+$", re.IGNORECASE),
        re.compile(r"^1\s+POUND\s+\d{4}$", re.IGNORECASE),
        re.compile(r"^ISLE\s+OF\s+MAN\s+POUND\s+\d{4}$", re.IGNORECASE),
        re.compile(r"^[\s?'\"()\-.,;:]+$"),
    ]

    @classmethod
    def clean_text_hygiene(cls, text: str) -> str:
        """Decodes HTML entities, standardizes punctuation, and collapses whitespace."""
        if not text:
            return ""

        # 1. Unescape HTML entities (&amp;, &#039;, &nbsp;, etc.)
        s = html.unescape(text)

        # 2. Normalize unicode quotes, dashes, and vulgar fractions
        s = s.replace("\u00a0", " ")  # Non-breaking space
        s = s.replace("’", "'").replace("‘", "'").replace("`", "'").replace("´", "'")
        s = s.replace("“", '"').replace("”", '"')
        s = s.replace("–", "-").replace("—", "-")
        s = s.replace("½", "1/2").replace("¼", "1/4").replace("¾", "3/4")
        s = s.replace("⅓", "1/3").replace("⅔", "2/3")
        s = s.replace("⅛", "1/8").replace("⅜", "3/8").replace("⅝", "5/8").replace("⅞", "7/8")

        # 3. Standardize whole numbers with fractions e.g. "TWO & HALF" -> "2 1/2", "TWO & 1/2" -> "2 1/2"
        s = re.sub(r"\b(ONE|1)\s*&\s*(?:HALF|1/2|½)\b", "1 1/2", s, flags=re.IGNORECASE)
        s = re.sub(r"\b(TWO|2)\s*&\s*(?:HALF|1/2|½)\b", "2 1/2", s, flags=re.IGNORECASE)
        s = re.sub(r"\b(THREE|3)\s*&\s*(?:HALF|1/2|½)\b", "3 1/2", s, flags=re.IGNORECASE)
        s = re.sub(r"\b(FOUR|4)\s*&\s*(?:HALF|1/2|½)\b", "4 1/2", s, flags=re.IGNORECASE)
        s = re.sub(r"\b(FIVE|5)\s*&\s*(?:HALF|1/2|½)\b", "5 1/2", s, flags=re.IGNORECASE)
        s = re.sub(r"\b(ONE|1)\s*&\s*(?:QUARTER|1/4|¼)\b", "1 1/4", s, flags=re.IGNORECASE)
        s = re.sub(r"\b(TWO|2)\s*&\s*(?:QUARTER|1/4|¼)\b", "2 1/4", s, flags=re.IGNORECASE)

        # Separate compound hundred/shilling numbers e.g. "ONEHUNDRED" -> "ONE HUNDRED", "TWOSHILLING" -> "TWO SHILLING"
        s = re.sub(r"\b(ONE|TWO|THREE|FOUR|FIVE|SIX|SEVEN|EIGHT|NINE)HUNDRED\b", r"\1 HUNDRED", s, flags=re.IGNORECASE)
        s = re.sub(r"\b(ONE|TWO|THREE|FOUR|FIVE|SIX)SHILLING(S)?\b", r"\1 SHILLING\2", s, flags=re.IGNORECASE)
        s = re.sub(r"\b(HALF)CROWN(S)?\b", r"\1 CROWN\2", s, flags=re.IGNORECASE)

        # 4. Collapse multiple spaces / tabs
        s = re.sub(r"[ \t]+", " ", s)

        # 5. Separate 4-digit years stuck to letters e.g. "CENTIME1902" -> "CENTIME 1902", "CENTS1912H" -> "CENTS 1912H", "1988NICE" -> "1988 NICE"
        s = re.sub(r"([a-zA-Z]{2,})(1[5-9]\d{2}|20\d{2})([A-Za-z]{1,2})?\b", r"\1 \2\3", s)
        s = re.sub(r"\b(1[5-9]\d{2}|20\d{2})([a-zA-Z]{2,})\b", r"\1 \2", s)

        # 6. Separate closing parenthesis from following alphanumeric e.g. ")50" -> ") 50", ")1" -> ") 1"
        s = re.sub(r"\)([0-9a-zA-Z])", r") \1", s)

        # 7. Separate digits from following words of 3+ letters e.g. "1FRANC" -> "1 FRANC", but not "25C" or "1d"
        s = re.sub(r"\b(\d+)([a-zA-Z]{3,})\b", r"\1 \2", s)

        # 8. Separate words of 3+ letters from following 1-3 digits e.g. "MOROCCO20" -> "MOROCCO 20"
        s = re.sub(r"\b([a-zA-Z]{3,})(\d{1,3})\b", r"\1 \2", s)

        # 9. Separate dot stuck to digits e.g. "TERR.5" -> "TERR. 5"
        s = re.sub(r"([a-zA-Z]+)\.([0-9])", r"\1. \2", s)

        # 10. Strip orphan apostrophes or quotes following digits e.g. "1980'"
        s = re.sub(r"(\d+)['\"]+(?=[ \t,.;]|$)", r"\1", s)

        # 11. Strip leading/trailing whitespace and orphan punctuation
        s = s.strip(" \t\n\r,.-;")
        if s.endswith("'") and not s.startswith("'"):
            s = s.rstrip("'")
        return s

    @classmethod
    def _extract_world_denomination(cls, text: str, country: str = "") -> Tuple[Optional[str], Optional[str], Optional[float]]:
        if not text:
            return None, None, None

        def _normalize_unit(unit_str: str) -> str:
            u = unit_str.title()
            u_low = u.lower()
            if u_low == "pesatas":
                return "Pesetas"
            elif u_low in ("drachma", "drachmai", "dracma", "dracmai", "drachmes", "drachme"):
                return "Drachmai" if u_low in ("drachmai", "dracmai") else "Drachma"
            elif u_low in ("grosz", "grosze", "groszy", "grozsy", "grozcy"):
                return "Grosz" if u_low == "grosz" else "Groszy"
            elif u_low in ("milliemes", "millieme", "miliemes", "milieme"):
                return "Milliemes" if u_low.endswith("s") else "Millieme"
            elif u_low in ("markka", "markkaa", "markaa"):
                return "Markkaa" if u_low in ("markkaa", "markaa") else "Markka"
            elif u_low in ("jiao", "jaio"):
                return "Jiao"
            elif u_low in ("tolarjev", "tolarja", "tolarjv", "tolar"):
                return "Tolarjev" if u_low in ("tolarjev", "tolarjv") else "Tolar"
            elif u_low in ("reis", "réis", "reiss"):
                return "Reis"
            elif u_low in ("pruta", "prutat", "prutot"):
                return "Prutot" if u_low == "prutot" else "Pruta"
            elif u_low in ("boliano", "bolianos", "bolivianos"):
                return "Boliviano"
            elif u_low in ("cchertum", "chhertum"):
                return "Chhertum"
            elif u_low in ("frabc", "frabcs", "frnc", "frncs", "frank", "franken"):
                return "Francs" if u_low.endswith("s") or u_low in ("frabcs", "frncs", "franken") else "Franc"
            elif u_low in ("sengi", "sengis"):
                return "Sengis" if u_low.endswith("s") else "Sengi"
            elif u_low in ("halere", "haleru", "haler", "halera", "halierov", "haliere", "halier"):
                return "Halierov" if "slovak" in (country or "").lower() else "Haleru"
            elif u_low in ("korunu", "koruna", "koruny", "korun"):
                return "Korun" if u_low in ("korun", "korunu", "koruny") else "Koruna"
            elif u_low.startswith("kope"):
                return "Kopecks" if u_low.endswith("s") else "Kopeck"
            elif u_low in ("pengo", "pengos", "pengö", "pengös", "pengő", "pengős", "pengoe"):
                return "Pengo"
            elif u_low in ("eyrir", "aurar"):
                return "Eyrir" if u_low == "eyrir" else "Aurar"
            elif u_low in ("rupiah", "rupiahs", "ruppiah", "ruppiahs"):
                return "Rupiah"
            elif u_low in ("dhinglo", "dhinglos", "dinglo"):
                return "Dhinglo"
            elif u_low in ("dokdo", "dokdos", "dokda"):
                return "Dokda" if u_low.endswith("a") else "Dokdo"
            elif u_low in ("trambiyo", "trambiyos", "trambiya"):
                return "Trambiyo"
            elif u_low in ("payalo", "payalos"):
                return "Payalo"
            elif u_low in ("kori", "koris"):
                return "Kori" if u_low == "kori" else "Koris"
            elif u_low in ("centesimi", "centesimo", "centisimi", "centisimo"):
                return "Centesimo" if u_low.endswith("o") else "Centesimi"
            elif u_low in ("lire", "lira"):
                return "Lira" if u_low == "lira" else "Lire"
            elif u_low in ("rin", "rins"):
                return "Rin"
            elif u_low in ("lats", "lati", "latu", "lat"):
                return "Lats" if u_low in ("lats", "lat") else "Lati"
            elif u_low in ("santims", "santimi", "santimu", "santim"):
                return "Santims" if u_low in ("santims", "santim") else "Santimi"
            elif u_low in ("litas", "litai", "litu"):
                return "Litas" if u_low == "litas" else "Litai"
            elif u_low in ("centas", "centai", "centu"):
                return "Centas" if u_low == "centas" else "Centai"
            elif u_low in ("denar", "denari", "denars"):
                return "Denar" if u_low in ("denar", "denars") else "Denari"
            elif u_low == "deni":
                return "Deni"
            elif u_low == "laari":
                return "Laari"
            elif u_low in ("mazuna", "mazunas"):
                return "Mazuna" if u_low == "mazuna" else "Mazunas"
            elif u_low == "falus":
                return "Falus"
            elif u_low in ("kyat", "kyats"):
                return "Kyat" if u_low == "kyat" else "Kyats"
            elif u_low in ("mohar", "mohars"):
                return "Mohar" if u_low == "mohar" else "Mohars"
            elif u_low in ("dam", "dams"):
                return "Dam" if u_low == "dam" else "Dams"
            elif u_low in ("suka", "sukas"):
                return "Suka" if u_low == "suka" else "Sukas"
            elif u_low in ("duit", "duiten"):
                return "Duit" if u_low == "duit" else "Duiten"
            elif u_low in ("stuiver", "stuyver", "stuivers"):
                return "Stuiver"
            elif u_low in ("roepjah", "roepjahs"):
                return "Roepjah"
            elif u_low in ("chon", "chons"):
                return "Chon"
            elif u_low in ("balboa", "balboas"):
                return "Balboa" if u_low == "balboa" else "Balboas"
            elif u_low in ("centesimo", "centesimos", "centésimo", "centésimos"):
                return "Centesimo" if u_low in ("centesimo", "centésimo") else "Centesimos"
            elif u_low in ("bolivar", "bolivares", "bolívares", "bolivars", "bolívar"):
                return "Bolivar" if u_low in ("bolivar", "bolívar") else "Bolivares"
            elif u_low in ("centimo", "centimos", "céntimo", "céntimos"):
                return "Centimos" if u_low.endswith("s") else "Centimo"
            elif u_low in ("cuartillo", "cuartillos"):
                return "Cuartillo" if u_low == "cuartillo" else "Cuartillos"
            elif u_low in ("dinero", "dineros"):
                return "Dinero" if u_low == "dinero" else "Dineros"
            elif u_low in ("sol", "soles"):
                return "Sol" if u_low == "sol" else "Soles"
            elif u_low in ("inti", "intis"):
                return "Inti" if u_low == "inti" else "Intis"
            elif u_low in ("zloty", "zlote", "zlotych", "złoty", "złote", "złotych"):
                return "Zloty" if u_low in ("zloty", "złoty") else "Zlote"
            elif u_low in ("grosz", "grosze", "groszy"):
                return "Grosz" if u_low == "grosz" else "Groszy"
            elif u_low in ("thaler", "thalers", "taler", "talers"):
                return "Thaler" if "th" in u_low else "Taler"
            elif u_low in ("silbergroschen", "silbergroschens"):
                return "Silbergroschen"
            elif u_low in ("vereinsthaler", "vereinsthalers"):
                return "Vereinsthaler"
            elif u_low in ("reichsthaler", "reichsthalers", "reichstaler"):
                return "Reichsthaler"
            elif u_low in ("leu", "lei"):
                return "Leu" if u_low == "leu" else "Lei"
            elif u_low in ("ban", "bani"):
                return "Ban" if u_low == "ban" else "Bani"
            elif u_low in ("tala", "talas"):
                return "Tala"
            elif u_low in ("stotin", "stotinov", "stotini", "stotinu"):
                return "Stotin" if u_low == "stotin" else "Stotinov"
            elif u_low in ("seniti", "senitis"):
                return "Seniti"
            elif u_low in ("halala", "halalas"):
                return "Halala" if u_low == "halala" else "Halalas"
            elif u_low == "lirasi":
                return "Lira"
            elif u_low in ("maravedi", "maravedis"):
                return "Maravedis"
            elif u_low in ("salung", "salungs"):
                return "Salung"
            elif u_low in ("fuang", "fuangs"):
                return "Fuang"
            elif u_low in ("att", "atts"):
                return "Att"
            elif u_low == "solot":
                return "Solot"
            elif u_low in ("pa'anga", "paanga", "paangas"):
                return "Pa'anga"
            elif u_low == "hau":
                return "Hau"
            elif u_low in ("kurus", "kuruş", "kurush"):
                return "Kurus"
            elif u_low in ("cruzado", "cruzados", "cruzado novo", "cruzados novos", "cruziero", "cruzieros"):
                return "Cruzados" if u_low in ("cruzados", "cruzados novos", "cruzieros") else "Cruzado"
            elif u_low in ("schilling", "schillinge", "schillings"):
                return "Schilling" if u_low == "schilling" else "Schillings"
            elif u_low in ("pfennig", "pfennige", "pfennigs"):
                return "Pfennig"
            elif u_low in ("reichspfennig", "reichspfennige", "reichspfennigs"):
                return "Reichspfennig"
            elif u_low in ("rentenpfennig", "rentenpfennige", "rentenpfennigs"):
                return "Rentenpfennig"
            return u

        # Check numeric and fractional patterns e.g. "1/2 Dinar", "2 1/2 Guilders", "1000 Reis", "50 Cents"
        num_match = re.search(r"\b(\d+\s+\d+/\d+|\d+\s*/\s*\d+|\d+(?:[.,]\d+)?)\s*(" + cls.WORLD_CURRENCY_UNITS + r")\b", text, re.IGNORECASE)
        if num_match:
            raw_val = num_match.group(1).strip()
            raw_unit = _normalize_unit(num_match.group(2))
            denom_name = raw_unit
            clean_fv_str = re.sub(r"\s+", " ", raw_val)
            face_value = cls.format_face_value_unicode(f"{clean_fv_str} {raw_unit}")
            numeric_val = None
            try:
                if "/" in raw_val:
                    parts = raw_val.split()
                    if len(parts) == 2:
                        whole = float(parts[0])
                        n, d = parts[1].split("/")
                        numeric_val = whole + (float(n) / float(d))
                    else:
                        n, d = raw_val.replace(" ", "").split("/")
                        numeric_val = float(n) / float(d)
                else:
                    numeric_val = float(raw_val.replace(",", ""))
            except (ValueError, ZeroDivisionError):
                numeric_val = None
            return denom_name, face_value, numeric_val

        # Check word pattern e.g. "Ten Dinars", "One Real", "Twenty Rials"
        words_pat = "|".join(sorted(cls.NUM_WORDS.keys(), key=len, reverse=True)).replace(" ", r"\s*")
        word_match = re.search(r"\b(" + words_pat + r")\s*(" + cls.WORLD_CURRENCY_UNITS + r")\b", text, re.IGNORECASE)
        if word_match:
            word_str = re.sub(r"\s+", " ", word_match.group(1).upper())
            val = cls.NUM_WORDS.get(word_str, word_str)
            raw_unit = _normalize_unit(word_match.group(2))
            denom_name = raw_unit
            face_value = cls.format_face_value_unicode(f"{val} {raw_unit}")
            numeric_val = None
            try:
                if "/" in val:
                    n, d = val.replace(" ", "").split("/")
                    numeric_val = float(n) / float(d)
                else:
                    numeric_val = float(val)
            except (ValueError, ZeroDivisionError):
                numeric_val = None
            return denom_name, face_value, numeric_val

        # Check C abbreviation e.g. "25C", "50C", "10C", "1C" (e.g. Bermuda 25C 1973)
        c_match = re.search(r"\b(\d{1,3})\s*C\b", text, re.IGNORECASE)
        if c_match:
            raw_val = c_match.group(1).strip()
            c_lower = (country or "").lower()
            if any(k in c_lower for k in ["france", "belgi"]):
                unit = "Centimes"
            elif any(k in c_lower for k in ["mexico", "spain", "argentina", "chile", "cuba", "colombia"]):
                unit = "Centavos"
            else:
                unit = "Cent" if raw_val == "1" else "Cents"
            denom_name = unit
            face_value = f"{raw_val} {unit}"
            try:
                numeric_val = float(raw_val)
            except ValueError:
                numeric_val = None
            return denom_name, face_value, numeric_val

        return None, None, None

    @classmethod
    def format_face_value_unicode(cls, fv: Optional[str]) -> Optional[str]:
        """
        Replaces ASCII vulgar fractions (1/2, 1/4, 3/4, 1/3, etc.) with their
        Unicode glyph equivalents (½, ¼, ¾, ⅓, etc.).
        Handles mixed numbers like '2 1/2' -> '2½', '1-1/2' -> '1½',
        standalone fractions like '1/2' -> '½', and coin tokens like '1/2d' -> '½d', '1/2p' -> '½p'.
        Preserves shilling notations like '1/-', '2/6', '5/-'.
        """
        if not fv or not isinstance(fv, str):
            return fv

        s = fv
        # Mixed numbers with space or hyphen e.g. "2 1/2" -> "2½", "2-1/2" -> "2½"
        s = re.sub(r"\b(\d+)\s*[-\s]\s*1/2\b", r"\1½", s)
        s = re.sub(r"\b(\d+)\s*[-\s]\s*1/4\b", r"\1¼", s)
        s = re.sub(r"\b(\d+)\s*[-\s]\s*3/4\b", r"\1¾", s)
        s = re.sub(r"\b(\d+)\s*[-\s]\s*1/3\b", r"\1⅓", s)
        s = re.sub(r"\b(\d+)\s*[-\s]\s*2/3\b", r"\1⅔", s)
        s = re.sub(r"\b(\d+)\s*[-\s]\s*1/5\b", r"\1⅕", s)
        s = re.sub(r"\b(\d+)\s*[-\s]\s*2/5\b", r"\1⅖", s)
        s = re.sub(r"\b(\d+)\s*[-\s]\s*3/5\b", r"\1⅗", s)
        s = re.sub(r"\b(\d+)\s*[-\s]\s*4/5\b", r"\1⅘", s)
        s = re.sub(r"\b(\d+)\s*[-\s]\s*1/6\b", r"\1⅙", s)
        s = re.sub(r"\b(\d+)\s*[-\s]\s*5/6\b", r"\1⅚", s)
        s = re.sub(r"\b(\d+)\s*[-\s]\s*1/8\b", r"\1⅛", s)
        s = re.sub(r"\b(\d+)\s*[-\s]\s*3/8\b", r"\1⅜", s)
        s = re.sub(r"\b(\d+)\s*[-\s]\s*5/8\b", r"\1⅝", s)
        s = re.sub(r"\b(\d+)\s*[-\s]\s*7/8\b", r"\1⅞", s)

        # Standalone or suffixed fractions e.g. "1/2d" -> "½d", "1/2p" -> "½p", "1/2 Rupee" -> "½ Rupee", "1/2" -> "½", "5/10" -> "½"
        s = re.sub(r"\b(?:1/2|5/10)\b|(?:1/2|5/10)(?=[a-zA-Z])", "½", s)
        s = re.sub(r"\b1/4\b|1/4(?=[a-zA-Z])", "¼", s)
        s = re.sub(r"\b3/4\b|3/4(?=[a-zA-Z])", "¾", s)
        s = re.sub(r"\b1/3\b|1/3(?=[a-zA-Z])", "⅓", s)
        s = re.sub(r"\b2/3\b|2/3(?=[a-zA-Z])", "⅔", s)
        s = re.sub(r"\b1/5\b|1/5(?=[a-zA-Z])", "⅕", s)
        s = re.sub(r"\b2/5\b|2/5(?=[a-zA-Z])", "⅖", s)
        s = re.sub(r"\b3/5\b|3/5(?=[a-zA-Z])", "⅗", s)
        s = re.sub(r"\b4/5\b|4/5(?=[a-zA-Z])", "⅘", s)
        s = re.sub(r"\b1/6\b|1/6(?=[a-zA-Z])", "⅙", s)
        s = re.sub(r"\b5/6\b|5/6(?=[a-zA-Z])", "⅚", s)
        s = re.sub(r"\b1/8\b|1/8(?=[a-zA-Z])", "⅛", s)
        s = re.sub(r"\b3/8\b|3/8(?=[a-zA-Z])", "⅜", s)
        s = re.sub(r"\b5/8\b|5/8(?=[a-zA-Z])", "⅝", s)
        s = re.sub(r"\b7/8\b|7/8(?=[a-zA-Z])", "⅞", s)

        return s

    @classmethod
    def sanitize_denomination(cls, raw_denom: str, title: str = "", country: str = "") -> Tuple[Optional[str], Optional[str], Optional[float], List[str]]:
        """
        Normalizes a denomination string or infers it from the title.
        Returns: (canonical_denomination_name, face_value, face_value_num, changes)
        """
        changes: List[str] = []
        denom = cls.clean_text_hygiene(raw_denom) if raw_denom else ""

        # 0. Check title first for specific sub-denominations or compound denominations
        # that should override a generic base denomination (e.g. "Tenth Penny" overrides "Penny",
        # "Third Farthing" overrides "Farthing", "Two Shillings" overrides "Shilling",
        # "Half Crown" overrides "Sixpence" or "Shilling", "Halfpenny" overrides "Penny")
        sub_denom_patterns = [
            (r"\bquarter\s*farthingd?\b|\b(?:1/4|¼)\s*farthing\b|\b1/16\s*d\b", ("Quarter Farthing", "¼ Farthing", 0.0625)),
            (r"\bthird\s*farthingd?\b|\b(?:1/3|⅓)\s*farthing\b|\b1/12\s*d\b", ("Third Farthing", "⅓ Farthing", 0.083333)),
            (r"\bhalf\s*farthingd?\b|\b(?:1/2|½)\s*farthing\b|\b1/8\s*d\b", ("Half Farthing", "½ Farthing", 0.125)),
            (r"\b(?:one\s+)?tenth\s*pennyd?\b|\b(?:one\s+)?tenth\s*of\s*a\s*penny\b|\b1/10\s*d\b|\b1/10\s*penny\b", ("One Tenth Penny", "1/10d", 0.1)),
            (r"\b(?:1/2|½|half)\s*(?:pennyd?|pence|pennies)\b|\b(?<!new\s)halfpence\b|\b(?<!new\s)halfpennyd?\b|\b(?<!new\s)ha['’]penny\b|\b(?:1/2|½)\s*d\b", ("Halfpenny", "½d", 0.5)),
            (r"\bquarter\s*crowns?\b", ("Quarter Crown", "¼ Crown", 15.0)),
            (r"\bhalf\s*crowns?\b|\b(?:two|2)\s*shillings?\s*(?:&|and)\s*(?:sixpence|6\s*d)\b|\b2\s*s\s*(?:&|and)\s*6\s*d\b|\b2['/’]6s?\b", ("Half Crown", "2/6", 30.0)),
            (r"\bdouble\s*florin\b|\b4\s*/\s*-\b", ("Double Florin", "4/-", 48.0)),
            (r"\b(?:two|2)\s*shillings?\b|\b2\s*/\s*-\b|\b2\s*s\b", ("Two Shillings", "2/-", 24.0)),
            (r"\bquarter\s*shillings?\b", ("Quarter Shilling", "3d", 3.0)),
            (r"\b(?:1/12\s*shillings?|(?:one\s+)?twelfth\s*(?:of\s*a\s*)?shillings?)\b", ("One Twelfth Shilling", "1/12 Shilling", 1.0)),
            (r"\b(?:1/24\s*shillings?|(?:one\s+)?twenty\s*fourth\s*(?:of\s*a\s*)?shillings?)\b", ("One Twenty-Fourth Shilling", "1/24 Shilling", 0.5)),
            (r"\b(?:1/13\s*shillings?|(?:one\s+)?thirteenth\s*(?:of\s*a\s*)?shillings?)\b", ("One Thirteenth Shilling", "1/13 Shilling", 0.923)),
            (r"\b(?:1/26\s*shillings?|(?:one\s+)?twenty\s*sixth\s*(?:of\s*a\s*)?shillings?)\b", ("One Twenty-Sixth Shilling", "1/26 Shilling", 0.461)),
            (r"\b(?:1/48\s*shillings?|(?:one\s+)?forty\s*eighth\s*(?:of\s*a\s*)?shillings?)\b", ("One Forty-Eighth Shilling", "1/48 Shilling", 0.25)),
            (r"\b(?:1/52\s*shillings?|(?:one\s+)?fifty\s*second\s*(?:of\s*a\s*)?shillings?)\b", ("One Fifty-Second Shilling", "1/52 Shilling", 0.231)),
            (r"\bhalf\s*sovereigns?\b", ("Half Sovereign", "10/-", 120.0)),
            (r"\bdimes?\b", ("Dime", "10 Cents", 10.0)),
            (r"\b(?:quarter\s*dollars?|quarters?)\b(?!\s*farthing)(?!\s*crown)(?!\s*shilling)", ("Quarter", "25 Cents", 25.0)),
            (r"\bhalf\s*dollars?\b", ("Half Dollar", "50 Cents", 50.0)),
            (r"\bnickels?\b", ("Nickel", "5 Cents", 5.0)),
            (r"\bmedio\s*balboa\b", ("Medio Balboa", "½ Balboa", 0.5)),
            (r"\bcuarto(?:\s*de)?\s*balboa\b", ("Cuarto de Balboa", "¼ Balboa", 0.25)),
            (r"\bdecimo(?:\s*de)?\s*balboa\b", ("Decimo de Balboa", "1/10 Balboa", 0.1)),
            (r"\bmedio\s*dinero\b", ("Medio Dinero", "½ Dinero", 0.05)),
        ]
        if title:
            for pattern, (canon_name, fv, pence) in sub_denom_patterns:
                if re.search(pattern, title, re.IGNORECASE):
                    if not denom:
                        changes.append(f"Inferred denomination '{canon_name}' from title")
                    elif denom != canon_name:
                        changes.append(f"Inferred specific denomination '{canon_name}' from title (overriding '{denom}')")
                    return canon_name, fv, pence, changes

        # 1. Test against canonical pre-decimal table
        for pattern, (canon_name, fv, pence) in cls.CANONICAL_PRE_DECIMAL.items():
            if denom and re.search(pattern, denom, re.IGNORECASE):
                if denom != canon_name:
                    changes.append(f"Standardized denomination '{denom}' -> '{canon_name}'")
                return canon_name, fv, pence, changes

        if not denom and title:
            for pattern, (canon_name, fv, pence) in cls.CANONICAL_PRE_DECIMAL.items():
                if re.search(pattern, title, re.IGNORECASE):
                    changes.append(f"Inferred denomination '{canon_name}' from title")
                    return canon_name, fv, pence, changes

        # 2. Test against canonical decimal table (for British and British-derived sterling territories)
        c_low = (country or "").lower()
        is_british = any(k in c_low for k in [
            "great britain", "united kingdom", "uk", "england", "jersey", "guernsey",
            "isle of man", "iom", "gibraltar", "falkland", "st. helena", "st helena",
            "saint helena", "alderney", "pitcairn", "british"
        ])
        if is_british or not c_low:
            for pattern, (canon_name, fv, pence) in cls.CANONICAL_DECIMAL.items():
                if denom and re.search(pattern, denom, re.IGNORECASE):
                    if denom != canon_name:
                        changes.append(f"Standardized decimal denomination '{denom}' -> '{canon_name}'")
                    return canon_name, fv, pence, changes

            if not denom and title:
                for pattern, (canon_name, fv, pence) in cls.CANONICAL_DECIMAL.items():
                    if re.search(pattern, title, re.IGNORECASE):
                        changes.append(f"Inferred decimal denomination '{canon_name}' from title")
                        return canon_name, fv, pence, changes

        # 3. Test world coin denominations (numeric & words)
        # Check title first to get full amount + unit (e.g. "10 Qindarka"), fallback to denom
        world_denom, world_fv, world_num = cls._extract_world_denomination(title or denom, country=country)
        if not world_denom and denom:
            world_denom, world_fv, world_num = cls._extract_world_denomination(denom, country=country)

        if world_denom:
            if not denom:
                changes.append(f"Inferred world denomination '{world_denom}' from title")
            elif denom != world_denom:
                changes.append(f"Standardized denomination '{denom}' -> '{world_denom}'")
            return world_denom, world_fv, world_num, changes

        # Check standalone singular Cent for US if no number preceded
        c_low = (country or "").lower()
        if c_low in ("united states", "usa") and re.search(r"\bcent\b", title or denom, re.IGNORECASE):
            changes.append("Inferred US 1 Cent denomination")
            return "Cent", "1 Cent", 1.0, changes

        # Check standalone singular Schilling if no number preceded (e.g. Austria)
        if re.search(r"\bschillings?\b", title or denom, re.IGNORECASE) and not re.search(r"\b\d+\s*schillings?\b", title or denom, re.IGNORECASE):
            words_pat = "|".join(sorted(cls.NUM_WORDS.keys(), key=len, reverse=True)).replace(" ", r"\s*")
            if not re.search(r"\b(" + words_pat + r")\s*schillings?\b", title or denom, re.IGNORECASE):
                changes.append("Inferred standalone Schilling as '1 Schilling'")
                return "Schilling", "1 Schilling", 1.0, changes

        # 4. Fallback: check typo replacements on raw denomination
        clean_denom = denom
        for regex, repl, desc in cls.TYPO_REPLACEMENTS:
            if re.search(regex, clean_denom):
                clean_denom = re.sub(regex, repl, clean_denom)
                changes.append(f"{desc} in denomination: '{denom}' -> '{clean_denom}'")

        return (clean_denom if clean_denom else None), None, None, changes

    @classmethod
    def sanitize_title(cls, raw_title: str, country: str = "") -> Tuple[str, List[str]]:
        """Cleans typos, entity encodings, and punctuation in item titles."""
        changes: List[str] = []
        clean = cls.clean_text_hygiene(raw_title)

        # 0. Check if title is purely punctuation/noise
        if not clean or re.match(r"^[\s?'\"()\-.,;:]+$", clean):
            if raw_title.strip():
                changes.append(f"Cleared meaningless punctuation title: '{raw_title}' -> ''")
            return "", changes

        # 1. Known commemorative / portrait themes
        for pat, theme in cls.KNOWN_THEMES:
            if re.search(pat, clean):
                changes.append(f"Extracted commemorative theme '{theme}' from title: '{clean}'")
                return theme, changes

        # 2. Redundant seller shorthand patterns (e.g. ELIZ, eliz, ELIZ COIN, ELIZ POUND, POUND COIN, etc.)
        for pat in cls.REDUNDANT_TITLE_PATTERNS:
            if pat.match(clean):
                changes.append(f"Stripped redundant seller shorthand title: '{clean}' -> ''")
                return "", changes

        # 3. Strip leading monarch / noise prefix if followed by distinguishing text
        prefix_sub = re.sub(r"^(?:ELIZ|eliz|QE\s*II|QE2|ELIZABETH\s*(?:II|2ND)?|POUND)\s*[:.\-]?\s*", "", clean, flags=re.IGNORECASE).strip(" \t,-;")
        if prefix_sub and prefix_sub != clean:
            changes.append(f"Stripped monarch/denomination prefix from title: '{clean}' -> '{prefix_sub}'")
            clean = prefix_sub

        # Standardize Brasil -> Brazil in titles
        if re.search(r"\bBRASIL\b", clean):
            clean = re.sub(r"\bBRASIL\b", "BRAZIL", clean)
            changes.append("Standardized 'BRASIL' -> 'BRAZIL' in title")
        elif re.search(r"\bBrasil\b", clean):
            clean = re.sub(r"\bBrasil\b", "Brazil", clean)
            changes.append("Standardized 'Brasil' -> 'Brazil' in title")
        elif re.search(r"(?i)\bbrasil\b", clean):
            clean = re.sub(r"(?i)\bbrasil\b", "Brazil", clean)
            changes.append("Standardized 'Brasil' -> 'Brazil' in title")

        # Standardize "25C", "50C", "10C", "1C" notation -> "25 Cents", etc.
        def _replace_c_notation(m):
            val = m.group(1)
            c_lower = (country or "").lower()
            if any(k in c_lower for k in ["france", "belgi"]):
                unit = "Centimes"
            elif any(k in c_lower for k in ["mexico", "spain", "argentina", "chile", "cuba", "colombia"]):
                unit = "Centavos"
            else:
                unit = "Cent" if val == "1" else "Cents"
            return f"{val} {unit}"

        # Clean "25C CENTS" typo -> "25 CENTS"
        clean = re.sub(r"\b(\d{1,3})\s*C\s+(?:CENTS?|CENTAVOS?|CENTIMES?)\b", r"\1 Cents", clean, flags=re.IGNORECASE)
        # Clean standalone "25C", "50C", "10C", "1C"
        c_pat = r"\b(\d{1,3})\s*C\b(?!\s*(?:CENTS?|CENTAVOS?|CENTIMES?))"
        if re.search(c_pat, clean, flags=re.IGNORECASE):
            old_c = clean
            clean = re.sub(c_pat, _replace_c_notation, clean, flags=re.IGNORECASE)
            if old_c != clean:
                changes.append(f"Expanded 'C' cent abbreviation in title: '{old_c}' -> '{clean}'")

        # Apply specific typo corrections
        for regex, repl, desc in cls.TYPO_REPLACEMENTS:
            if re.search(regex, clean):
                clean = re.sub(regex, repl, clean)
                changes.append(f"{desc} in title: '{raw_title}' -> '{clean}'")

        # Separate unspaced currency/text followed immediately by a 4-digit year (e.g. "CENTS1912H" -> "CENTS 1912H")
        unspaced_year = re.sub(r"\b([A-Za-z]{3,})(1[789]\d{2}|20[0-2]\d)([A-Za-z]{0,2})\b", r"\1 \2\3", clean)
        if unspaced_year != clean:
            changes.append(f"Separated concatenated text and year in title: '{clean}' -> '{unspaced_year}'")
            clean = unspaced_year

        # Separate abbreviation period followed immediately by digit (e.g. "REP.1 PESO" -> "REP. 1 PESO")
        unspaced_period = re.sub(r"\b([A-Za-z]+)\.(\d+)\b", r"\1. \2", clean)
        if unspaced_period != clean:
            changes.append(f"Separated abbreviation period and number in title: '{clean}' -> '{unspaced_period}'")
            clean = unspaced_period

        # Convert monarch ordinals to Roman numerals (e.g. "GEORGE 5TH" -> "GEORGE V", "GEORGE 6TH" -> "GEORGE VI")
        monarch_ordinals = [
            (r"(?i)\b(GEORGE|EDWARD|WILLIAM|ELIZABETH|CHARLES|JAMES|HENRY)\s+(?:1\s*ST|1ST)\b", r"\1 I"),
            (r"(?i)\b(GEORGE|EDWARD|WILLIAM|ELIZABETH|CHARLES|JAMES|HENRY)\s+(?:2\s*ND|2ND)\b", r"\1 II"),
            (r"(?i)\b(GEORGE|EDWARD|WILLIAM|ELIZABETH|CHARLES|JAMES|HENRY)\s+(?:3\s*RD|3RD)\b", r"\1 III"),
            (r"(?i)\b(GEORGE|EDWARD|WILLIAM|ELIZABETH|CHARLES|JAMES|HENRY)\s+(?:4\s*TH|4TH)\b", r"\1 IV"),
            (r"(?i)\b(GEORGE|EDWARD|WILLIAM|ELIZABETH|CHARLES|JAMES|HENRY)\s+(?:5\s*TH|5TH)\b", r"\1 V"),
            (r"(?i)\b(GEORGE|EDWARD|WILLIAM|ELIZABETH|CHARLES|JAMES|HENRY)\s+(?:6\s*TH|6TH)\b", r"\1 VI"),
            (r"(?i)\b(GEORGE|EDWARD|WILLIAM|ELIZABETH|CHARLES|JAMES|HENRY)\s+(?:7\s*TH|7TH)\b", r"\1 VII"),
            (r"(?i)\b(GEORGE|EDWARD|WILLIAM|ELIZABETH|CHARLES|JAMES|HENRY)\s+(?:8\s*TH|8TH)\b", r"\1 VIII"),
            (r"(?i)\bELIZ\s+(?:2\s*ND|2ND)\b", "ELIZABETH II"),
        ]
        for pat, repl in monarch_ordinals:
            if re.search(pat, clean):
                old_m = clean
                clean = re.sub(pat, repl, clean)
                if old_m != clean:
                    changes.append(f"Standardized monarch ordinal to Roman numeral: '{old_m}' -> '{clean}'")

        # Normalize number words preceding currency/denomination words to digits
        # (e.g. "ONE BOLIVIANO" -> "1 BOLIVIANO", "TWENTY CENTS" -> "20 CENTS")
        sorted_words = sorted(cls.NUM_WORDS.keys(), key=len, reverse=True)
        words_pat = "|".join(sorted_words).replace(" ", r"\s*")
        curr_pat = cls.WORLD_CURRENCY_UNITS + r"|SHILLINGS?|POUNDS?|PENCE|PENNY|PENNIES|SOVEREIGNS?"

        def _replace_num_word(m):
            matched_word = re.sub(r"\s+", " ", m.group(1).upper())
            digit = cls.NUM_WORDS.get(matched_word, matched_word)
            unit = m.group(2)
            return f"{digit} {unit}"

        pattern = r"\b(" + words_pat + r")\s+(" + curr_pat + r")\b"
        if re.search(pattern, clean, flags=re.IGNORECASE):
            old_val = clean
            clean = re.sub(pattern, _replace_num_word, clean, flags=re.IGNORECASE)
            if old_val != clean:
                changes.append(f"Normalized number word to digit in title: '{old_val}' -> '{clean}'")

        # Strip trailing condition grades and noise qualifiers from catalog title
        # (e.g. "EF", "VF", "NICE CIRC", "NICE CIR", "GFPLUS", "WORN", "ABVFINE", "UNC", "NCIRC", "AVCIRC", "VCIRC", "NUNC")
        prefix = r"(?:BRILLIANT\s+|NICE\s+|ICE\s+|NI\s+|VERY\s+|V\s+|V\/\s*|GOOD\s+|G\s+|NEAR\s+|NR\s+|ABOUT\s+|AB\s+|ALMOST\s+|AM\s+|B\/\s*|(?:A|AB|AM|AV|B|N|NR)\s+)?"
        modifier = r"(?:ABN|ABVB|NFV|ANV|ABV|AB|AN|AM|AV|NR|NE|GE|GVF|GV|GFV|GF|NB|N|G|V|M|R|A|B)?"
        base = r"(?:EFINE|EFIME|EF|NEFF|XF|AU|VFINE|VFI|VF|VFF|FINE|FI|F|CIRC?|CIRCC|CRC|CICR|CI\dRC|UNC|BUNC|BU|WORN|WORM|WON|WO|POOR|FAIR|VG|AG|GOOD|GFV|GF|GVF|GV|NICE)"
        specials = r"UNCIRCULATED|UNCRCULATED|CIRCULATED|CIRCULTED|PROOFLIKE|PROOF\s*LIKE|PROOF\??|GOODFINE|GOODVFINE|NICECIRC|NICECIR|AVCIRC|VCIRC|VWORN|VERYWORN|VERYFINE|NEARUNC|NEARFINE|NEARVFINE|NRVERYFINE|NRVFINE|CIRCFINE|CIRC\s*(?:\/|\s)\s*WORN|PPOSS\s*PROOF|NVINE|VINE|ABEFINE|ABEF|NEFINE"
        suffix = r"(?:\/(?:UNC|WORN|WORM))?(?:\s*(?:PLUS|\+{1,2}|PUS|LUS|P))?(?:\s*\+{1,2})?"

        grade_pattern = re.compile(
            r"\s*(?:"
            r"\b" + prefix + r"(?:" + modifier + base + r"|" + specials + r")" + suffix +
            r")\s*$",
            re.IGNORECASE,
        )
        if grade_pattern.search(clean):
            stripped = grade_pattern.sub("", clean).strip(" \t,-;")
            if stripped:
                changes.append(f"Stripped condition grade from title: '{clean}' -> '{stripped}'")
                clean = stripped
            else:
                changes.append(f"Stripped pure condition grade title: '{clean}' -> ''")
                clean = ""

        # Collapse any resulting double spaces
        clean = re.sub(r"\s+", " ", clean).strip(" \t,-;")
        return clean, changes

    @classmethod
    def sanitize_country(cls, raw_country: str) -> Tuple[Optional[str], List[str]]:
        """Standardizes country names (e.g. Brasil -> Brazil, ALBANIA -> Albania)."""
        changes: List[str] = []
        if not raw_country:
            return None, changes
        c = cls.clean_text_hygiene(raw_country)
        if c.upper() == "BRASIL":
            changes.append(f"Standardized country '{raw_country}' -> 'Brazil'")
            return "Brazil", changes
        if c.upper() == "NEWZEALAND":
            changes.append(f"Standardized country '{raw_country}' -> 'New Zealand'")
            return "New Zealand", changes
        if c.upper() in ("PHILIPINES", "PHILLIPINES", "PHILIPPINES"):
            changes.append(f"Standardized country '{raw_country}' -> 'Philippines'")
            return "Philippines", changes
        if c.upper() == "CARACAO":
            changes.append(f"Standardized country '{raw_country}' -> 'Curacao'")
            return "Curacao", changes
        norm_upper = re.sub(r"\s+", " ", c.upper())
        norm_no_dot = norm_upper.rstrip(".")
        if norm_no_dot in (
            "BRITISH CARIBBEAN TERR", "BRITISH CARIBBEAN TERRITORIES",
            "BRITISH CARRIBEAN TERR", "BRITISH CARRIBEAN TERRITORIES",
            "BRIT CARIB TERR", "BRITISH CARB TERR", "BRITISH CARIBB TERR", "BRITISH CARIBBEN TERR"
        ):
            changes.append(f"Standardized country '{raw_country}' -> 'British Caribbean Terr'")
            return "British Caribbean Terr", changes
        if norm_no_dot in ("EAST CARIBBEAN STATES", "EAST CARIBEAN STATES", "EAST CARRIBEAN STATES", "EASTERN CARIBBEAN STATES"):
            changes.append(f"Standardized country '{raw_country}' -> 'East Caribbean States'")
            return "East Caribbean States", changes
        if norm_no_dot in ("EAST CARIBBEAN TERRITORIES", "EAST CARIBBEAN TERR", "EAST CARIBEAN TERRITORIES", "EAST CARRIBEAN TERRITORIES"):
            changes.append(f"Standardized country '{raw_country}' -> 'East Caribbean Territories'")
            return "East Caribbean Territories", changes
        if norm_upper == "HONGKONG":
            changes.append(f"Standardized country '{raw_country}' -> 'Hong Kong'")
            return "Hong Kong", changes
        if norm_upper in ("CAMEROUN", "CAMEROON"):
            changes.append(f"Standardized country '{raw_country}' -> 'Cameroon'")
            return "Cameroon", changes
        if norm_upper in ("GIBRALTER", "GIBRALTAR"):
            changes.append(f"Standardized country '{raw_country}' -> 'Gibraltar'")
            return "Gibraltar", changes
        if norm_upper in ("AFGANISTAN", "AFGHANISTAN"):
            changes.append(f"Standardized country '{raw_country}' -> 'Afghanistan'")
            return "Afghanistan", changes
        if norm_upper in ("THIRD FARTHING", "THIRD FARTHINGS", "THIRD FARTHING."):
            changes.append(f"Standardized country '{raw_country}' -> 'Great Britain'")
            return "Great Britain", changes
        if norm_upper in ("BULK COLLECTIONS", "BULK LOTS", "COIN SETS / CASED ITEMS", "COIN SETS", "CASED ITEMS", "COIN SETS/CASED ITEMS", "BULK COLLECTION", "BULK LOT"):
            changes.append(f"Detected pseudo-country '{raw_country}' - flagged for section/lot conversion")
            return None, changes
        if norm_upper in ("UNKNOWN COUNTRY", "UNKOWN COUNTRY", "UNKNOWN", "SILVER WORLD COINS", "WORLD COINS", "WORLD"):
            changes.append(f"Standardized unknown country taxonomy '{raw_country}' -> 'Unknown Country'")
            return "Unknown Country", changes
        if norm_upper == "JORDON":
            changes.append(f"Standardized country '{raw_country}' -> 'Jordan'")
            return "Jordan", changes
        if norm_upper in ("MUSCAT & OBAN", "MUSCAT AND OBAN"):
            changes.append(f"Standardized country '{raw_country}' -> 'Muscat & Oman'")
            return "Muscat & Oman", changes
        if norm_upper in ("STRAIGHTS SETTLEMENT", "STRAIGHTS SETTLEMENTS"):
            changes.append(f"Standardized country '{raw_country}' -> 'Straits Settlements'")
            return "Straits Settlements", changes
        if norm_upper in ("ITALY & STATES", "ITALY AND STATES"):
            changes.append(f"Standardized country '{raw_country}' -> 'Italy'")
            return "Italy", changes
        if norm_upper in ("CAYMAN ISLAND", "CAYMAN ISLANDS", "CAYMEN", "CAYMEN ISLAND", "CAYMEN ISLANDS"):
            changes.append(f"Standardized country '{raw_country}' -> 'Cayman Islands'")
            return "Cayman Islands", changes
        if re.search(r"\bCONGO\s+DEMORCRATIC\s+REPUBLIC\b", norm_upper):
            changes.append(f"Standardized country '{raw_country}' -> 'Congo Democratic Republic'")
            return "Congo Democratic Republic", changes
        if norm_upper == "CEYLON":
            changes.append(f"Standardized country '{raw_country}' -> 'Ceylon'")
            return "Ceylon", changes
        if norm_upper == "DOMINICA":
            changes.append(f"Standardized country '{raw_country}' -> 'Dominica'")
            return "Dominica", changes
        if norm_upper in ("DOMINICAN REPUBLIC", "DOMINICAN REP", "DOMINICAN REP."):
            changes.append(f"Standardized country '{raw_country}' -> 'Dominican Republic'")
            return "Dominican Republic", changes
        if norm_upper in ("EAST GERMANY", "GERMAN DEMOCRATIC REPUBLIC", "GDR", "DDR"):
            changes.append(f"Standardized country '{raw_country}' -> 'East Germany'")
            return "East Germany", changes
        if norm_upper in ("EAST INDIA CO", "EAST INDIA CO.", "EAST INDIA COMPANY"):
            changes.append(f"Standardized country '{raw_country}' -> 'India'")
            return "India", changes
        if norm_upper in ("EAST AFRICA PROTECTORATE", "EAST AFRICA & UGANDA PROTECTORATE", "EAST AFRICA AND UGANDA PROTECTORATE"):
            changes.append(f"Standardized country '{raw_country}' -> 'East Africa'")
            return "East Africa", changes
        if norm_upper in ("EAST CARRIBEAN TERRITORIES", "EAST CARIBEAN TERRITORIES"):
            changes.append(f"Standardized country '{raw_country}' -> 'East Caribbean Territories'")
            return "East Caribbean Territories", changes
        if norm_upper in ("FALKLANDS", "FALKLAND ISLANDS", "FALKLAND ISLAND"):
            changes.append(f"Standardized country '{raw_country}' -> 'Falkland Islands'")
            return "Falkland Islands", changes
        if norm_upper in ("POLYNESIA", "FRENCH POLYNESIA", "FRENCH OCEANIA"):
            changes.append(f"Standardized country '{raw_country}' -> 'French Polynesia'")
            return "French Polynesia", changes
        if norm_upper in ("FRENCH INDOCHINA", "FRENCH INDO CHINA", "FRENCH COCHIN-CHINA", "FRENCH COCHIN CHINA"):
            changes.append(f"Standardized country '{raw_country}' -> 'French Indo China'")
            return "French Indo China", changes
        if norm_upper in ("FRENCH SOMALIA", "FRENCH SOMALILAND", "FRENCH AFARS AND ISSAS", "FRENCH AFARS & ISSAS"):
            changes.append(f"Standardized country '{raw_country}' -> 'French Somalia'")
            return "French Somalia", changes
        if norm_no_dot in ("FRENCH OVERSEAS TERR", "FRENCH OVERSEAS TERRITORIES"):
            changes.append(f"Standardized country '{raw_country}' -> 'French Overseas Terr'")
            return "French Overseas Terr", changes
        if norm_upper in ("FRENCH EQUATORIAL AFRICA", "EQUATORIAL AFRICAN STATES"):
            changes.append(f"Standardized country '{raw_country}' -> 'French Equatorial Africa'")
            return "French Equatorial Africa", changes
        if norm_upper in ("FRENCH WEST AFRICA", "WEST AFRICAN STATES"):
            changes.append(f"Standardized country '{raw_country}' -> 'French West Africa'")
            return "French West Africa", changes
        if norm_upper == "FRENCH GUIANA":
            changes.append(f"Standardized country '{raw_country}' -> 'French Guiana'")
            return "French Guiana", changes
        if norm_upper == "FIJI":
            changes.append(f"Standardized country '{raw_country}' -> 'Fiji'")
            return "Fiji", changes
        if norm_upper in ("GERMAN STATES", "GERMAN EMPIRE"):
            changes.append(f"Standardized country '{raw_country}' -> 'Germany'")
            return "Germany", changes
        if norm_upper == "BRITISH HONDURAS":
            changes.append(f"Standardized country '{raw_country}' -> 'Honduras'")
            return "Honduras", changes
        if norm_upper in ("CHANNEL ISLANDS", "CHANNEL ISLAND"):
            changes.append(f"Standardized country '{raw_country}' -> 'Guernsey'")
            return "Guernsey", changes
        if norm_upper in ("KUTCH", "CUTCH", "CUTCH STATE", "KUTCH STATE"):
            changes.append(f"Standardized country '{raw_country}' -> 'India'")
            return "India", changes
        if norm_upper in ("BURMA", "MYANMAR"):
            changes.append(f"Standardized country '{raw_country}' -> 'Myanmar'")
            return "Myanmar", changes
        if norm_upper in ("MALAYA BRITISH BORNEO", "MALAY BRIT BORNEO", "MALAY BRITISH BORNEO", "MALAYA BRIT BORNEO"):
            changes.append(f"Standardized country '{raw_country}' -> 'Malaya & British Borneo'")
            return "Malaya & British Borneo", changes
        if norm_upper in ("NORTH MACEDONIA", "MACEDONIA"):
            changes.append(f"Standardized country '{raw_country}' -> 'Macedonia'")
            return "Macedonia", changes
        if norm_upper in ("NETHERLANDS EAST INDIES", "NETHERLAND EAST INDIES", "DUTCH EAST INDIES"):
            changes.append(f"Standardized country '{raw_country}' -> 'Netherlands East Indies'")
            return "Netherlands East Indies", changes
        if norm_upper in ("PRUSSIA", "PREUSSEN"):
            changes.append(f"Standardized country '{raw_country}' -> 'Germany'")
            return "Germany", changes
        if norm_upper in ("RUMANIA", "ROUMANIA"):
            changes.append(f"Standardized country '{raw_country}' -> 'Romania'")
            return "Romania", changes
        if norm_upper in ("WESTERN SAMOA", "SAMOA"):
            changes.append(f"Standardized country '{raw_country}' -> 'Samoa'")
            return "Samoa", changes
        if norm_upper in ("SANMARINO", "SAN MARINO"):
            changes.append(f"Standardized country '{raw_country}' -> 'San Marino'")
            return "San Marino", changes
        if norm_upper == "SAUDI ARABIA":
            changes.append(f"Standardized country '{raw_country}' -> 'Saudi Arabia'")
            return "Saudi Arabia", changes
        if norm_upper == "SIERRA LEONE":
            changes.append(f"Standardized country '{raw_country}' -> 'Sierra Leone'")
            return "Sierra Leone", changes
        if norm_upper in ("SLOAKIA", "SLOVAKIA", "SLOVAK REPUBLIC"):
            changes.append(f"Standardized country '{raw_country}' -> 'Slovakia'")
            return "Slovakia", changes
        if norm_upper == "SLOVENIA":
            changes.append(f"Standardized country '{raw_country}' -> 'Slovenia'")
            return "Slovenia", changes
        if norm_upper in ("SOLOMON ISLAND", "SOLOMON ISLANDS"):
            changes.append(f"Standardized country '{raw_country}' -> 'Solomon Islands'")
            return "Solomon Islands", changes
        if norm_upper in ("KOREA", "SOUTH KOREA", "REPUBLIC OF KOREA", "ROK"):
            changes.append(f"Standardized country '{raw_country}' -> 'South Korea'")
            return "South Korea", changes
        if norm_upper in ("SPAIN", "ESPANA", "ESPAÑA"):
            changes.append(f"Standardized country '{raw_country}' -> 'Spain'")
            return "Spain", changes
        if norm_upper in ("ST HELENA", "ST. HELENA", "ST HELENA & ASCENSION", "ST. HELENA & ASCENSION", "SAINT HELENA"):
            changes.append(f"Standardized country '{raw_country}' -> 'St. Helena & Ascension'")
            return "St. Helena & Ascension", changes
        if norm_upper in ("STRAIGHTS SETTLEMENT", "STRAIGHTS SETTLEMENTS", "STRAITS SETTLEMENT", "STRAITS SETTLEMENTS"):
            changes.append(f"Standardized country '{raw_country}' -> 'Straits Settlements'")
            return "Straits Settlements", changes
        if norm_upper in ("SURINAM", "SURINAME"):
            changes.append(f"Standardized country '{raw_country}' -> 'Suriname'")
            return "Suriname", changes
        if norm_upper in ("SYRIA", "SYRIAN ARAB REPUBLIC", "SYRIAN ARAB REP", "SYRIAN ARAB REP.", "SYRIA UNITED ARAB REP", "SYRIA UNITED ARAB REPUBLIC", "SYRIA UNITED ARAB REP."):
            changes.append(f"Standardized country '{raw_country}' -> 'Syria'")
            return "Syria", changes
        if norm_upper in ("TAIWAN", "REPUBLIC OF CHINA", "ROC"):
            changes.append(f"Standardized country '{raw_country}' -> 'Taiwan'")
            return "Taiwan", changes
        if norm_upper in ("THAILAND", "SIAM"):
            changes.append(f"Standardized country '{raw_country}' -> 'Thailand'")
            return "Thailand", changes
        if norm_upper == "TONGA":
            changes.append(f"Standardized country '{raw_country}' -> 'Tonga'")
            return "Tonga", changes
        if norm_upper in ("TURKEY", "TURKIYE", "TÜRKIYE", "OTTOMAN EMPIRE", "OTTOMAN"):
            changes.append(f"Standardized country '{raw_country}' -> 'Turkey'")
            return "Turkey", changes
        if norm_upper in ("UNITED ARAB EMIRATES", "UNITED ARAB", "UAE", "U.A.E."):
            changes.append(f"Standardized country '{raw_country}' -> 'United Arab Emirates'")
            return "United Arab Emirates", changes
        if norm_upper in ("UNITED STATES", "UNITED STATES OF AMERICA", "USA", "U.S.A.", "US", "U.S."):
            changes.append(f"Standardized country '{raw_country}' -> 'United States'")
            return "United States", changes
        if norm_upper in ("URUGUAY", "URUGUAYAN"):
            changes.append(f"Standardized country '{raw_country}' -> 'Uruguay'")
            return "Uruguay", changes
        if norm_upper in ("VENEZUELA", "VENEZUELAN"):
            changes.append(f"Standardized country '{raw_country}' -> 'Venezuela'")
            return "Venezuela", changes
        # Canonicalize ALL-CAPS countries (e.g. ALBANIA -> Albania, FRANCE -> France)
        if c.isupper() and len(c) > 3 and c not in ("USA", "UAE", "USSR"):
            c_title = c.title()
            if c_title != c:
                changes.append(f"Canonicalized country casing '{raw_country}' -> '{c_title}'")
                return c_title, changes
        return c, changes

    @classmethod
    def extract_year(cls, title: str, existing_year: Any = None) -> Tuple[Optional[int], List[str]]:
        """Validates or extracts a 4-digit Gregorian year (1500-2099) from the title."""
        changes: List[str] = []

        # Find denomination amount if any in title so we don't confuse it with year (e.g. 1000 Reis, 2000 Dong)
        denom_num = None
        denom_match = re.search(r"\b(\d+)\s*(?:" + cls.WORLD_CURRENCY_UNITS + r")\b", title, re.IGNORECASE)
        if denom_match:
            try:
                denom_num = int(denom_match.group(1).replace(",", ""))
            except ValueError:
                pass

        # 1. Check parenthesized Gregorian year e.g. "1376 (1956)" or "1957 (1966)"
        paren_match = re.search(r"\((1[5-9]\d{2}|20\d{2})\)", title)
        if paren_match:
            y = int(paren_match.group(1))
            if existing_year and str(existing_year) in title:
                pass
            else:
                if existing_year != y:
                    changes.append(f"Extracted Gregorian year {y} from title parentheses")
                return y, changes

        # 2. Find all 4-digit years in title (including years with attached mintmark letters like 1942S, 1851A, 1937H)
        all_years = re.findall(r"\b(1[5-9]\d{2}|20\d{2})(?:[A-Za-z]{1,2})?\b", title)
        valid_candidates = [int(y) for y in all_years if denom_num is None or int(y) != denom_num]

        ey = None
        if existing_year is not None:
            try:
                ey = int(existing_year)
            except (ValueError, TypeError):
                pass

        if valid_candidates:
            # If existing_year is bad (None, < 1500, or identical to denomination number)
            if ey is None or ey < 1500 or (denom_num and ey == denom_num):
                best_y = valid_candidates[-1]
                changes.append(f"Extracted year {best_y} from title (replaced invalid/denom year {existing_year})")
                return best_y, changes
            if ey in valid_candidates:
                return ey, changes
            # If existing_year is outside candidate list but title clearly specifies a different year
            best_y = valid_candidates[-1]
            changes.append(f"Corrected year from {ey} to {best_y} from title")
            return best_y, changes

        if ey is not None and 1500 <= ey <= 2099:
            if denom_num and ey == denom_num:
                changes.append(f"Discarded year {ey} as it matched denomination number")
                return None, changes
            return ey, changes

        # Check Buddhist Era (Thailand) e.g. "BE 2520" or "B.E. 2520"
        be_match = re.search(r"\b(?:BE|B\.E\.)\s*(2[45]\d{2})\b|\b(24\d{2}|25[0-6]\d)\s*(?:BE|B\.E\.)\b", title, re.IGNORECASE)
        if be_match:
            be_str = be_match.group(1) or be_match.group(2)
            be_y = int(be_str)
            greg_y = be_y - 543
            if 1800 <= greg_y <= 2050:
                changes.append(f"Extracted Gregorian year {greg_y} from Buddhist Era year {be_y}")
                return greg_y, changes

        # Check Republic of China / Taiwan Minguo year e.g. "YR 70", "YEAR 70"
        roc_match = re.search(r"\b(?:YR\.?|YEAR)\s*(\d{1,3})\b", title, re.IGNORECASE)
        if roc_match:
            roc_val = int(roc_match.group(1))
            greg_y = 1911 + roc_val
            if 1912 <= greg_y <= 2040:
                changes.append(f"Extracted Gregorian year {greg_y} from Minguo year {roc_val}")
                return greg_y, changes

        return None, changes

    @classmethod
    def sanitize_item(cls, item: Dict[str, Any]) -> Tuple[Dict[str, Any], List[str]]:
        """
        Sanitizes a single coin dictionary (from JSON migration or Omnix plugin stdin).
        Returns: (sanitized_item_dict, list_of_applied_changes)
        """
        changes: List[str] = []
        cleaned = dict(item)

        # 1. Clean Country
        orig_country = item.get("countryName") or item.get("country_name") or item.get("country") or ""
        clean_country, country_changes = cls.sanitize_country(orig_country)

        # 2. Clean Title
        orig_title = str(item.get("title") or "")
        clean_title, title_changes = cls.sanitize_title(orig_title, country=clean_country or orig_country)
        if clean_title != orig_title:
            cleaned["title"] = clean_title if clean_title else None
            changes.extend(title_changes)

        # Check country inference from title if missing, unknown, or generic/mismatched
        c_check = (clean_country or "").strip().lower()
        is_pseudo_country = bool(orig_country and any("pseudo-country" in ch for ch in country_changes))
        needs_inference = (
            is_pseudo_country
            or not c_check
            or c_check in ("unknown country", "unkown country", "unknown", "silver world coins", "world coins")
            or (c_check in ("united states", "usa") and re.match(r"^(?:UGANDA|GEORGE)\b", clean_title or orig_title, re.IGNORECASE))
            or (c_check in ("indo china", "french indo china", "indochina") and re.match(r"^INDIA\b", clean_title or orig_title, re.IGNORECASE))
            or (c_check == "israel" and re.match(r"^(?:IRELAND|EIRE)\b", clean_title or orig_title, re.IGNORECASE))
            or (c_check in ("channel islands", "guernsey") and re.match(r"^JERSEY\b", clean_title or orig_title, re.IGNORECASE))
            or (c_check in ("channel islands", "jersey") and re.match(r"^GUERNSEY\b", clean_title or orig_title, re.IGNORECASE))
            or (c_check in ("malaya", "malaysia") and re.search(r"\b(?:British\s*Borneo|Brit\s*Borneo)\b", clean_title or orig_title, re.IGNORECASE))
            or (c_check in ("austria", "australia") and re.match(r"^(?:AUSTRALIA|AUSTRIA|AUSTRAIA|AIUSTRALIA|UNITED STATES)\b", clean_title or orig_title, re.IGNORECASE))
        )
        if needs_inference and (orig_title or clean_title):
            for pat, inf_country in cls.COUNTRY_INFERENCE:
                if (orig_title and re.search(pat, orig_title, re.IGNORECASE)) or (clean_title and re.search(pat, clean_title, re.IGNORECASE)):
                    if clean_country != inf_country:
                        country_changes.append(f"Inferred country '{inf_country}' from title (overriding '{clean_country or orig_country}')")
                        clean_country = inf_country
                    break

        if is_pseudo_country:
            orig_upper = str(orig_country).strip().upper()
            if "COIN SETS" in orig_upper or "CASED ITEMS" in orig_upper:
                cleaned["section_name"] = "Proof & Mint Sets"
                changes.append(f"Mapped pseudo-country '{orig_country}' to section 'Proof & Mint Sets'")
            elif "BULK" in orig_upper:
                if clean_country:
                    cleaned["section_name"] = "Bulk Lots & Accumulations"
                    changes.append(f"Mapped pseudo-country '{orig_country}' to section 'Bulk Lots & Accumulations'")
                cleaned["is_lot"] = True
                qty_match = re.search(r"\b(?:X\s*(?:APPROX\s*)?|APPROX(?:IMATELY)?\s*|LOT\s*(?:OF\s*)?|OF\s*)(\d+)\b", clean_title or orig_title, re.IGNORECASE)
                if qty_match:
                    cleaned["lot_count"] = int(qty_match.group(1))
                changes.append(f"Flagged pseudo-country '{orig_country}' as commercial LOT")

            if clean_country:
                cleaned["countryName"] = clean_country
                if "country" in item or "drupal_nid" in item:
                    cleaned["country"] = clean_country
                if "country_name" in item:
                    cleaned["country_name"] = clean_country
                changes.append(f"Resolved real country '{clean_country}' for pseudo-country item")
            else:
                cleaned["countryName"] = None
                if "country" in item or "drupal_nid" in item:
                    cleaned["country"] = None
                if "country_name" in item:
                    cleaned["country_name"] = None
                changes.append(f"Eliminated pseudo-country '{orig_country}' (set country to None)")

        # 3. Extract / Validate Year
        orig_year = item.get("issueYear") or item.get("issue_year") or item.get("year")
        year, year_changes = cls.extract_year(clean_title or orig_title, orig_year)
        if year is not None and year != orig_year:
            cleaned["issueYear"] = year
            changes.extend(year_changes)
            if "year" in item or "drupal_nid" in item:
                cleaned["year"] = year
                cleaned["issue_date"] = str(year)
                cleaned["issue_date_num"] = year * 10000 + 101

        # 4. Clean Denomination & Face Value
        orig_denom = item.get("denominationName") or item.get("denomination_name") or item.get("denomination") or ""
        canon_denom, fv, num_val, denom_changes = cls.sanitize_denomination(orig_denom, clean_title or orig_title, country=clean_country or orig_country)

        if canon_denom and canon_denom != orig_denom:
            cleaned["denominationName"] = canon_denom
            changes.extend(denom_changes)
            if "denomination" in item or "drupal_nid" in item:
                cleaned["denomination"] = canon_denom

        # Face value inference
        orig_fv = item.get("faceValue") or item.get("face_value")
        fv = cls.format_face_value_unicode(fv)
        if orig_fv:
            orig_fv_unicode = cls.format_face_value_unicode(orig_fv)
            if orig_fv_unicode != orig_fv:
                orig_fv = orig_fv_unicode
                cleaned["faceValue"] = orig_fv
                if "face_value" in item or "drupal_nid" in item:
                    cleaned["face_value"] = orig_fv
                changes.append(f"Formatted face value with unicode fraction: '{orig_fv}'")

        if fv and (not orig_fv or orig_fv != fv):
            cleaned["faceValue"] = fv
            if "face_value" in item or "drupal_nid" in item:
                cleaned["face_value"] = fv
            changes.append(f"Set face value to '{fv}'")

        orig_fv_num = item.get("faceValueNum") or item.get("face_value_num")
        if num_val is not None and (orig_fv_num is None or orig_fv_num == 0.0 or orig_fv_num != num_val):
            cleaned["faceValueNum"] = num_val
            if "face_value_num" in item or "drupal_nid" in item:
                cleaned["face_value_num"] = num_val
            changes.append(f"Calculated numeric face value: {num_val}")

        # Malaya vs Malaysia historical alignment:
        # Malaya existed 1939-1952 (or until 1963 federation). Malaysia formed 1963.
        # Any item with year >= 1963 under Malaya, or mentioning MALAYSIA, belongs to Malaysia.
        # Conversely, pre-1963 items mentioning Malaya & British Borneo belong to Malaya & British Borneo.
        final_yr = cleaned.get("issueYear") or cleaned.get("year")
        if clean_country in ("Malaya", "Malaysia", "Malaya & British Borneo") or orig_country in ("MALAYA", "MALAYSIA", "MALAYA & BRITISH BORNEO"):
            if final_yr and final_yr >= 1963:
                if clean_country != "Malaysia":
                    clean_country = "Malaysia"
                    cleaned["countryName"] = "Malaysia"
                    if "country" in item or "drupal_nid" in item:
                        cleaned["country"] = "Malaysia"
                    if "country_name" in item:
                        cleaned["country_name"] = "Malaysia"
                    changes.append(f"Aligned post-1963 country '{orig_country}' ({final_yr}) -> 'Malaysia'")
            elif final_yr and 1953 <= final_yr <= 1962:
                if re.search(r"\b(?:British\s*Borneo|Brit\s*Borneo)\b", clean_title, re.IGNORECASE):
                    if clean_country != "Malaya & British Borneo":
                        clean_country = "Malaya & British Borneo"
                        cleaned["countryName"] = "Malaya & British Borneo"
                        if "country" in item or "drupal_nid" in item:
                            cleaned["country"] = "Malaya & British Borneo"
                        if "country_name" in item:
                            cleaned["country_name"] = "Malaya & British Borneo"
                        changes.append(f"Aligned country to 'Malaya & British Borneo' ({final_yr}) from title")
            elif final_yr and final_yr <= 1952:
                if clean_country == "Malaysia":
                    clean_country = "Malaya"
                    cleaned["countryName"] = "Malaya"
                    if "country" in item or "drupal_nid" in item:
                        cleaned["country"] = "Malaya"
                    if "country_name" in item:
                        cleaned["country_name"] = "Malaya"
                    changes.append(f"Aligned pre-1953 country to 'Malaya' ({final_yr})")

        # Update cleaned country
        if clean_country and clean_country != orig_country:
            cleaned["countryName"] = clean_country
            changes.extend(country_changes)
            if "country" in item or "drupal_nid" in item:
                cleaned["country"] = clean_country
            if "country_name" in item:
                cleaned["country_name"] = clean_country

            # If inventory location exists, update country in location string too
            if isinstance(cleaned.get("inventory"), dict):
                loc = cleaned["inventory"].get("location")
                if loc and "BRASIL" in loc:
                    cleaned["inventory"]["location"] = loc.replace("BRASIL", "Brazil")
                    changes.append("Updated country in staging location to 'Brazil'")

        # 5. Clean dynamic details map if present
        details = item.get("details")
        if isinstance(details, dict):
            clean_details = {}
            for k, v in details.items():
                ck = cls.clean_text_hygiene(str(k))
                cv = cls.clean_text_hygiene(str(v)) if isinstance(v, str) else v
                clean_details[ck] = cv
            if clean_details != details:
                cleaned["details"] = clean_details
                changes.append("Sanitized details map text encoding")

        # 6. Title Canonicalization
        # Check if the title is purely redundant seller shorthand or redundant with
        # Country + Denomination/FaceValue + Year without special commemorative/portrait/variety notes.
        curr_title = cleaned.get("title")
        if curr_title:
            for pat in cls.REDUNDANT_TITLE_PATTERNS:
                if pat.match(curr_title):
                    changes.append(f"Set redundant seller shorthand title to None: '{orig_title}'")
                    cleaned["title"] = None
                    curr_title = None
                    break

        final_country = cleaned.get("countryName") or cleaned.get("country") or ""
        final_fv = cleaned.get("faceValue") or cleaned.get("face_value") or ""
        final_year = cleaned.get("issueYear") or cleaned.get("year")

        if curr_title and final_country and final_fv and final_year:
            # Test if removing standard components leaves extra distinguishing keywords
            test_t = curr_title
            # Strip country (including aliases/demonyms)
            country_pat = cls.COUNTRY_ALIASES.get(final_country.lower(), re.escape(final_country))
            test_t = re.sub(r"(?i)(?<!\w)(?:" + country_pat + r")(?!\w)", "", test_t)
            # 1. Strip year range / dual strike year containing final_year (e.g. 1944/1975, 1944-1975, 1944/75, 1975/1944)
            test_t = re.sub(r"\b" + str(final_year) + r"\s*[\/-]\s*(?:1[5-9]\d{2}|2[0-5]\d{2}|\d{2})\b", "", test_t)
            test_t = re.sub(r"\b(?:1[5-9]\d{2}|2[0-5]\d{2})\s*[\/-]\s*" + str(final_year) + r"\b", "", test_t)
            # 2. Strip single year and optional attached mintmark letter (e.g. 1851A, 1912H, 1937H)
            test_t = re.sub(r"\b" + str(final_year) + r"(?:[A-Za-z]{1,2})?\b", "", test_t)
            # 3. Strip parenthesized secondary/restrike year or non-Gregorian year e.g. (1975), (1331), (75), (YR 42), (*78), (*1978)
            test_t = re.sub(r"\(\s*(?:\*|STAR\s*|YR\.?\s*|YEAR\s*)?(?:1[2-9]\d{2}|2[0-5]\d{2}|[789]\d{2}|\d{1,2})\s*\)", "", test_t, flags=re.IGNORECASE)
            # 4. Strip slash/hyphen/AH/SH non-Gregorian dual dates or leftover slash years (e.g. 1984/1404, 1404/1984, /1975, AH1392, 1972 AH 1392)
            test_t = re.sub(r"[\/-]\s*(?:1[2-9]\d{2}|2[0-5]\d{2}|[789]\d{2}|\d{2})\b", "", test_t)
            test_t = re.sub(r"\b(?:1[2-9]\d{2}|2[0-5]\d{2}|[789]\d{2})\s*[\/-]", "", test_t)
            test_t = re.sub(r"\b(?:AH|SH)?\s*(?:1[234]\d{2}|[789]\d{2})\s*(?:AH|SH)?\b", "", test_t, flags=re.IGNORECASE)
            test_t = re.sub(r"\b(?:VS|V\.S\.|SAMBAT|BE|B\.E\.|SE)\s*(?:1[6-9]\d{2}|2[0-5]\d{2})\b", "", test_t, flags=re.IGNORECASE)
            test_t = re.sub(r"\b(?:1[6-9]\d{2}|2[0-5]\d{2})\s*(?:VS|V\.S\.|SAMBAT|BE|B\.E\.|SE)\b", "", test_t, flags=re.IGNORECASE)
            # Strip Spanish star dates like *78, *1978, STAR 78
            test_t = re.sub(r"\*\s*\d{2,4}\b|\bSTAR\s*\d{2,4}\b", "", test_t, flags=re.IGNORECASE)
            # Strip any remaining secondary 4-digit calendar year if primary year was already extracted
            test_t = re.sub(r"\b(?:1[5-9]\d{2}|2[0-5]\d{2})\b", "", test_t)
            # Strip 5-digit year typos e.g. 20058, 19603
            test_t = re.sub(r"\b(?:1[5-9]\d{3}|20\d{3})\b", "", test_t)
            test_t = re.sub(r"\b(?:YR\.?|YEAR)\s*\d{1,2}\b", "", test_t, flags=re.IGNORECASE)
            test_t = re.sub(r"\(\s*\)|\[\s*\]", "", test_t)
            # Strip face value phrase and parts (sorted longest first to avoid partial numeric collisions e.g. '2' before '1/2')
            fv_variants = set()
            if final_fv:
                fv_variants.add(final_fv)
                fv_variants.add(cls.format_face_value_unicode(final_fv))
                ascii_fv = (
                    final_fv.replace("½", "1/2").replace("¼", "1/4").replace("¾", "3/4")
                    .replace("⅓", "1/3").replace("⅔", "2/3").replace("⅛", "1/8")
                    .replace("⅜", "3/8").replace("⅝", "5/8").replace("⅞", "7/8")
                )
                fv_variants.add(ascii_fv)
            for fv_variant in sorted(fv_variants, key=len, reverse=True):
                test_t = re.sub(r"(?i)\b" + re.escape(fv_variant) + r"\b", "", test_t)
                for p in sorted(fv_variant.split(), key=len, reverse=True):
                    test_t = re.sub(r"(?i)\b" + re.escape(p) + r"\b", "", test_t)
            # Strip numeric face value / fractions if present (e.g. 1 in "1 PENNY", 1/2 in "1/2 PENNY", 15 in "15 CENTS")
            final_fv_num = cleaned.get("faceValueNum") or cleaned.get("face_value_num")
            if final_fv_num is not None:
                try:
                    fval = float(final_fv_num)
                    if fval.is_integer():
                        test_t = re.sub(r"\b" + str(int(fval)) + r"\b", "", test_t)
                    elif abs(fval - 0.5) < 1e-5:
                        test_t = re.sub(r"\b(?:1/2|5/10|½)\b", "", test_t)
                    elif abs(fval - 0.25) < 1e-5:
                        test_t = re.sub(r"\b(?:1/4|¼)\b", "", test_t)
                    elif abs(fval - 0.75) < 1e-5:
                        test_t = re.sub(r"\b(?:3/4|¾)\b", "", test_t)
                    elif abs(fval - 0.1) < 1e-5:
                        test_t = re.sub(r"\b1/10\b", "", test_t)
                    elif abs(fval - 0.125) < 1e-5:
                        test_t = re.sub(r"\b(?:1/8|⅛)\b", "", test_t)
                    elif abs(fval - 0.083333) < 1e-3:
                        test_t = re.sub(r"\b(?:1/12|1/3|⅓)\b", "", test_t)
                    elif abs(fval - 0.0625) < 1e-5:
                        test_t = re.sub(r"\b(?:1/16|1/4|¼)\b", "", test_t)
                except (ValueError, TypeError):
                    pass
            # Strip denomination name if different
            final_denom = cleaned.get("denominationName") or cleaned.get("denomination") or ""
            if final_denom:
                test_t = re.sub(r"(?i)\b" + re.escape(final_denom) + r"\b", "", test_t)
                for p in sorted(final_denom.split(), key=len, reverse=True):
                    test_t = re.sub(r"(?i)\b" + re.escape(p) + r"\b", "", test_t)
                joined_denom = final_denom.replace(" ", "")
                if joined_denom != final_denom:
                    test_t = re.sub(r"(?i)\b" + re.escape(joined_denom) + r"\b", "", test_t)
            # Strip common number words, pre-decimal denomination tokens, and currency noise
            noise = (
                r"\b(?:AND|NEW|ONE|TWO|THREE|FOUR|FIVE|SIX|SEVEN|EIGHT|NINE|TEN|"
                r"ELEVEN|TWELVE|THIRTEEN|FOURTEEN|FIFTEEN|SIXTEEN|SEVENTEEN|EIGHTEEN|NINETEEN|"
                r"TWENTY|THIRTY|FORTY|FIFTY|SIXTY|SEVENTY|EIGHTY|NINETY|HUNDRED|HALF|QUARTER|"
                r"TENTH|THIRD|"
                r"1/2|½|1/3|⅓|1/4|¼|3/4|¾|1/10|5/10|1/8|⅛|1/12|1/16|1|2|3|4|5|6|10|15|20|25|50|100|200|500|"
                r"(?:1/2|½)\s*P\b|"
                r"HALFPENCE|HALFPENNY|HA'?PENNY|THREEPENCE|THREEPENNY|FOURPENCE|SIXPENCE|FARTHING|FLORIN|CROWNS?|SOVEREIGN|GROAT|"
                r"CENTS?|CENTAVOS?|CENTIMES?|CENTIMOS?|DOLLARS?|FRANCS?|SHILLINGS?|PENCE|PENNY|"
                r"PENNIES|REIS|REISS|FEN|SENGI[S]?|PRUT(?:A|OT|AT)?|DIME|DIMES|NICKEL|NICKELS|SILVER|"
                r"PES[EA]TAS?|KOPE(?:CK|[CK])S?|LIRA|LIRE|ESCUDOS?|RUPIAH|LEONES?|"
                r"BAISA|MILLIEMES?|DIRHAMS?|DRACHMA(?:I|ES)?|KORUN[AUY]?|HALER(?:OV|OVY|[EUAI])?|HALERA|"
                r"HALIEROV|PFENNIG(?:E|S)?|RENTENPFENNIG|REICHS?PFENNIG(?:E|S)?|"
                r"KRONER?|KRONA|KRONEN|KROON|ORE|ÖRE|DINAR(?:A|S)?|ROUBLES?|RUBLES?|"
                r"GULDEN|GUILDER|RAPPEN|FORINT|FILLER|YEN|YUAN|JIAO|RUPEES?|"
                r"PAISA|ANNAS?|MILS?|FILS?|SOL(?:ES)?|RIALS?|RIYALS?|HALALA[S]?|GHIRSH|QIRSH|SANTIM(?:I)?|"
                r"SEN|SENE|WON|BAHT|SATANG|SALUNG|FUANG|ATT[S]?|SOLOT|ZLOTYCH|ZŁOTYCH|ZLOTE|ZŁOTE|ZLOTY|ZŁOTY|RAND|PESOS?|BOLIVIANOS?|BOLIANOS?|"
                r"LEK|GROSCHEN|HELLER|MARKKA[A]?|KUNA|KWACHA|KINA|TOEA|"
                r"CEDI[S]?|PICE|KREUZER|COLON(?:ES)?|BOL[IÍ]VAR(?:ES)?|BOLIVARS?|CRUZEIRO[S]?|CRUZIERO[S]?|CRUZADOS?\s*NOVOS?|CRUZADOS?|BALBOA[S]?|"
                r"PENGO[S]?|PENG[OÖŐ]S?|PENGOE|EYRIR|AURAR|RUPPIAH[S]?|"
                r"DHINGLO[S]?|DINGLO[S]?|DOKDO[S]?|DOKDA[S]?|TRAMBIYO[S]?|PAYALO[S]?|KORI[S]?|"
                r"PAHLAVI|KRANS?|RIN|SHOWA|HEISEI|MEIJI|TAISHO|"
                r"CENT[EIÉ]SIM[OI][S]?|CENT[EIÉ]SIMOS?|LAT[ISU]?|SANTIM(?:I|S|U)?|SANTIMAT|"
                r"LITA[SIU]?|CENTA[SIU]?|DENAR(?:I|S)?|DENI|LAARI|"
                r"MAZUNA[S]?|FALUS|KYAT[S]?|"
                r"DAM[S]?|SUKA[S]?|MOHAR[S]?|VS|SAMBAT|"
                r"DUIT(?:EN)?|STUI?Y?VER[S]?|ROEPJAH[S]?|"
                r"CHON|DPRK|MEDIO|CUARTO|DECIMO|DINERO[S]?|"
                r"GROSZ(?:Y|E)?|THALER[S]?|TALER[S]?|SILBERGROSCHEN|VEREINSTHALER[S]?|REICHTHALER[S]?|"
                r"PREUSSEN|PRUSSIA|"
                r"DOUBLES?|LEPT[AO]N?|NICR|"
                r"LE[UI]|BAN[I]?|TALA[S]?|HALIER(?:E|OV)?|STOTIN(?:OV|I|U)?|MARAVEDI[S]?|PA'?ANGA[S]?|HAU|SENITI|LIRASI|KURU[SŞ]|KURUSH|PARA|STAR|"
                r"C[EÉ]NTIMO[S]?|CUARTILLO[S]?|EAGLE[S]?|NUEVO\s*PESO[S]?|"
                r"GEORGE\s*(?:VI|VII|VIII|IV|III|II|I|V|\d+th|\d+rd|\d+nd|\d+st)?|"
                r"EDWARD\s*(?:VII|VIII|\d+th)?|"
                r"VICTORIA|"
                r"ELIZABETH\s*(?:II|2ND)?|"
                r"ELIZ(?!\s*Terr)|"
                r"QE\s*II|QE2|"
                r"POUNDS?|£|"
                r"COINS?|"
                r"NEWPENCE|NEW\s*PENCE|"
                r"SHILL[I]?NGS?|"
                r"POSS|"
                r"JUBIL[L]?EE|"
                r"WILLIAM\s*(?:IV|\d+th)?|"
                r"CHARLES\s*(?:III|II|I|\d+th)?|"
                r"HCN\s*GJ|HCN|V\s*GJ|N\s*GJ|CS\s*GJ|GJ|"
                r"CIRC|UNC|BU|EF|VF|F|FINE|WORN|POOR|"
                r"NCIRC|NICECIRC|AVCIRC|VCIRC|NUNC|NEARUNC|NEARFINE|NEARVFINE|NRFINE|NRVFINE|NVFINE|NVINE|VINE|"
                r"PLUS|ABFINE|GFINEPLUS|VFPLUS|FINEPLUS|NEAR\s*FINE|ABVFINE|NFINE|VFINE|ABEFINE|ABEF|NEFINE|"
                r"GFPLUS|GFP|GF|GVFPLUS|GVF|GVFINEPLUS|GVFINE|FPLUS|EFPLUS|VFINEPLUS|"
                r"NICE\s*CIR(?:C)?|AV\s*CIR(?:C)?|CI\dRC)\b"
            )
            test_t = re.sub(noise, "", test_t, flags=re.IGNORECASE)
            # Strip standalone numeric Drupal node IDs / lot codes (e.g. 28642, 31754, 8073)
            test_t = re.sub(r"\b\d{4,6}\b", "", test_t)
            # Strip standalone single/two-letter mintmarks (e.g. H, A, D, S, BB, CC, Mo) - not hyphenated e.g. D-Day
            test_t = re.sub(r"(?<!-)\b(?:[A-HJ-NP-Z]{1,2}|Mo)\b(?!-)", "", test_t)
            test_t = re.sub(r"\(\s*\)|\[\s*\]", "", test_t)
            test_t = re.sub(r"(?<=\s)[,\-\/;&]+(?=\s)", " ", test_t)
            test_t = re.sub(r"[ \t,;/]+", " ", test_t).strip(" \t,.-;/")

            # If no extra distinguishing words remain, the title is redundant with
            # Country + Face Value + Year. Set to None so only distinct/uncleaned titles remain.
            if not test_t:
                if cleaned.get("title") is not None:
                    changes.append(f"Set redundant title to None: '{cleaned.get('title')}'")
                    cleaned["title"] = None
            else:
                if test_t != cleaned.get("title"):
                    changes.append(f"Trimmed redundant tokens from title '{cleaned.get('title')}' -> '{test_t}'")
                    cleaned["title"] = test_t

        return cleaned, changes

    @classmethod
    def sanitize_batch(cls, items: List[Dict[str, Any]]) -> Tuple[List[Dict[str, Any]], Dict[str, Any]]:
        """
        Cleans a collection of coin items, gathering audit metrics.
        Returns: (cleaned_items, stats_summary)
        """
        cleaned_items = []
        total_changes = 0
        changed_item_count = 0
        all_change_log: List[str] = []

        for item in items:
            clean_item, changes = cls.sanitize_item(item)
            cleaned_items.append(clean_item)
            if changes:
                changed_item_count += 1
                total_changes += len(changes)
                item_label = clean_item.get("title") or clean_item.get("id") or "Unknown Item"
                all_change_log.append(f"[{item_label}]: " + "; ".join(changes))

        stats = {
            "total_items": len(items),
            "modified_items": changed_item_count,
            "total_modifications": total_changes,
            "change_log": all_change_log,
        }
        return cleaned_items, stats
