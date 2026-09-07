import java.io.File

File("shared/src/jvmTest/kotlin").walk().filter { it.extension == "kt" }.forEach { file ->
    var content = file.readText()
    content = content.replace("kotlinx.serialization.json.JsonObject(emptyMap())", "emptyMap()")
    content = content.replace("kotlinx.serialization.json.buildJsonObject {}", "emptyMap()")
    content = content.replace("JsonObject(emptyMap())", "emptyMap()")
    content = content.replace("JsonObject(emptyMap<String, JsonElement>())", "emptyMap()")
    file.writeText(content)
}
