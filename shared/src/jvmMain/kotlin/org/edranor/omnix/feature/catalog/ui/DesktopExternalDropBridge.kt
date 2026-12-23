/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.edranor.omnix.feature.catalog.ui

import androidx.compose.ui.geometry.Rect
import java.awt.Component
import java.awt.Container
import java.awt.Window
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.Transferable
import java.awt.dnd.DnDConstants
import java.awt.dnd.DropTarget
import java.awt.dnd.DropTargetDragEvent
import java.awt.dnd.DropTargetDropEvent
import java.awt.dnd.DropTargetEvent
import java.io.File
import java.net.URI
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicLong
import javax.swing.SwingUtilities

/**
 * Bridges AWT [DropTarget] file-drop events from the desktop host window directly to active
 * Compose drop targets (including targets inside modal `Dialog(...)` popup layers, which do not
 * receive `Modifier.dragAndDropTarget` events on Compose Multiplatform Desktop).
 */
object DesktopExternalDropBridge {
    internal data class RegisteredDropZone(
        val id: Long,
        val boundsInWindowDp: () -> Rect?,
        val onDragStateChanged: (Boolean) -> Unit,
        val onDropFiles: (List<File>) -> Unit,
        val isModalBarrier: Boolean = false,
    )

    private val nextId = AtomicLong(1L)
    private val zones = CopyOnWriteArrayList<RegisteredDropZone>()

    @Volatile
    private var hoveredZoneId: Long? = null

    private val uriListFlavor: DataFlavor? =
        runCatching { DataFlavor("text/uri-list;class=java.lang.String") }.getOrNull()

    /**
     * Registers a drop zone and ensures the AWT drop bridge is installed on active windows.
     *
     * @return The unique registration ID to pass to [unregister].
     */
    internal fun register(
        boundsInWindowDp: () -> Rect?,
        onDragStateChanged: (Boolean) -> Unit,
        onDropFiles: (List<File>) -> Unit,
    ): Long {
        val id = nextId.getAndIncrement()
        zones.add(
            RegisteredDropZone(
                id = id,
                boundsInWindowDp = boundsInWindowDp,
                onDragStateChanged = onDragStateChanged,
                onDropFiles = onDropFiles,
            ),
        )
        ensureInstalledOnShowingWindows()
        return id
    }

    /** Registers a modal barrier so drops cannot leak to targets registered beneath a dialog. */
    internal fun registerModalBarrier(): Long {
        val id = nextId.getAndIncrement()
        zones.add(
            RegisteredDropZone(
                id = id,
                boundsInWindowDp = { null },
                onDragStateChanged = {},
                onDropFiles = {},
                isModalBarrier = true,
            ),
        )
        ensureInstalledOnShowingWindows()
        return id
    }

    /** Unregisters a previously registered drop zone and clears its hover state if active. */
    internal fun unregister(id: Long) {
        val removed = zones.firstOrNull { it.id == id }
        zones.removeIf { it.id == id }
        if (hoveredZoneId == id) {
            hoveredZoneId = null
            removed?.onDragStateChanged?.invoke(false)
        }
    }

    /** Clears all registered drop zones (intended for unit tests). */
    internal fun clearForTests() {
        zones.clear()
        hoveredZoneId = null
    }

    /**
     * Returns the topmost (most recently registered) drop zone whose bounds contain `(xDp, yDp)`,
     * or `null` if none match.
     */
    internal fun findTargetAt(
        xDp: Float,
        yDp: Float,
    ): RegisteredDropZone? {
        val snapshot = zones.toList()
        for (i in snapshot.indices.reversed()) {
            val zone = snapshot[i]
            if (zone.isModalBarrier) {
                return null
            }
            val rect = zone.boundsInWindowDp() ?: continue
            val hasArea = rect.width > 0f && rect.height > 0f
            val containsPoint = xDp in rect.left..rect.right && yDp in rect.top..rect.bottom
            if (hasArea && containsPoint) {
                return zone
            }
        }
        return null
    }

    /**
     * Installs the bridging [DropTarget] on the given AWT [window] (wrapping the SkiaLayer's
     * existing [DropTarget] when present, or attaching to the content pane to avoid frame insets).
     */
    fun installOnWindow(window: Window) {
        val install = {
            val existingTargets = mutableListOf<Component>()
            collectComponentsWithDropTarget(window, existingTargets)
            if (existingTargets.isNotEmpty()) {
                existingTargets.forEach { comp ->
                    wrapDropTargetIfNeeded(comp)
                }
            } else {
                val targetComponent = (window as? javax.swing.JFrame)?.contentPane ?: window
                wrapDropTargetIfNeeded(targetComponent)
            }
        }
        if (SwingUtilities.isEventDispatchThread()) {
            install()
        } else {
            SwingUtilities.invokeLater(install)
        }
    }

    private fun ensureInstalledOnShowingWindows() {
        val task = {
            Window.getWindows()
                .filter { it.isShowing }
                .forEach { installOnWindow(it) }
        }
        if (SwingUtilities.isEventDispatchThread()) {
            task()
        } else {
            SwingUtilities.invokeLater(task)
        }
    }

    private fun collectComponentsWithDropTarget(
        component: Component,
        result: MutableList<Component>,
    ) {
        if (component.dropTarget != null) {
            result.add(component)
        }
        if (component is Container) {
            for (child in component.components) {
                collectComponentsWithDropTarget(child, result)
            }
        }
    }

    private fun wrapDropTargetIfNeeded(component: Component) {
        val current = component.dropTarget
        if (current is BridgingDropTarget) return
        component.dropTarget = BridgingDropTarget(delegate = current)
    }

    internal fun supportsFileDrop(transferable: Transferable): Boolean {
        if (transferable.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) return true
        val uriFlavor = uriListFlavor ?: return false
        return transferable.isDataFlavorSupported(uriFlavor)
    }

    internal fun extractDroppedFiles(transferable: Transferable): List<File> {
        if (transferable.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
            val raw = runCatching { transferable.getTransferData(DataFlavor.javaFileListFlavor) }.getOrNull()
            if (raw is List<*>) {
                val files = raw.filterIsInstance<File>()
                if (files.isNotEmpty()) return files
            }
        }
        val uriFlavor = uriListFlavor
        if (uriFlavor != null && transferable.isDataFlavorSupported(uriFlavor)) {
            val uriText = runCatching { transferable.getTransferData(uriFlavor) as? String }.getOrNull()
            if (!uriText.isNullOrBlank()) {
                return parseUriList(uriText)
            }
        }
        return emptyList()
    }

    internal fun parseUriList(uriListText: String): List<File> =
        uriListText
            .lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .mapNotNull { line ->
                runCatching {
                    if (line.startsWith("file:")) {
                        File(URI(line))
                    } else {
                        File(line)
                    }
                }.getOrNull()
            }.toList()

    private fun updateHoveredZone(target: RegisteredDropZone?) {
        val newId = target?.id
        val prevId = hoveredZoneId
        if (newId == prevId) return
        hoveredZoneId = newId
        if (prevId != null) {
            zones.firstOrNull { it.id == prevId }?.onDragStateChanged?.invoke(false)
        }
        target?.onDragStateChanged?.invoke(true)
    }

    private class BridgingDropTarget(
        private val delegate: DropTarget?,
    ) : DropTarget() {
        private var delegateEntered: Boolean = false

        override fun dragEnter(dtde: DropTargetDragEvent) {
            handleDrag(dtde)
        }

        override fun dragOver(dtde: DropTargetDragEvent) {
            handleDrag(dtde)
        }

        override fun dropActionChanged(dtde: DropTargetDragEvent) {
            val target = findTargetAt(dtde.location.x.toFloat(), dtde.location.y.toFloat())
            if (target != null && supportsFileDrop(dtde.transferable)) {
                dtde.acceptDrag(DnDConstants.ACTION_COPY)
                return
            }
            if (delegateEntered) {
                delegate?.dropActionChanged(dtde)
            }
        }

        override fun dragExit(dte: DropTargetEvent) {
            updateHoveredZone(null)
            if (delegateEntered) {
                delegateEntered = false
                delegate?.dragExit(dte)
            }
        }

        override fun drop(dtde: DropTargetDropEvent) {
            val target = findTargetAt(dtde.location.x.toFloat(), dtde.location.y.toFloat())
            if (target != null && supportsFileDrop(dtde.transferable)) {
                updateHoveredZone(null)
                if (delegateEntered) {
                    delegateEntered = false
                    delegate?.dragExit(dtde)
                }
                dtde.acceptDrop(DnDConstants.ACTION_COPY)
                val files = extractDroppedFiles(dtde.transferable)
                if (files.isNotEmpty()) {
                    target.onDropFiles(files)
                    dtde.dropComplete(true)
                } else {
                    dtde.dropComplete(false)
                }
                return
            }
            updateHoveredZone(null)
            delegateEntered = false
            delegate?.drop(dtde) ?: dtde.rejectDrop()
        }

        private fun handleDrag(dtde: DropTargetDragEvent) {
            val target = findTargetAt(dtde.location.x.toFloat(), dtde.location.y.toFloat())
            if (target != null && supportsFileDrop(dtde.transferable)) {
                if (delegateEntered) {
                    delegateEntered = false
                    delegate?.dragExit(dtde)
                }
                updateHoveredZone(target)
                dtde.acceptDrag(DnDConstants.ACTION_COPY)
                return
            }
            updateHoveredZone(null)
            if (delegate != null) {
                if (!delegateEntered) {
                    delegateEntered = true
                    delegate.dragEnter(dtde)
                } else {
                    delegate.dragOver(dtde)
                }
            } else {
                dtde.rejectDrag()
            }
        }
    }
}
