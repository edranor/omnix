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

package org.edranor.omnix.core.events

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class OmnixEventBusTest {
    @Test
    fun testEmitAndCollectImageChangedEvent() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val testScope = TestScope(testDispatcher)
            val eventBus = DefaultOmnixEventBus(testScope)

            val receivedEvents = mutableListOf<OmnixEvent>()
            val collectJob =
                launch(testDispatcher) {
                    eventBus.events.collect { receivedEvents.add(it) }
                }
            testScheduler.runCurrent()

            val event = OmnixEvent.ImageChanged(hash = "hash123", referenceItemId = "item456")
            eventBus.emit(event)
            testScheduler.advanceUntilIdle()

            assertEquals(1, receivedEvents.size)
            assertEquals(event, receivedEvents.first())

            collectJob.cancel()
        }

    @Test
    fun testMultipleSubscribersReceiveEvents() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val testScope = TestScope(testDispatcher)
            val eventBus = DefaultOmnixEventBus(testScope)

            val sub1 = mutableListOf<OmnixEvent>()
            val sub2 = mutableListOf<OmnixEvent>()

            val job1 = launch(testDispatcher) { eventBus.events.collect { sub1.add(it) } }
            val job2 = launch(testDispatcher) { eventBus.events.collect { sub2.add(it) } }
            testScheduler.runCurrent()

            val event1 = OmnixEvent.ImageChanged(hash = "h1", referenceItemId = "ref1")
            val event2 = OmnixEvent.ItemImported(itemId = "item2", categoryId = "cat1")

            eventBus.emit(event1)
            eventBus.emit(event2)
            testScheduler.advanceUntilIdle()

            assertEquals(2, sub1.size)
            assertEquals(2, sub2.size)
            assertEquals(event1, sub1[0])
            assertEquals(event2, sub1[1])

            job1.cancel()
            job2.cancel()
        }

    @Test
    fun testAllDomainEventTypesCanBeDispatched() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val testScope = TestScope(testDispatcher)
            val eventBus = DefaultOmnixEventBus(testScope)

            val received = mutableListOf<OmnixEvent>()
            val job = launch(testDispatcher) { eventBus.events.collect { received.add(it) } }
            testScheduler.runCurrent()

            val events =
                listOf(
                    OmnixEvent.ImageChanged(hash = "sha256_hash", referenceItemId = "ref_1", inventoryItemId = "inv_1"),
                    OmnixEvent.ItemImported(itemId = "item_1", categoryId = "cat_1"),
                    OmnixEvent.ItemUpdated(itemId = "item_1", categoryId = "cat_1"),
                    OmnixEvent.InventoryItemAcquired(
                        inventoryId = "inv_1",
                        referenceItemId = "ref_1",
                        purchasePrice = 12.50,
                        locationId = "loc_1",
                    ),
                    OmnixEvent.InventoryStatusChanged(inventoryId = "inv_1", previousStatus = "WANTED", newStatus = "OWNED"),
                    OmnixEvent.InventoryItemDisposed(
                        inventoryId = "inv_1",
                        salePrice = 25.00,
                        saleDate = "2026-09-30",
                        realizedGainLoss = 12.50,
                    ),
                    OmnixEvent.ItemLocationChanged(inventoryId = "inv_1", oldLocationId = "loc_1", newLocationId = "loc_2"),
                    OmnixEvent.ReportCompleted(reportId = "web_showcase", outputPath = "/tmp/out.html", success = true),
                    OmnixEvent.ImportBatchCompleted(dataSource = "Colnect", itemsImportedCount = 42, hasErrors = false),
                    OmnixEvent.BulkImagesImported(totalImagesCount = 10, matchedItemsCount = 8),
                    OmnixEvent.DatabaseBackupCompleted(backupFilePath = "/tmp/backup.db", fileSizeBytes = 1024L),
                )

            events.forEach { eventBus.emit(it) }
            testScheduler.advanceUntilIdle()

            assertEquals(events.size, received.size)
            assertEquals(events, received)

            job.cancel()
        }
}
