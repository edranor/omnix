import com.russhwolf.settings.PreferencesSettings
import java.util.prefs.Preferences

fun main() {
    val prefs = Preferences.userRoot().node("timbrix_settings")
    prefs.put("test_key", "test_value")
    val settings = PreferencesSettings(prefs)
    println("Keys: ${settings.keys}")
}
