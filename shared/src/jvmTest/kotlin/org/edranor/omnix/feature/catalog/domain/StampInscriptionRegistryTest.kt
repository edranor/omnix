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

package org.edranor.omnix.feature.catalog.domain

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class StampInscriptionRegistryTest {
    @Test
    fun testCountryLookupFromDefaultOrResourceFile() {
        assertEquals("Switzerland", StampInscriptionRegistry.lookupCountry("HELVETIA"))
        assertEquals("Switzerland", StampInscriptionRegistry.lookupCountry("helvetia"))
        assertEquals("Switzerland", StampInscriptionRegistry.lookupCountry("Helvetie"))

        assertEquals("Germany", StampInscriptionRegistry.lookupCountry("DEUTSCHES"))
        assertEquals("Germany", StampInscriptionRegistry.lookupCountry("REICH"))
        assertEquals("Germany", StampInscriptionRegistry.lookupCountry("DDR"))
        assertEquals("Germany", StampInscriptionRegistry.lookupCountry("BUNDESPOST"))

        assertEquals("Great Britain", StampInscriptionRegistry.lookupCountry("BRITAIN"))
        assertEquals("Great Britain", StampInscriptionRegistry.lookupCountry("BRITISH"))

        assertEquals("United States", StampInscriptionRegistry.lookupCountry("USA"))
        assertEquals("United States", StampInscriptionRegistry.lookupCountry("US POSTAGE"))

        assertEquals("New Zealand", StampInscriptionRegistry.lookupCountry("ZEALAND"))
        assertEquals("New Zealand", StampInscriptionRegistry.lookupCountry("NEW ZEALAND"))

        assertEquals("Hungary", StampInscriptionRegistry.lookupCountry("MAGYAR"))
        assertEquals("Hungary", StampInscriptionRegistry.lookupCountry("MAGYARORSZAG"))

        assertEquals("Russia", StampInscriptionRegistry.lookupCountry("CCCP"))
        assertEquals("Russia", StampInscriptionRegistry.lookupCountry("USSR"))

        assertNull(StampInscriptionRegistry.lookupCountry("NONEXISTENT_COUNTRY_TOKEN"))
    }

    @Test
    fun testAsyncLoadFromResources() =
        runTest {
            val map = StampInscriptionRegistry.loadFromResources()
            assertNotNull(map)
            assertEquals("Switzerland", map["HELVETIA"])
            assertEquals("Germany", map["DEUTSCHES"])
            assertEquals("Great Britain", map["BRITAIN"])
        }
}
