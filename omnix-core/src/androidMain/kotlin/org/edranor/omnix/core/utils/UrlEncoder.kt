package org.edranor.omnix.core.utils

import java.net.URLEncoder

actual fun urlEncode(text: String): String {
    return URLEncoder.encode(text, "UTF-8").replace("+", "%20")
}
