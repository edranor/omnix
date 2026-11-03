#!/usr/bin/env bash
#
# Omnix End-to-End Coin Catalog Migration & Sanitization Pipeline
# ===============================================================
#
# Usage:
#   ./tools/run_migration_pipeline.sh [raw_json_file] [output_json_file]
#
# Example:
#   ./tools/run_migration_pipeline.sh export/coins_coins.json export/clean_coins_coins.json
#

set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(dirname "$SCRIPT_DIR")"

# Detect if PHP is on host or in Docker
COINS_PROJECT="/home/robert/PhpstormProjects/coins"

INPUT_FILE="${1:-"$COINS_PROJECT/export/coins_coins.json"}"
CLEAN_OCF_FILE="${2:-"$COINS_PROJECT/export/coins_coins_cleaned.json"}"
OMNIX_ACTIVE_FILE="${3:-"$COINS_PROJECT/export/coinsonabudget_omnix_active.json"}"
BACKOFFICE_ORDERS_FILE="${4:-"$COINS_PROJECT/export/coinsonabudget_backoffice_orders.json"}"

if [ $# -eq 0 ] && docker ps 2>/dev/null | grep -q "coins_app"; then
    echo "--> [Step 1/3] Detected running 'coins_app' Docker container."
    echo "    Running Drupal PHP extraction inside Docker..."
    docker exec -i coins_app php scripts/export_drupal_to_omnix.php
fi

mkdir -p "$(dirname "$CLEAN_OCF_FILE")"
mkdir -p "$(dirname "$OMNIX_ACTIVE_FILE")"
mkdir -p "$(dirname "$BACKOFFICE_ORDERS_FILE")"

echo "=========================================================="
echo " Omnix Numismatic Migration & Sanitization Pipeline"
echo "=========================================================="
echo " Input File:             $INPUT_FILE"
echo " Sanitized OCF File:     $CLEAN_OCF_FILE"
echo " Omnix Desktop Active:   $OMNIX_ACTIVE_FILE"
echo " BackOffice Orders:      $BACKOFFICE_ORDERS_FILE"
echo "=========================================================="
echo ""

# Step 2: Run Python Sanitizer Engine
echo "--> [Step 2/3] Running Python Coin Sanitizer on raw data..."
python3 "$SCRIPT_DIR/clean_migration_json.py" \
  --input "$INPUT_FILE" \
  --output "$CLEAN_OCF_FILE"

echo ""
# Step 3: Run Dual-Stream Adapter (Omnix Desktop Active Stock + BackOffice Orders)
echo "--> [Step 3/3] Generating Omnix Desktop active stock & BackOffice order ledger..."
node "$SCRIPT_DIR/ocf_to_omnix.js" \
  --input "$CLEAN_OCF_FILE" \
  --output "$OMNIX_ACTIVE_FILE" \
  --backoffice-output "$BACKOFFICE_ORDERS_FILE" \
  --exclude-sold

echo ""
echo "=========================================================="
echo " Migration Pipeline Complete!"
echo "=========================================================="
echo " 1. Omnix Desktop Active Catalog & Stock: $OMNIX_ACTIVE_FILE"
echo " 2. Omnix BackOffice Order Ledger:        $BACKOFFICE_ORDERS_FILE"
echo ""
echo "Next Steps:"
echo "  1. To import active catalog and physical stock into Omnix Desktop:"
echo "     Open Omnix -> Settings -> Importers -> Import JSON -> Select $OMNIX_ACTIVE_FILE"
echo ""
echo "  2. To import sales ledger and customer CRM into Omnix BackOffice:"
echo "     Point Omnix BackOffice to $BACKOFFICE_ORDERS_FILE"
echo ""
echo "  3. To enrich with official Spink, KM#, and Numista metadata:"
echo "     python3 tools/enrich_catalog.py --db ~/Documents/Omnix/Data/Databases/coins.db --offline-only"
echo "=========================================================="
