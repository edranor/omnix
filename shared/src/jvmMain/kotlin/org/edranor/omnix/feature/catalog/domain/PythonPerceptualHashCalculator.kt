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

package org.edranor.omnix.feature.catalog.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.edranor.omnix.core.logging.OmnixLogger
import java.io.File
import java.util.Base64
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit

@Serializable
internal data class PythonQueryImageResult(
    val success: Boolean = false,
    val queryImageBase64: String? = null,
    val aspectRatio: Double? = null,
    val colorHistBase64: String? = null,
    val orbDescriptorsBase64: String? = null,
    val orbKeypointCount: Int? = null,
    val phash: Long? = null,
    val dhash: Long? = null,
    val cartouchePhash: Long? = null,
    val cartoucheDhash: Long? = null,
    val queryPhashes: List<Long>? = null,
    val queryDhashes: List<Long>? = null,
    val queryText: String? = null,
    val errorMessage: String? = null,
)

/**
 * Hybrid [PerceptualHashCalculator] executing headless feature extraction via the bundled `image_indexer.py`
 * Python plugin when Python 3 and OpenCV are available.
 *
 * Extracts full philatelic features:
 * 1. 64-bit multi-rotation DCT pHash & gradient dHash
 * 2. 64-bin 3D HSV color histogram
 * 3. 480px normalized ORB keypoints and descriptors
 * 4. Value tablet and margin cartouche sub-hashes
 * 5. Philatelic token OCR
 *
 * Automatically falls back cleanly to [fallbackCalculator] (pure Kotlin [JvmPerceptualHashCalculator])
 * if Python or OpenCV is not installed or if execution times out.
 */
class PythonPerceptualHashCalculator(
    private val pythonExecutable: String = "python3",
    private val pluginDirProvider: (() -> String?)? = null,
    private val fallbackCalculator: PerceptualHashCalculator = JvmPerceptualHashCalculator(),
    private val executionTimeoutMs: Long = 6000L,
) : PerceptualHashCalculator {
    private val json = Json { ignoreUnknownKeys = true }

    override fun extractFeatures(imageBytes: ByteArray): PerceptualFeatures? {
        if (imageBytes.isEmpty()) return null

        val scriptFile = resolveScriptFile()
        if (scriptFile == null || !scriptFile.exists()) {
            OmnixLogger.d("PythonPerceptualHashCalculator", "image_indexer.py not found on disk, using fallback calculator")
            return fallbackCalculator.extractFeatures(imageBytes)
        }

        return try {
            val process =
                ProcessBuilder(
                    listOf(
                        pythonExecutable,
                        scriptFile.absolutePath,
                        "--query-image",
                        "-",
                    ),
                ).redirectErrorStream(false)
                    .start()

            // Stream image bytes to stdin asynchronously
            val stdinFuture =
                CompletableFuture.runAsync {
                    try {
                        process.outputStream.use { out ->
                            out.write(imageBytes)
                            out.flush()
                        }
                    } catch (_: Exception) {
                    }
                }

            val stdoutFuture =
                CompletableFuture.supplyAsync {
                    process.inputStream.bufferedReader().use { it.readText() }
                }

            val finished = process.waitFor(executionTimeoutMs, TimeUnit.MILLISECONDS)
            if (!finished) {
                process.destroyForcibly()
                OmnixLogger.w(
                    "PythonPerceptualHashCalculator",
                    "image_indexer.py timed out after ${executionTimeoutMs}ms, falling back to JVM calculator",
                )
                return fallbackCalculator.extractFeatures(imageBytes)
            }

            try {
                stdinFuture.join()
            } catch (_: Exception) {
            }

            val exitCode = process.exitValue()
            val stdout =
                try {
                    stdoutFuture.get(1000, TimeUnit.MILLISECONDS)
                } catch (_: Exception) {
                    ""
                }

            if (exitCode != 0 || stdout.isBlank()) {
                OmnixLogger.d(
                    "PythonPerceptualHashCalculator",
                    "image_indexer.py exited with code $exitCode (stdout: ${stdout.take(200)}), falling back to JVM calculator",
                )
                return fallbackCalculator.extractFeatures(imageBytes)
            }

            val result =
                try {
                    json.decodeFromString(PythonQueryImageResult.serializer(), stdout.trim())
                } catch (e: Exception) {
                    OmnixLogger.w(
                        "PythonPerceptualHashCalculator",
                        "Failed to parse image_indexer.py JSON output: ${e.message}, falling back to JVM calculator",
                    )
                    return fallbackCalculator.extractFeatures(imageBytes)
                }

            if (!result.success || result.phash == null || result.dhash == null) {
                OmnixLogger.d(
                    "PythonPerceptualHashCalculator",
                    "image_indexer.py did not report success (${result.errorMessage}), falling back to JVM calculator",
                )
                return fallbackCalculator.extractFeatures(imageBytes)
            }

            val colorHistBytes =
                result.colorHistBase64?.let {
                    try {
                        Base64.getDecoder().decode(it)
                    } catch (_: Exception) {
                        null
                    }
                }

            val orbDescriptorsBytes =
                result.orbDescriptorsBase64?.let {
                    try {
                        Base64.getDecoder().decode(it)
                    } catch (_: Exception) {
                        null
                    }
                }

            PerceptualFeatures(
                phash = result.phash,
                dhash = result.dhash,
                rotationPhashes = result.queryPhashes ?: listOf(result.phash),
                rotationDhashes = result.queryDhashes ?: listOf(result.dhash),
                aspectRatio = result.aspectRatio ?: 1.0,
                thumbnailBase64 = result.queryImageBase64,
                colorHistogram = colorHistBytes,
                orbDescriptors = orbDescriptorsBytes,
                cartouchePhash = result.cartouchePhash,
                cartoucheDhash = result.cartoucheDhash,
                detectedText = result.queryText,
            )
        } catch (e: Exception) {
            OmnixLogger.w(
                "PythonPerceptualHashCalculator",
                "Exception invoking image_indexer.py (${e.message}), falling back to JVM calculator",
            )
            fallbackCalculator.extractFeatures(imageBytes)
        }
    }

    private fun resolveScriptFile(): File? {
        val configuredDir = pluginDirProvider?.invoke()
        if (!configuredDir.isNullOrBlank()) {
            val candidate = File(configuredDir, "image_indexer.py")
            if (candidate.exists()) return candidate
        }

        val userHome = System.getProperty("user.home") ?: "."
        val defaultPluginsDir = File(userHome, "Documents/Omnix/Config/Plugins/image_indexer.py")
        if (defaultPluginsDir.exists()) return defaultPluginsDir

        val relativeCandidates =
            listOf(
                File("shared/src/commonMain/composeResources/files/plugins/image_indexer.py"),
                File("desktopApp/src/commonMain/composeResources/files/plugins/image_indexer.py"),
                File("plugins/image_indexer.py"),
            )
        for (candidate in relativeCandidates) {
            if (candidate.exists()) return candidate
        }

        return null
    }
}
