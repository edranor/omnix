sed -i '/ImageBackgroundDropdown(/,+4d' /home/robert/IdeaProjects/omnix/shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/DetailLayoutSettingsPanel.kt
sed -i '/Row(/i \
                    ImageBackgroundDropdown(\
                        currentValue = detailSettings.imageBackground,\
                        onValueChange = { onUpdateDetailSettings(detailSettings.copy(imageBackground = it)) }\
                    )\
' /home/robert/IdeaProjects/omnix/shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/DetailLayoutSettingsPanel.kt
