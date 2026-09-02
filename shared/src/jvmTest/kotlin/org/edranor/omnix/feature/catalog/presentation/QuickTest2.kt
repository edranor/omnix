package org.edranor.omnix.feature.catalog.presentation

import org.edranor.omnix.ui.components.table.TableColumn
import org.junit.Test
import kotlin.test.assertTrue
import java.io.File

class QuickTest2 {
    @Test
    fun debugColumns() {
        val out = File("debug_cols2.txt")
        val col = TableColumn.availableStaticColumns.first() as TableColumn.CoreDetail
        val copied = col.copy(w = 2.0f)
        out.writeText("Copied CoreDetail: id=${copied.id}, internalName=${copied.internalName}, coreMapping=${copied.coreMapping}\n")
        assertTrue(true)
    }
}
