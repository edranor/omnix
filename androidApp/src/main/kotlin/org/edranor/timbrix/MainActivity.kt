package org.edranor.timbrix

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import org.edranor.timbrix.database.TimbrixDatabase
import org.koin.dsl.module

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        
        val driver = AndroidSqliteDriver(TimbrixDatabase.Schema, applicationContext, "timbrix.db")
        val database = TimbrixDatabase(driver)
        
        val platformModule = module {
            single<app.cash.sqldelight.db.SqlDriver> { driver }
            single { database }
            single<com.russhwolf.settings.Settings> { 
                com.russhwolf.settings.SharedPreferencesSettings(
                    applicationContext.getSharedPreferences("timbrix_settings", android.content.Context.MODE_PRIVATE)
                ) 
            }
            single<org.edranor.timbrix.core.utils.TemplateEngine> { 
                org.edranor.timbrix.core.utils.FallbackTemplateEngine() 
            }
        }

        setContent {
            App(platformModule = platformModule)
        }
    }
}

@Suppress("FunctionNaming")
@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
