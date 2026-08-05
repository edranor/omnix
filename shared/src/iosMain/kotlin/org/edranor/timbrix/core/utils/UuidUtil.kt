package org.edranor.timbrix.core.utils

import platform.Foundation.NSUUID

actual fun generateUuidString(): String = NSUUID().UUIDString
