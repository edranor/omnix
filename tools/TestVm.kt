package tools

import org.edranor.omnix.di.initKoin
import org.edranor.omnix.feature.referencedata.presentation.CategoriesViewModel
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject

class VmTester : KoinComponent {
    val vm: CategoriesViewModel by inject()
}

fun main() {
    initKoin {}
    val tester = VmTester()
    println("VM loaded: ${tester.vm}")
}
