package org.edranor.timbrix.core.utils

import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter

actual fun getFormattedTimestamp(): String {
    val formatter =
        NSDateFormatter().apply {
            dateFormat = "yyyyMMdd_HHmmss"
        }
    return formatter.stringFromDate(NSDate())
}
