import org.koin.core.context.startKoin
import org.edranor.omnix.di.initKoin
import org.edranor.omnix.feature.referencedata.presentation.CategoriesViewModel
import org.koin.java.KoinJavaComponent.get
import kotlinx.coroutines.runBlocking

fun main() {
    initKoin {}
    val vm: CategoriesViewModel = get(CategoriesViewModel::class.java)
    runBlocking {
        // we need the category ID for paper napkins.
        // wait, I don't know the exact UUID but I can fetch it.
        // Actually, I can't easily run a generic KMP test outside without setting up Koin for JVM...
    }
}
