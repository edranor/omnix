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

package org.edranor.omnix.core.utils

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSSearchPathForDirectoriesInDomains
import platform.Foundation.NSString
import platform.Foundation.NSTemporaryDirectory
import platform.Foundation.NSURL
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.Foundation.stringWithContentsOfFile
import platform.Foundation.writeToFile
import platform.QuickLook.QLPreviewController
import platform.QuickLook.QLPreviewControllerDataSourceProtocol
import platform.QuickLook.QLPreviewItemProtocol
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.UIKit.UIBarButtonItem
import platform.UIKit.UIBarButtonSystemItem
import platform.UIKit.UIColor
import platform.UIKit.UIDevice
import platform.UIKit.UINavigationController
import platform.UIKit.UIUserInterfaceIdiomPad
import platform.UIKit.UIViewAutoresizingFlexibleHeight
import platform.UIKit.UIViewAutoresizingFlexibleWidth
import platform.UIKit.UIViewController
import platform.UIKit.UIWindow
import platform.UIKit.navigationItem
import platform.UIKit.popoverPresentationController
import platform.WebKit.WKWebView
import platform.WebKit.WKWebViewConfiguration
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

@OptIn(ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)
actual class ExternalToolsLauncher {
    actual fun listJsonFiles(directoryPath: String): List<String> {
        val items = NSFileManager.defaultManager.contentsOfDirectoryAtPath(directoryPath, error = null) ?: return emptyList()
        return items.mapNotNull { it as? String }.filter { it.endsWith(".json", ignoreCase = true) }
    }

    actual fun listTemplates(directoryPath: String): List<String> {
        val items = NSFileManager.defaultManager.contentsOfDirectoryAtPath(directoryPath, error = null) ?: return emptyList()
        return items.mapNotNull { it as? String }.filter { it.endsWith(".jinja", ignoreCase = true) || it.endsWith(".j2", ignoreCase = true) }
    }

    /** Creates a template file in the specified directory. */
    actual fun createTemplate(
        directoryPath: String,
        filename: String,
        content: String?,
    ): Boolean {
        return writeTextFile(directoryPath, filename, content ?: "")
    }

    /** Resets the default template in the specified directory to the factory default. */
    actual fun resetDefaultTemplate(directoryPath: String): Boolean = false

    /** Ensures that default.jinja exists in the specified directory. */
    actual fun ensureDefaultTemplateExists(directoryPath: String): Boolean = false

    actual fun createDefaultTemplate(
        directoryPath: String,
        filename: String,
    ): Boolean = false

    actual fun deleteFile(
        directoryPath: String,
        filename: String,
    ): Boolean {
        val fileManager = NSFileManager.defaultManager
        val fullPath = "$directoryPath/$filename"
        return if (fileManager.fileExistsAtPath(fullPath)) {
            fileManager.removeItemAtPath(fullPath, error = null)
        } else {
            false
        }
    }

    actual fun readTextFile(
        directoryPath: String,
        filename: String,
    ): String? {
        val fullPath = "$directoryPath/$filename"
        val fileManager = NSFileManager.defaultManager
        if (!fileManager.fileExistsAtPath(fullPath)) return null
        return NSString.stringWithContentsOfFile(
            path = fullPath,
            encoding = NSUTF8StringEncoding,
            error = null,
        )
    }

    actual fun writeTextFile(
        directoryPath: String,
        filename: String,
        content: String,
    ): Boolean {
        val fileManager = NSFileManager.defaultManager
        if (!fileManager.fileExistsAtPath(directoryPath)) {
            fileManager.createDirectoryAtPath(directoryPath, withIntermediateDirectories = true, attributes = null, error = null)
        }
        val fullPath = "$directoryPath/$filename"
        return NSString.create(string = content).writeToFile(
            path = fullPath,
            atomically = true,
            encoding = NSUTF8StringEncoding,
            error = null,
        )
    }

    /**
     * Checks if a file exists in the specified directory on iOS.
     *
     * @param directoryPath Target directory.
     * @param filename Target file name.
     * @return true if the file exists, false otherwise.
     */
    actual fun fileExists(
        directoryPath: String,
        filename: String,
    ): Boolean = NSFileManager.defaultManager.fileExistsAtPath("$directoryPath/$filename")

    /**
     * Writes binary content to a file on iOS.
     *
     * @param directoryPath Target directory.
     * @param filename Target file name.
     * @param content Binary byte array content.
     * @return true if successful, false otherwise.
     */
    actual fun writeBinaryFile(
        directoryPath: String,
        filename: String,
        content: ByteArray,
    ): Boolean {
        val fileManager = NSFileManager.defaultManager
        if (!fileManager.fileExistsAtPath(directoryPath)) {
            fileManager.createDirectoryAtPath(directoryPath, withIntermediateDirectories = true, attributes = null, error = null)
        }
        val fullPath = "$directoryPath/$filename"
        if (content.isEmpty()) {
            return fileManager.createFileAtPath(fullPath, contents = NSData(), attributes = null)
        }
        return content.usePinned { pinned ->
            val nsData = NSData.create(bytes = pinned.addressOf(0), length = content.size.toULong())
            nsData.writeToFile(fullPath, atomically = true)
        }
    }

    /**
     * Copies a file to a target directory on iOS.
     *
     * @param sourcePath Path to the source file.
     * @param targetDirectory Directory to copy the file into.
     * @param targetFilename Destination file name.
     * @return true if successful, false otherwise.
     */
    actual fun copyFile(
        sourcePath: String,
        targetDirectory: String,
        targetFilename: String,
    ): Boolean {
        val fileManager = NSFileManager.defaultManager
        if (!fileManager.fileExistsAtPath(sourcePath)) return false
        if (!fileManager.fileExistsAtPath(targetDirectory)) {
            fileManager.createDirectoryAtPath(targetDirectory, withIntermediateDirectories = true, attributes = null, error = null)
        }
        val destPath = "$targetDirectory/$targetFilename"
        if (fileManager.fileExistsAtPath(destPath)) {
            fileManager.removeItemAtPath(destPath, error = null)
        }
        return fileManager.copyItemAtPath(sourcePath, toPath = destPath, error = null)
    }

    private fun getTopViewController(): UIViewController? {
        val keyWindow =
            UIApplication.sharedApplication.windows
                .mapNotNull { it as? UIWindow }
                .firstOrNull { it.isKeyWindow() }
                ?: UIApplication.sharedApplication.keyWindow
        var topVc: UIViewController? = keyWindow?.rootViewController
        while (topVc?.presentedViewController != null) {
            topVc = topVc.presentedViewController
        }
        return topVc
    }

    private fun openLocalDocument(filePath: String): Boolean {
        val fileManager = NSFileManager.defaultManager
        if (!fileManager.fileExistsAtPath(filePath)) {
            return false
        }
        val fileUrl = NSURL.fileURLWithPath(filePath)
        val fileName = fileUrl.lastPathComponent ?: "Document"

        dispatch_async(dispatch_get_main_queue()) {
            val topVc = getTopViewController() ?: return@dispatch_async

            if (filePath.endsWith(".pdf", ignoreCase = true)) {
                val item = ReportPreviewItem(fileUrl, fileName)
                val previewVc = ReportPreviewController(item)
                previewVc.modalPresentationStyle = platform.UIKit.UIModalPresentationFullScreen
                topVc.presentViewController(previewVc, animated = true, completion = null)
            } else if (filePath.endsWith(".html", ignoreCase = true) || filePath.endsWith(".htm", ignoreCase = true)) {
                val browserVc = InAppBrowserViewController(fileUrl, fileName)
                val nav = UINavigationController(rootViewController = browserVc)
                nav.modalPresentationStyle = platform.UIKit.UIModalPresentationFullScreen
                topVc.presentViewController(nav, animated = true, completion = null)
            } else {
                val item = ReportPreviewItem(fileUrl, fileName)
                val previewVc = ReportPreviewController(item)
                previewVc.modalPresentationStyle = platform.UIKit.UIModalPresentationFullScreen
                topVc.presentViewController(previewVc, animated = true, completion = null)
            }
        }
        return true
    }

    actual fun launchTextEditor(
        editorPath: String,
        filePath: String,
    ): Boolean {
        val fileManager = NSFileManager.defaultManager
        if (!fileManager.fileExistsAtPath(filePath)) {
            return false
        }
        dispatch_async(dispatch_get_main_queue()) {
            val topVc = getTopViewController() ?: return@dispatch_async
            val url = NSURL.fileURLWithPath(filePath)
            val activityVc =
                UIActivityViewController(
                    activityItems = listOf(url),
                    applicationActivities = null,
                )
            if (UIDevice.currentDevice.userInterfaceIdiom == UIUserInterfaceIdiomPad) {
                activityVc.popoverPresentationController?.sourceView = topVc.view
                activityVc.popoverPresentationController?.sourceRect = topVc.view.bounds
                activityVc.popoverPresentationController?.permittedArrowDirections = 0u
            }
            topVc.presentViewController(activityVc, animated = true, completion = null)
        }
        return true
    }

    actual fun launchUrl(url: String): Boolean {
        if (url.startsWith("file://")) {
            val path = url.removePrefix("file://")
            val fileManager = NSFileManager.defaultManager
            if (fileManager.fileExistsAtPath(path)) {
                return openLocalDocument(path)
            }
        }
        val nsUrl = NSURL.URLWithString(url) ?: return false
        val app = UIApplication.sharedApplication
        if (app.canOpenURL(nsUrl)) {
            dispatch_async(dispatch_get_main_queue()) {
                app.openURL(nsUrl)
            }
            return true
        }
        return false
    }

    actual fun getLayoutsDir(): String {
        return ""
    }

    /** Gets the directory for reference data profiles and blueprints. */
    actual fun getReferenceDataDir(): String {
        return ""
    }

    /** Gets the directory for importing data files. */
    actual fun getImportDir(): String {
        return ""
    }

    /** Gets the directory for exporting data files. */
    actual fun getExportDir(): String {
        return ""
    }

    actual fun getTempDir(): String {
        return platform.Foundation.NSTemporaryDirectory()
    }

    /** Gets the directory for generated album and report files. */
    actual fun getGeneratedReportsDir(): String {
        val paths =
            platform.Foundation.NSSearchPathForDirectoriesInDomains(
                platform.Foundation.NSDocumentDirectory,
                platform.Foundation.NSUserDomainMask,
                true,
            )
        val documentDirectory =
            paths.firstOrNull()?.toString() ?: platform.Foundation.NSTemporaryDirectory()
        val dir = "$documentDirectory/Data/Generated"

        val fileManager = platform.Foundation.NSFileManager.defaultManager
        val oldDir = "$documentDirectory/Omnix/Data/Generated"
        if (fileManager.fileExistsAtPath(oldDir)) {
            if (!fileManager.fileExistsAtPath(dir)) {
                fileManager.createDirectoryAtPath(dir, withIntermediateDirectories = true, attributes = null, error = null)
            }
            val oldFiles = fileManager.contentsOfDirectoryAtPath(oldDir, error = null) ?: emptyList<Any?>()
            for (item in oldFiles) {
                val name = item as? String ?: continue
                val src = "$oldDir/$name"
                val dest = "$dir/$name"
                if (!fileManager.fileExistsAtPath(dest)) {
                    fileManager.moveItemAtPath(src, toPath = dest, error = null)
                }
            }
            fileManager.removeItemAtPath("$documentDirectory/Omnix", error = null)
        }

        if (!fileManager.fileExistsAtPath(dir)) {
            fileManager.createDirectoryAtPath(dir, withIntermediateDirectories = true, attributes = null, error = null)
        }

        return dir
    }

    actual fun getDefaultTemplatesDir(): String {
        val documentDirectory =
            platform.Foundation.NSSearchPathForDirectoriesInDomains(
                platform.Foundation.NSDocumentDirectory,
                platform.Foundation.NSUserDomainMask,
                true,
            ).firstOrNull() as? String ?: platform.Foundation.NSTemporaryDirectory()
        val dir = "$documentDirectory/Config/Templates"

        val fileManager = platform.Foundation.NSFileManager.defaultManager
        if (!fileManager.fileExistsAtPath(dir)) {
            fileManager.createDirectoryAtPath(dir, withIntermediateDirectories = true, attributes = null, error = null)
        }

        return dir
    }

    actual fun getDefaultPluginsDir(): String {
        val documentDirectory =
            platform.Foundation.NSSearchPathForDirectoriesInDomains(
                platform.Foundation.NSDocumentDirectory,
                platform.Foundation.NSUserDomainMask,
                true,
            ).firstOrNull() as? String ?: platform.Foundation.NSTemporaryDirectory()
        val dir = "$documentDirectory/Config/Plugins"

        val fileManager = platform.Foundation.NSFileManager.defaultManager
        if (!fileManager.fileExistsAtPath(dir)) {
            fileManager.createDirectoryAtPath(dir, withIntermediateDirectories = true, attributes = null, error = null)
        }
        return dir
    }

    /** Launches an external command/executable with arguments and optional environment. */
    actual fun launchCommand(
        executable: String,
        args: List<String>,
        environment: Map<String, String>,
    ): Boolean {
        return false
    }

    /** Executes an external plugin script communicating via stdin/stdout (not supported on iOS). */
    actual fun executePlugin(
        executable: String,
        args: List<String>,
        stdin: String,
        workingDir: String?,
    ): String? {
        return null
    }

    /** Checks whether the host platform supports launching and executing local external plugins. */
    actual fun canExecutePlugins(): Boolean = false
}

@OptIn(ExperimentalForeignApi::class)
private class ReportPreviewItem(
    private val url: NSURL,
    private val docTitle: String,
) : NSObject(), QLPreviewItemProtocol {
    override fun previewItemURL(): NSURL = url

    override fun previewItemTitle(): String = docTitle
}

@OptIn(ExperimentalForeignApi::class)
private class ReportPreviewController(
    private val item: QLPreviewItemProtocol,
) : QLPreviewController(nibName = null, bundle = null), QLPreviewControllerDataSourceProtocol {
    init {
        dataSource = this
    }

    override fun numberOfPreviewItemsInPreviewController(controller: QLPreviewController): Long = 1L

    override fun previewController(
        controller: QLPreviewController,
        previewItemAtIndex: Long,
    ): QLPreviewItemProtocol = item
}

@OptIn(ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)
private class InAppBrowserViewController(
    private val fileUrl: NSURL,
    private val docTitle: String,
) : UIViewController(nibName = null, bundle = null) {
    override fun viewDidLoad() {
        super.viewDidLoad()
        title = docTitle
        view.backgroundColor = UIColor.whiteColor

        val webView = WKWebView(frame = view.bounds, configuration = WKWebViewConfiguration())
        webView.autoresizingMask = UIViewAutoresizingFlexibleWidth or UIViewAutoresizingFlexibleHeight
        view.addSubview(webView)

        val readAccessUrl = fileUrl.URLByDeletingLastPathComponent() ?: fileUrl
        webView.loadFileURL(fileUrl, allowingReadAccessToURL = readAccessUrl)

        val doneButton =
            UIBarButtonItem(
                barButtonSystemItem = UIBarButtonSystemItem.UIBarButtonSystemItemDone,
                target = this,
                action = platform.objc.sel_registerName("dismissViewer"),
            )
        navigationItem.leftBarButtonItem = doneButton

        val shareButton =
            UIBarButtonItem(
                barButtonSystemItem = UIBarButtonSystemItem.UIBarButtonSystemItemAction,
                target = this,
                action = platform.objc.sel_registerName("shareDocument"),
            )
        navigationItem.rightBarButtonItem = shareButton
    }

    @kotlinx.cinterop.ObjCAction
    fun dismissViewer() {
        dismissViewControllerAnimated(true, completion = null)
    }

    @kotlinx.cinterop.ObjCAction
    fun shareDocument() {
        val activityVc =
            UIActivityViewController(
                activityItems = listOf(fileUrl),
                applicationActivities = null,
            )
        if (UIDevice.currentDevice.userInterfaceIdiom == UIUserInterfaceIdiomPad) {
            activityVc.popoverPresentationController?.barButtonItem = navigationItem.rightBarButtonItem
        }
        presentViewController(activityVc, animated = true, completion = null)
    }
}
