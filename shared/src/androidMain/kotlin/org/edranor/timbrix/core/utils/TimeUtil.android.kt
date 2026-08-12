package org.edranor.timbrix.core.utils

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

actual fun getFormattedTimestamp(): String {
    val formatter = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
    return formatter.format(Date())
}
