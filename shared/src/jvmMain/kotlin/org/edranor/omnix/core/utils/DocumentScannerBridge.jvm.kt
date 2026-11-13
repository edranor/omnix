package org.edranor.omnix.core.utils

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.imageio.IIOImage
import javax.imageio.ImageIO
import javax.imageio.ImageWriteParam

private const val MAX_SCAN_EDGE_PX = 2400
private const val SCAN_JPEG_QUALITY = 0.92f
private const val DISCOVERY_TIMEOUT_SECONDS = 15L
private const val SCAN_TIMEOUT_SECONDS = 90L
private val SANE_LIST_LINE_REGEX = Regex("""^device `([^']+)' is a (.+)$""")

/**
 * Desktop JVM scanner bridge using SANE `scanimage` on Linux/macOS and PowerShell WIA on Windows.
 */
actual object PlatformDocumentScannerProvider : DocumentScannerProvider {
    actual override val isSupported: Boolean = true

    actual override suspend fun listScanners(): Result<List<ScannerDeviceInfo>> =
        withContext(Dispatchers.IO) {
            if (isWindowsHost()) {
                discoverWindowsScanners()
            } else {
                discoverSaneScanners()
            }
        }

    actual override suspend fun scanImage(
        deviceId: String,
        dpi: Int,
    ): Result<ByteArray> =
        withContext(Dispatchers.IO) {
            val safeDpi = dpi.coerceIn(75, 2400)
            if (deviceId.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Select a scanner device first."))
            }
            if (isWindowsHost()) {
                scanWithWindowsWia(deviceId)
            } else {
                scanWithSane(deviceId, safeDpi)
            }
        }

    private fun isWindowsHost(): Boolean {
        return System.getProperty("os.name").orEmpty().lowercase(Locale.ROOT).contains("win")
    }

    private fun discoverSaneScanners(): Result<List<ScannerDeviceInfo>> {
        val formattedAttempt =
            runCommand(
                listOf("scanimage", "-f", "%d|%v %m (%t)%n"),
                DISCOVERY_TIMEOUT_SECONDS,
            )
        if (formattedAttempt.exitCode == 0) {
            return Result.success(parseSaneFormattedOutput(formattedAttempt.stdout))
        }
        val listAttempt = runCommand(listOf("scanimage", "-L"), DISCOVERY_TIMEOUT_SECONDS)
        if (listAttempt.exitCode == 0) {
            return Result.success(parseSaneListOutput(listAttempt.stdout))
        }
        val detail = formattedAttempt.stderr.ifBlank { listAttempt.stderr }.ifBlank { "Exit code ${listAttempt.exitCode}" }
        return Result.failure(
            IllegalStateException(
                "Scanner discovery failed ($detail). Verify sane-utils (`scanimage`) is installed and scanner permissions are configured.",
            ),
        )
    }

    private fun scanWithSane(
        deviceId: String,
        dpi: Int,
    ): Result<ByteArray> {
        val tempFile = File.createTempFile("omnix_scan_", ".png")
        try {
            val attempts = buildSaneAttemptArgs(deviceId, dpi, tempFile.absolutePath)
            var lastError = ""
            for (args in attempts) {
                val res = runCommand(args, SCAN_TIMEOUT_SECONDS)
                if (res.exitCode == 0 && tempFile.length() > 0L) {
                    return encodeNormalizedJpeg(tempFile.readBytes())
                }
                lastError = res.stderr.ifBlank { res.stdout }.ifBlank { "Exit code ${res.exitCode}" }
            }
            return Result.failure(
                IllegalStateException("Flatbed scan failed for '$deviceId': $lastError"),
            )
        } finally {
            tempFile.delete()
        }
    }

    private fun buildSaneAttemptArgs(
        deviceId: String,
        dpi: Int,
        outputPath: String,
    ): List<List<String>> =
        listOf(
            listOf(
                "scanimage",
                "-d",
                deviceId,
                "--format=png",
                "--mode=Color",
                "--resolution=$dpi",
                "--output-file=$outputPath",
            ),
            listOf(
                "scanimage",
                "-d",
                deviceId,
                "--format=png",
                "--resolution=$dpi",
                "--output-file=$outputPath",
            ),
            listOf(
                "scanimage",
                "-d",
                deviceId,
                "--format=png",
                "--output-file=$outputPath",
            ),
        )

    private fun discoverWindowsScanners(): Result<List<ScannerDeviceInfo>> {
        val script =
            """
            try {
                ${'$'}dm = New-Object -ComObject WIA.DeviceManager
                foreach (${'$'}info in ${'$'}dm.DeviceInfos) {
                    if (${'$'}info.Type -eq 1) {
                        ${'$'}name = ${'$'}info.Properties.Item('Name').Value
                        Write-Output ("${'$'}(${'$'}info.DeviceID)|${'$'}name")
                    }
                }
            } catch {
                Write-Error ${'$'}_.Exception.Message
                exit 1
            }
            """.trimIndent()
        val res =
            runCommand(
                listOf("powershell", "-NoProfile", "-Command", script),
                DISCOVERY_TIMEOUT_SECONDS,
            )
        if (res.exitCode != 0) {
            return Result.failure(
                IllegalStateException("Windows WIA discovery failed: ${res.stderr.ifBlank { "Exit code ${res.exitCode}" }}"),
            )
        }
        val scanners =
            res.stdout.lineSequence()
                .map { it.trim() }
                .filter { it.contains("|") }
                .mapNotNull { line ->
                    val parts = line.split("|", limit = 2)
                    val id = parts[0].trim()
                    val name = parts.getOrNull(1)?.trim().orEmpty()
                    if (id.isEmpty()) null else ScannerDeviceInfo(id = id, displayName = name.ifBlank { id }, backend = "WIA")
                }.toList()
        return Result.success(scanners)
    }

    private fun scanWithWindowsWia(deviceId: String): Result<ByteArray> {
        val tempFile = File.createTempFile("omnix_wia_", ".png")
        try {
            val escapedId = deviceId.replace("'", "''")
            val escapedPath = tempFile.absolutePath.replace("'", "''")
            val script =
                """
                try {
                    ${'$'}dm = New-Object -ComObject WIA.DeviceManager
                    ${'$'}devInfo = ${'$'}dm.DeviceInfos | Where-Object { ${'$'}_.DeviceID -eq '$escapedId' } | Select-Object -First 1
                    if (-not ${'$'}devInfo) { throw "Scanner '$escapedId' not found" }
                    ${'$'}dev = ${'$'}devInfo.Connect()
                    ${'$'}img = ${'$'}dev.Items.Item(1).Transfer('{B96B3CAF-0728-11D3-9D7B-0000F81EF32E}')
                    if (Test-Path '$escapedPath') { Remove-Item '$escapedPath' -Force }
                    ${'$'}img.SaveFile('$escapedPath')
                } catch {
                    Write-Error ${'$'}_.Exception.Message
                    exit 1
                }
                """.trimIndent()
            val res = runCommand(listOf("powershell", "-NoProfile", "-Command", script), SCAN_TIMEOUT_SECONDS)
            if (res.exitCode == 0 && tempFile.length() > 0L) {
                return encodeNormalizedJpeg(tempFile.readBytes())
            }
            return Result.failure(
                IllegalStateException("Windows WIA scan failed: ${res.stderr.ifBlank { "Exit code ${res.exitCode}" }}"),
            )
        } finally {
            tempFile.delete()
        }
    }

    private fun runCommand(
        args: List<String>,
        timeoutSeconds: Long,
    ): CommandOutcome {
        return try {
            val process = ProcessBuilder(args).start()
            val finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                return CommandOutcome(-1, "", "Command timed out after ${timeoutSeconds}s")
            }
            val stdout = process.inputStream.bufferedReader().readText()
            val stderr = process.errorStream.bufferedReader().readText()
            CommandOutcome(process.exitValue(), stdout.trim(), stderr.trim())
        } catch (e: Exception) {
            CommandOutcome(-1, "", e.message ?: "Failed to execute ${args.firstOrNull().orEmpty()}")
        }
    }
}

private data class CommandOutcome(
    val exitCode: Int,
    val stdout: String,
    val stderr: String,
)

/**
 * Parses pipe-delimited output produced by `scanimage -f "%d|%v %m (%t)%n"`.
 */
internal fun parseSaneFormattedOutput(output: String): List<ScannerDeviceInfo> =
    output.lineSequence()
        .map { it.trim() }
        .filter { it.contains("|") }
        .mapNotNull { line ->
            val parts = line.split("|", limit = 2)
            val id = parts[0].trim()
            if (id.isEmpty()) return@mapNotNull null
            val rawName = parts.getOrNull(1)?.trim().orEmpty().replace(Regex("\\s+"), " ")
            ScannerDeviceInfo(
                id = id,
                displayName = rawName.ifBlank { id },
                backend = extractSaneBackend(id),
            )
        }.toList()

/**
 * Parses default `scanimage -L` output lines (`device 'id' is a Description`).
 */
internal fun parseSaneListOutput(output: String): List<ScannerDeviceInfo> =
    output.lineSequence()
        .map { it.trim() }
        .mapNotNull { line ->
            val match = SANE_LIST_LINE_REGEX.matchEntire(line) ?: return@mapNotNull null
            val id = match.groupValues[1].trim()
            val name = match.groupValues[2].trim()
            if (id.isEmpty()) return@mapNotNull null
            ScannerDeviceInfo(
                id = id,
                displayName = name.ifBlank { id },
                backend = extractSaneBackend(id),
            )
        }.toList()

private fun extractSaneBackend(deviceId: String): String {
    return deviceId.substringBefore(':').ifBlank { "SANE" }.uppercase(Locale.ROOT)
}

private fun encodeNormalizedJpeg(rawBytes: ByteArray): Result<ByteArray> =
    runCatching {
        val decoded =
            ImageIO.read(ByteArrayInputStream(rawBytes))
                ?: error("Scanner output could not be decoded as an image.")
        val normalized = normalizeScannedImage(decoded)
        val writer = ImageIO.getImageWritersByFormatName("jpeg").next()
        try {
            val out = ByteArrayOutputStream()
            val param =
                writer.defaultWriteParam.apply {
                    compressionMode = ImageWriteParam.MODE_EXPLICIT
                    compressionQuality = SCAN_JPEG_QUALITY
                }
            ImageIO.createImageOutputStream(out).use { ios ->
                writer.output = ios
                writer.write(null, IIOImage(normalized, null, null), param)
            }
            out.toByteArray()
        } finally {
            writer.dispose()
        }
    }

private fun normalizeScannedImage(source: BufferedImage): BufferedImage {
    val maxSide = maxOf(source.width, source.height)
    val scale = if (maxSide > MAX_SCAN_EDGE_PX) MAX_SCAN_EDGE_PX.toDouble() / maxSide else 1.0
    val targetW = (source.width * scale).toInt().coerceAtLeast(1)
    val targetH = (source.height * scale).toInt().coerceAtLeast(1)
    if (scale == 1.0 && source.type == BufferedImage.TYPE_INT_RGB) {
        return source
    }
    val rgb = BufferedImage(targetW, targetH, BufferedImage.TYPE_INT_RGB)
    val g2d: Graphics2D = rgb.createGraphics()
    try {
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY)
        g2d.drawImage(source, 0, 0, targetW, targetH, null)
    } finally {
        g2d.dispose()
    }
    return rgb
}
