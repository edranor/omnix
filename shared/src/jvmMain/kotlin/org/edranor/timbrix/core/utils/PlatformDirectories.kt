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

actual fun writeImageFile(
    filename: String,
    bytes: ByteArray,
) {
    val dir = File(getAppImagesDirectory())
    if (!dir.exists()) dir.mkdirs()
    File(dir, filename).writeBytes(bytes)
}

actual fun readImageFile(filename: String): ByteArray? {
    val file = File(getAppImagesDirectory(), filename)
    return if (file.exists()) file.readBytes() else null
}

actual fun deleteImageFile(filename: String) {
    File(getAppImagesDirectory(), filename).delete()
}
