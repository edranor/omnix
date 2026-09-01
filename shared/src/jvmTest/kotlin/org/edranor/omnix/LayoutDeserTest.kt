package org.edranor.omnix

import org.edranor.omnix.ui.components.table.LayoutNode
import kotlin.test.Test

class LayoutDeserTest {
    @Test
    fun testDeser() {
        val jsonStr =
            """
            [
                {"type":"section","id":"sec_{catalog_ref}{title}","name":"{catalog_ref} {title}"},
                {"type":"field","id":"dyn_Country"}
            ]
            """.trimIndent()
        val list = kotlinx.serialization.json.Json.decodeFromString<List<LayoutNode>>(jsonStr)
        println(list)
    }
}
