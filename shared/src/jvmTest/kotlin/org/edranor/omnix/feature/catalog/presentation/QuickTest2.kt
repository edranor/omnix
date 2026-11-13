package org.edranor.omnix.feature.catalog.presentation

import org.edranor.omnix.ui.components.table.TableColumn
import org.junit.Test
import java.io.File
import kotlin.test.assertTrue

class QuickTest2 {
    @Test
    fun debugColumns() {
        val out = File.createTempFile("debug_cols2", ".txt")
        try {
            val col = TableColumn.availableStaticColumns.first() as TableColumn.CoreDetail
            val copied = col.copy(w = 2.0f)
            out.writeText("Copied CoreDetail: id=${copied.id}, internalName=${copied.internalName}, coreMapping=${copied.coreMapping}\n")
            assertTrue(true)
        } finally {
            out.delete()
        }
    }
}
