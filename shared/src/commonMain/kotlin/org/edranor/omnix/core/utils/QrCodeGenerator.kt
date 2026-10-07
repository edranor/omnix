package org.edranor.omnix.core.utils

/**
 * Multiplatform interface / object for generating 2D QR code matrices.
 */
expect object QrCodeGenerator {
    /**
     * Generates a 2D boolean array representing the QR code for [content].
     * `true` represents a dark/black module, `false` represents a light/white module.
     * Returns `null` if generation fails or is unsupported.
     */
    fun generate(content: String): Array<BooleanArray>?
}

/**
 * Renders an inline SVG string for the QR code corresponding to [content].
 *
 * @param content The text/payload to encode in the QR code.
 * @param sizeMm The display size in millimeters (defaults to 14.0mm).
 * @return SVG markup string or null if generation fails.
 */
fun QrCodeGenerator.generateSvg(
    content: String,
    sizeMm: Double = 14.0,
): String? {
    val matrix = generate(content) ?: return null
    if (matrix.isEmpty() || matrix[0].isEmpty()) return null
    val n = matrix.size
    val sb = StringBuilder()
    sb.append(
        """<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 $n $n" width="${sizeMm}mm" height="${sizeMm}mm" shape-rendering="crispEdges">""",
    )
    sb.append("""<rect width="$n" height="$n" fill="#ffffff"/>""")
    for (y in 0 until n) {
        for (x in 0 until n) {
            if (matrix[y][x]) {
                sb.append("""<rect x="$x" y="$y" width="1" height="1" fill="#000000"/>""")
            }
        }
    }
    sb.append("</svg>")
    return sb.toString()
}
