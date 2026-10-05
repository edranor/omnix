/*
 * Copyright (C) 2026 Robert Scott
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package org.edranor.omnix.core.eventbus

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.edranor.omnix.data.repository.DatabaseSettingsEventBus
import org.junit.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class AppEventBusTest {
    @Test
    fun testNotifySettingsImported() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val bus = DefaultAppEventBus()

            val events = mutableListOf<Unit>()
            val job =
                launch(testDispatcher) {
                    bus.importEvents.collect { events.add(it) }
                }
            testScheduler.runCurrent()

            bus.notifySettingsImported()
            testScheduler.advanceUntilIdle()

            assertEquals(1, events.size)
            job.cancel()
        }

    @Test
    fun testNotifyCategoryUpdated() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val bus = DefaultAppEventBus()

            val categoryIds = mutableListOf<String>()
            val job =
                launch(testDispatcher) {
                    bus.categoryEvents.collect { categoryIds.add(it) }
                }
            testScheduler.runCurrent()

            bus.notifyCategoryUpdated("stamps")
            bus.notifyCategoryUpdated("coins")
            testScheduler.advanceUntilIdle()

            assertEquals(listOf("stamps", "coins"), categoryIds)
            job.cancel()
        }

    @Test
    fun testNotifyReferenceItemUpdated() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val bus = DefaultAppEventBus()

            val itemIds = mutableListOf<String>()
            val job =
                launch(testDispatcher) {
                    bus.referenceItemEvents.collect { itemIds.add(it) }
                }
            testScheduler.runCurrent()

            bus.notifyReferenceItemUpdated("item-1")
            bus.notifyReferenceItemUpdated("item-2")
            testScheduler.advanceUntilIdle()

            assertEquals(listOf("item-1", "item-2"), itemIds)
            job.cancel()
        }

    @Test
    fun testDatabaseSettingsEventBusDelegation() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val customBus = DefaultAppEventBus()
            val oldBus = DatabaseSettingsEventBus.defaultInstance
            try {
                DatabaseSettingsEventBus.defaultInstance = customBus

                val events = mutableListOf<String>()
                val job =
                    launch(testDispatcher) {
                        DatabaseSettingsEventBus.referenceItemEvents.collect { events.add(it) }
                    }
                testScheduler.runCurrent()

                DatabaseSettingsEventBus.notifyReferenceItemUpdated("delegated-item")
                testScheduler.advanceUntilIdle()

                assertEquals(listOf("delegated-item"), events)
                job.cancel()
            } finally {
                DatabaseSettingsEventBus.defaultInstance = oldBus
            }
        }

    @Test
    fun testConcurrentNotifications() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val bus = DefaultAppEventBus()

            val categoryIds = mutableListOf<String>()
            val job =
                launch(testDispatcher) {
                    bus.categoryEvents.collect { categoryIds.add(it) }
                }
            testScheduler.runCurrent()

            val jobs =
                (1..50).map { i ->
                    launch(testDispatcher) {
                        bus.notifyCategoryUpdated("cat-$i")
                    }
                }
            jobs.forEach { it.join() }
            testScheduler.advanceUntilIdle()

            // Due to buffer capacity (10), at least some events must be delivered without exceptions
            kotlin.test.assertTrue(categoryIds.isNotEmpty())
            job.cancel()
        }
}
