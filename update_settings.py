import re

file_path = 'shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/presentation/CatalogLayoutViewModel.kt'

with open(file_path, 'r') as f:
    content = f.read()

keys = [
    'SETTING_ALL_COLUMNS',
    'SETTING_VISIBLE_COLUMNS',
    'SETTING_CARD_VISIBLE_COLUMNS',
    'SETTING_TABLE_COLUMN_ABBREVIATIONS',
    'SETTING_CARD_COLUMN_ABBREVIATIONS',
    'SETTING_CARD_TITLE_FIELDS',
    'SETTING_CARD_REPEATED_TITLE_COLUMNS',
    'SETTING_TABLE_TITLE_FIELDS',
    'SETTING_TABLE_REPEATED_TITLE_COLUMNS',
    'SETTING_CARD_SHOW_IMAGES'
]

# We want to replace settingsRepository?.getSetting(...) with databaseSettingsRepository?.getSetting(...)
# and settingsRepository?.upsertSetting(...) with databaseSettingsRepository?.upsertSetting(...)
# ONLY if the arguments contain one of our keys, or if it's the `reorderColumns` function where `settingKey` is passed which corresponds to these.

lines = content.split('\n')
for i, line in enumerate(lines):
    if any(k in line for k in keys):
        lines[i] = line.replace('settingsRepository?.', 'databaseSettingsRepository?.')
        
    # There are two reorder functions: reorderColumns (table) and reorderCardColumns (card)
    # They pass `settingKey = SETTING_VISIBLE_COLUMNS` to an internal method maybe? No, they use `SETTING_VISIBLE_COLUMNS` directly.
    # What about the generic `upsertSetting(getSettingKey(settingKey))` ?
    # Let's check `CatalogLayoutViewModel.kt` lines 480-520 where this happens.
    
with open(file_path, 'w') as f:
    f.write('\n'.join(lines))
