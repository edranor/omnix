package org.edranor.omnix.feature.catalog.presentation

import org.edranor.omnix.ui.components.table.TableColumn
import org.junit.Test
import java.io.File
import kotlin.test.assertTrue

class QuickTest {
    @Test
    fun debugColumns() {
        val out = File.createTempFile("debug_cols", ".txt")
        try {
            out.writeText("")
            val cols = TableColumn.availableStaticColumns
            cols.forEach { col ->
                if (col is TableColumn.CoreDetail) {
                    out.appendText("CoreDetail: id=${col.id}, internalName=${col.internalName}, coreMapping=${col.coreMapping}\n")
                } else {
                    out.appendText("Not CoreDetail: id=${col.id}, internalName=${col.internalName}\n")
                }
            }
            assertTrue(true)
        } finally {
            out.delete()
        }
    }
}
