package org.edranor.timbrix.core.utils

import java.io.File

actual fun getAppImagesDirectory(): String {
    val userHome = System.getProperty("user.home")
    val dir = File(userHome, ".timbrix/images")
    if (!dir.exists()) {
        dir.mkdirs()
    }
    return dir.absolutePath
}
