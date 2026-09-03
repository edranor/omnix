val allKeys = setOf("ColnectGroupId", "Color", "Description", "Fold", "Height", "Link", "Location", "NapkinType", "Quality", "Shape", "Size", "Source", "Themes", "Use", "Width")
val existingKeys = setOf("catalog ref", "country", "data source", "data source code", "description", "height", "images", "issue date", "issue year", "publisher", "source", "source id", "title", "width")

val orphans = allKeys.filter { it.lowercase() !in existingKeys }.sorted()
println("Orphans: \$orphans")
