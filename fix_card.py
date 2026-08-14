import re

with open("shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/ui/ReferenceItemCard.kt", "r") as f:
    code = f.read()

# Replace function signature
code = code.replace(
    "fun ReferenceItemCard(\n    item: ReferenceItemModel,",
    "fun <T : org.edranor.timbrix.feature.catalog.domain.TableRowData> ReferenceItemCard(\n    item: T,"
)

# Replace item. property accesses in title extracting
code = code.replace("item.title", "item.referenceItem?.title")
code = code.replace("item.displayCountry", "item.referenceItem?.displayCountry")
code = code.replace("item.sourceRef", "item.referenceItem?.sourceRef")
code = code.replace("item.catalogCode", "item.referenceItem?.catalogCode")
code = code.replace("item.issueDate", "item.referenceItem?.issueDate")
code = code.replace("item.issueYear", "item.referenceItem?.issueYear")
code = code.replace("item.displayFaceValue", "item.referenceItem?.displayFaceValue")
code = code.replace("item.displayDenominationName", "item.referenceItem?.displayDenominationName")
code = code.replace("item.details[column.jsonKey]", "item.referenceItem?.details?.get(column.jsonKey)")
code = code.replace("item.details[it]", "item.referenceItem?.details?.get(it)")

# In the CatalogItemImage call
code = code.replace("item = item,\n                            onImageDropped", "item = item.referenceItem!!,\n                            onImageDropped")

# In the body columns loop
code = code.replace("value = item.referenceItem?.title", "value = item.referenceItem?.title ?: \"-\"")
# Fix displayCountry
code = code.replace("item.referenceItem?.displayCountry?.let { country ->", "item.referenceItem?.displayCountry?.let { country ->")
code = code.replace("item.sourceCode", "item.referenceItem?.sourceCode")
code = code.replace("item.sourceFullName", "item.referenceItem?.sourceFullName")
code = code.replace("item.categoryId", "item.referenceItem?.categoryId")
code = code.replace("item.sourceId", "item.referenceItem?.sourceId")
code = code.replace("item.defaultCatalogFullName", "item.referenceItem?.defaultCatalogFullName")
code = code.replace("item.defaultCatalogName", "item.referenceItem?.defaultCatalogName")
code = code.replace("item.majorVariantRootSourceRef", "item.referenceItem?.majorVariantRootSourceRef")
code = code.replace("item.minorVariantRootSourceRef", "item.referenceItem?.minorVariantRootSourceRef")
code = code.replace("item.overprintRootSourceRef", "item.referenceItem?.overprintRootSourceRef")
code = code.replace("item.allCatalogs", "item.referenceItem?.allCatalogs ?: emptyList()")
code = code.replace("item.faceValue", "item.referenceItem?.faceValue")

# ContextMenu and VariantBadges
code = code.replace("item = item,\n                        variantCache", "item = item.referenceItem!!,\n                        variantCache")
code = code.replace("item = item,\n                    onImageDropped", "item = item.referenceItem!!,\n                    onImageDropped")

with open("shared/src/commonMain/kotlin/org/edranor/timbrix/feature/catalog/ui/ReferenceItemCard.kt", "w") as f:
    f.write(code)

