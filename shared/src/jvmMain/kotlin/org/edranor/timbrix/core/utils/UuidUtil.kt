package org.edranor.timbrix.core.utils

import java.util.UUID

actual fun generateUuidString(): String = UUID.randomUUID().toString()
