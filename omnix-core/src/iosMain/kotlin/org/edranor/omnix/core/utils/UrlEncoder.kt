package org.edranor.omnix.core.utils

import kotlinx.cinterop.BetaInteropApi
import platform.Foundation.NSCharacterSet
import platform.Foundation.NSString
import platform.Foundation.URLQueryAllowedCharacterSet
import platform.Foundation.create
import platform.Foundation.stringByAddingPercentEncodingWithAllowedCharacters

/**
 * Percent-encodes a text string for safe transmission in URLs and query parameters.
 *
 * @param text The plain text string to encode.
 * @return The percent-encoded string.
 */
@OptIn(BetaInteropApi::class)
actual fun urlEncode(text: String): String {
    val nsString = NSString.create(string = text)
    return nsString.stringByAddingPercentEncodingWithAllowedCharacters(NSCharacterSet.URLQueryAllowedCharacterSet) ?: text
}
