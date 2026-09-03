package org.edranor.omnix.feature.referencedata.presentation

import org.junit.Test
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.edranor.omnix.di.appModule
import org.edranor.omnix.di.repositoryModule
import org.koin.test.KoinTest
import org.koin.test.inject

class CategoriesViewModelTest : KoinTest {
    @Test
    fun testVmInjection() {
        startKoin {
            modules(appModule, repositoryModule)
        }
        val vm: CategoriesViewModel by inject()
        println("Injected VM: $vm")
        stopKoin()
    }
}
