package org.edranor.omnix.core.utils

/**
 * Percent-encodes a text string for safe transmission in URLs and query parameters.
 *
 * @param text The plain text string to encode.
 * @return The percent-encoded string.
 */
expect fun urlEncode(text: String): String
