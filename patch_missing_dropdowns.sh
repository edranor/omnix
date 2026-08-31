sed -i '/Text("Title Fields (top N):/i \
                            ImageBackgroundDropdown(\
                                currentValue = state.tableImageBackground,\
                                onValueChange = events.onTableImageBackgroundChange\
                            )\
                            Spacer(modifier = Modifier.height(Dimens.paddingSmall))\
' /home/robert/IdeaProjects/omnix/shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ColumnSettingsPanel.kt

sed -i '/Text("Primary Caption"/i \
                            ImageBackgroundDropdown(\
                                currentValue = state.galleryImageBackground,\
                                onValueChange = events.onGalleryImageBackgroundChange\
                            )\
                            Spacer(modifier = Modifier.height(Dimens.paddingSmall))\
' /home/robert/IdeaProjects/omnix/shared/src/commonMain/kotlin/org/edranor/omnix/feature/catalog/ui/ColumnSettingsPanel.kt
