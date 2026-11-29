#!/usr/bin/env bash
#
# Omnix End-to-End Coin Catalog Migration & Sanitization Pipeline
# ===============================================================
#
# Usage:
#   COINS_PROJECT=/path/to/drupal-project ./tools/run_migration_pipeline.sh
#   ./tools/run_migration_pipeline.sh <input.json> [output.json] [omnix_active.json] [backoffice_orders.json]
#
# Default (0 args):
#   1. Runs Drupal extraction inside 'coins_app' (emits 5 OCF JSONs + export/archive/)
#   2. Sanitizes coins_coins.json, coins_banknotes.json, coins_stamps.json, and
#      coins_medals_tokens.json atomically in-place.
#

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

COINS_PROJECT="${COINS_PROJECT:-$(cd "$SCRIPT_DIR/../.." && pwd)/coins}"
EXPORT_DIR="$COINS_PROJECT/export"

if [ $# -eq 0 ]; then
    if [ "$(docker inspect -f '{{.State.Running}}' coins_app 2>/dev/null || true)" = "true" ]; then
        echo "--> [Step 1/2] Detected running 'coins_app' Docker container."
        echo "    Running Drupal PHP extraction inside Docker..."
        docker exec -i coins_app php scripts/export_drupal_to_omnix.php
    else
        echo "--> [Step 1/2] 'coins_app' container not running; sanitizing existing OCF files in $EXPORT_DIR."
    fi

    echo ""
    echo "=========================================================="
    echo " Omnix Numismatic Migration & Sanitization Pipeline"
    echo "=========================================================="
    echo " Export Directory: $EXPORT_DIR"
    echo " Archive Folder:   $EXPORT_DIR/archive"
    echo "=========================================================="
    echo ""

    echo "--> [Step 2/2] Sanitizing category OCF JSON files atomically in-place..."
    for cat_name in coins_coins coins_banknotes coins_stamps coins_medals_tokens; do
        CAT_FILE="$EXPORT_DIR/${cat_name}.json"
        if [ -f "$CAT_FILE" ]; then
            echo "    Sanitizing in-place: $CAT_FILE"
            python3 "$SCRIPT_DIR/clean_migration_json.py" \
              --in-place \
              --input "$CAT_FILE"
        fi
    done

    echo ""
    echo "=========================================================="
    echo " Migration Pipeline Complete! (omnix_common_v1)"
    echo "=========================================================="
    echo " 5 OCF JSONs:"
    echo "   - $EXPORT_DIR/coins_coins.json"
    echo "   - $EXPORT_DIR/coins_banknotes.json"
    echo "   - $EXPORT_DIR/coins_stamps.json"
    echo "   - $EXPORT_DIR/coins_medals_tokens.json"
    echo "   - $EXPORT_DIR/coinsonabudget_backoffice_orders.json"
    echo " Offline Archive & Reports:"
    echo "   - $EXPORT_DIR/archive/"
    echo ""
    echo "Next Steps:"
    echo "  1. Import catalog & inventory into Omnix Desktop (toggle 'Include sold inventory items' as desired):"
    echo "     Open Omnix -> Settings -> Importers -> Import JSON -> Select the 4 coins_*.json files"
    echo ""
    echo "  2. Import customers, addresses, orders & CMS pages into Omnix BackOffice (& Storefront):"
    echo "     Open Omnix BackOffice -> Settings -> External & Legacy Data Import (OCF) -> Select $EXPORT_DIR/coinsonabudget_backoffice_orders.json"
    echo ""
    echo "  3. To enrich with official Spink, KM#, and Numista metadata:"
    echo "     python3 tools/enrich_catalog.py --db ~/Documents/Omnix/Data/Databases/coins.db --offline-only"
    echo "=========================================================="
else
    INPUT_FILE="$1"
    OUTPUT_FILE="${2:-"$1"}"
    OMNIX_ACTIVE_FILE="${3:-}"
    BACKOFFICE_ORDERS_FILE="${4:-}"

    mkdir -p "$(dirname "$OUTPUT_FILE")"

    echo "=========================================================="
    echo " Omnix Numismatic Migration & Sanitization Pipeline"
    echo "=========================================================="
    echo " Input File:  $INPUT_FILE"
    echo " Output File: $OUTPUT_FILE"
    if [ -n "$OMNIX_ACTIVE_FILE" ]; then
        echo " Omnix Native: $OMNIX_ACTIVE_FILE"
    fi
    if [ -n "$BACKOFFICE_ORDERS_FILE" ]; then
        echo " BackOffice:   $BACKOFFICE_ORDERS_FILE"
    fi
    echo "=========================================================="
    echo ""

    echo "--> Sanitizing OCF JSON..."
    if [ "$OUTPUT_FILE" = "$INPUT_FILE" ]; then
        python3 "$SCRIPT_DIR/clean_migration_json.py" \
          --in-place \
          --input "$INPUT_FILE"
    else
        python3 "$SCRIPT_DIR/clean_migration_json.py" \
          --input "$INPUT_FILE" \
          --output "$OUTPUT_FILE"
    fi

    if [ -n "$OMNIX_ACTIVE_FILE" ]; then
        mkdir -p "$(dirname "$OMNIX_ACTIVE_FILE")"
        echo ""
        echo "--> Converting sanitized OCF to Omnix Native JSON..."
        if [ -n "$BACKOFFICE_ORDERS_FILE" ]; then
            mkdir -p "$(dirname "$BACKOFFICE_ORDERS_FILE")"
            node "$SCRIPT_DIR/ocf_to_omnix.js" \
              --input "$OUTPUT_FILE" \
              --output "$OMNIX_ACTIVE_FILE" \
              --backoffice-output "$BACKOFFICE_ORDERS_FILE" \
              --exclude-sold
        else
            node "$SCRIPT_DIR/ocf_to_omnix.js" \
              --input "$OUTPUT_FILE" \
              --output "$OMNIX_ACTIVE_FILE" \
              --exclude-sold
        fi
    fi

    echo ""
    echo "=========================================================="
    echo " Custom OCF Sanitization Complete!"
    echo " Output: $OUTPUT_FILE"
    echo "=========================================================="
fi
