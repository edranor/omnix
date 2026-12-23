package org.edranor.omnix.feature.catalog.ui

import androidx.compose.ui.geometry.Rect
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.io.File

class DesktopExternalDropBridgeTest {
    @Before
    fun setUp() {
        DesktopExternalDropBridge.clearForTests()
    }

    @After
    fun tearDown() {
        DesktopExternalDropBridge.clearForTests()
    }

    @Test
    fun findTargetAtMatchesBoundsAndPrefersTopmostRegisteredZone() {
        val bgId =
            DesktopExternalDropBridge.register(
                boundsInWindowDp = { Rect(0f, 0f, 400f, 400f) },
                onDragStateChanged = {},
                onDropFiles = {},
            )
        val fgId =
            DesktopExternalDropBridge.register(
                boundsInWindowDp = { Rect(100f, 100f, 300f, 300f) },
                onDragStateChanged = {},
                onDropFiles = {},
            )

        assertEquals(fgId, DesktopExternalDropBridge.findTargetAt(200f, 200f)?.id)
        assertEquals(bgId, DesktopExternalDropBridge.findTargetAt(50f, 50f)?.id)
        assertNull(DesktopExternalDropBridge.findTargetAt(450f, 450f))
    }

    @Test
    fun modalBarrierBlocksUnderlyingZonesWhileAllowingZonesInsideDialog() {
        DesktopExternalDropBridge.register(
            boundsInWindowDp = { Rect(0f, 0f, 800f, 800f) },
            onDragStateChanged = {},
            onDropFiles = {},
        )
        val barrierId = DesktopExternalDropBridge.registerModalBarrier()
        val dialogZoneId =
            DesktopExternalDropBridge.register(
                boundsInWindowDp = { Rect(200f, 200f, 500f, 500f) },
                onDragStateChanged = {},
                onDropFiles = {},
            )

        // Inside the dialog's drop zone -> hits dialogZoneId
        assertEquals(dialogZoneId, DesktopExternalDropBridge.findTargetAt(350f, 350f)?.id)

        // Outside the dialog's drop zone (even though background card covers 0..800) -> blocked by modal barrier
        assertNull(DesktopExternalDropBridge.findTargetAt(50f, 50f))

        // Once dialog and barrier close, background zone is active again
        DesktopExternalDropBridge.unregister(dialogZoneId)
        DesktopExternalDropBridge.unregister(barrierId)
        assertTrue(DesktopExternalDropBridge.findTargetAt(50f, 50f) != null)
    }

    @Test
    fun parseUriListHandlesEncodedSpacesCommentsAndCrlf() {
        val uriList = "# comment line\r\nfile:///tmp/my%20stamp%201.jpg\r\n\r\nfile:///tmp/stamp2.png\n"
        val files = DesktopExternalDropBridge.parseUriList(uriList)
        assertEquals(2, files.size)
        assertEquals("/tmp/my stamp 1.jpg", files[0].path)
        assertEquals("/tmp/stamp2.png", files[1].path)
    }

    @Test
    fun extractDroppedFilesSupportsJavaFileListAndUriListTransferables() {
        val fileListTransferable =
            object : Transferable {
                override fun getTransferDataFlavors(): Array<DataFlavor> = arrayOf(DataFlavor.javaFileListFlavor)

                override fun isDataFlavorSupported(flavor: DataFlavor): Boolean = flavor == DataFlavor.javaFileListFlavor

                override fun getTransferData(flavor: DataFlavor): Any = listOf(File("/tmp/a.jpg"))
            }
        assertTrue(DesktopExternalDropBridge.supportsFileDrop(fileListTransferable))
        assertEquals(listOf(File("/tmp/a.jpg")), DesktopExternalDropBridge.extractDroppedFiles(fileListTransferable))

        val uriFlavor = DataFlavor("text/uri-list;class=java.lang.String")
        val uriTransferable =
            object : Transferable {
                override fun getTransferDataFlavors(): Array<DataFlavor> = arrayOf(uriFlavor)

                override fun isDataFlavorSupported(flavor: DataFlavor): Boolean = flavor.mimeType.startsWith("text/uri-list")

                override fun getTransferData(flavor: DataFlavor): Any = "file:///tmp/b%20copy.png\r\n"
            }
        assertTrue(DesktopExternalDropBridge.supportsFileDrop(uriTransferable))
        assertEquals(listOf(File("/tmp/b copy.png")), DesktopExternalDropBridge.extractDroppedFiles(uriTransferable))

        val plainTextTransferable =
            object : Transferable {
                override fun getTransferDataFlavors(): Array<DataFlavor> = arrayOf(DataFlavor.stringFlavor)

                override fun isDataFlavorSupported(flavor: DataFlavor): Boolean = flavor == DataFlavor.stringFlavor

                override fun getTransferData(flavor: DataFlavor): Any = "hello"
            }
        assertFalse(DesktopExternalDropBridge.supportsFileDrop(plainTextTransferable))
    }
}
