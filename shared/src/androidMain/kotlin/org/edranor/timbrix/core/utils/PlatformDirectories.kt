package org.edranor.timbrix.core.utils

// Note: Android requires context, so a static function is tricky without Koin injection.
// For now, we will return a hardcoded path relative to standard Android storage or just a stub.
// A better long term solution is to inject Context or DataStore.
actual fun getAppImagesDirectory(): String {
    return "/storage/emulated/0/Documents/Timbrix/Images" // Simplified for now
}
