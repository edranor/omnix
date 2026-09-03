import os
import glob

def patch_file(filepath, expect=False, jvm=False):
    with open(filepath, "r") as f:
        content = f.read()

    if expect:
        if "fun listJsonFiles" not in content:
            content = content.replace(
                "    fun listTemplates(directoryPath: String): List<String>",
                "    fun listTemplates(directoryPath: String): List<String>\n\n    fun listJsonFiles(directoryPath: String): List<String>"
            )
    else:
        if "actual fun listJsonFiles" not in content:
            if jvm:
                jvm_impl = """    actual fun listJsonFiles(directoryPath: String): List<String> {
        val dir = java.io.File(directoryPath)
        if (!dir.exists() || !dir.isDirectory) return emptyList()
        return dir.listFiles { _, name -> name.endsWith(".json") }?.map { it.name } ?: emptyList()
    }"""
                content = content.replace(
                    "    actual fun listTemplates(directoryPath: String): List<String> {",
                    jvm_impl + "\n\n    actual fun listTemplates(directoryPath: String): List<String> {"
                )
            else:
                stub_impl = "    actual fun listJsonFiles(directoryPath: String): List<String> = emptyList()"
                content = content.replace(
                    "    actual fun listTemplates(directoryPath: String): List<String> = emptyList()",
                    stub_impl + "\n\n    actual fun listTemplates(directoryPath: String): List<String> = emptyList()"
                )

    with open(filepath, "w") as f:
        f.write(content)

patch_file("shared/src/commonMain/kotlin/org/edranor/omnix/core/utils/ExternalToolsLauncher.kt", expect=True)
patch_file("shared/src/jvmMain/kotlin/org/edranor/omnix/core/utils/ExternalToolsLauncher.kt", jvm=True)
patch_file("shared/src/androidMain/kotlin/org/edranor/omnix/core/utils/ExternalToolsLauncher.kt")
patch_file("shared/src/iosMain/kotlin/org/edranor/omnix/core/utils/ExternalToolsLauncher.kt")
