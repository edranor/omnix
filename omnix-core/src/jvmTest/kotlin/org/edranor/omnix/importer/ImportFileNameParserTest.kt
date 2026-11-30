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

package org.edranor.omnix.importer

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ImportFileNameParserTest {
    @Test
    fun testParseColnectBanknotes() {
        val fileName = "en_banknotes_csv_list_country_224-United_Kingdom_of_Great_Britain_Northern_Ireland_series_126867-1934-1944_Issue_-_Bank_of_England.csv"
        val info = ImportFileNameParser.parse(fileName)

        assertEquals("Banknotes", info.category)
        assertEquals("United Kingdom", info.country)
        assertEquals("1934-1944 Issue - Bank of England", info.title)
        assertEquals("CSV", info.format)
        assertEquals(fileName, info.rawFileName)
    }

    @Test
    fun testParseColnectCoinsWith7eDateRangeAndMinorFlag() {
        val fileName = "en_coins_csv_list_country_224-United_Kingdom_of_Great_Britain_Northern_Ireland_series_342715-19527E1970_-_12th_Queen_Elizabeth_II_Old_coinage_csv_include_minor_true.csv"
        val info = ImportFileNameParser.parse(fileName)

        assertEquals("Coins", info.category)
        assertEquals("United Kingdom", info.country)
        assertEquals("1952–1970 - 12th Queen Elizabeth II Old coinage", info.title)
        assertEquals("CSV", info.format)
    }

    @Test
    fun testParseColnectCoinsKingGeorgeVI() {
        val fileName = "en_coins_csv_list_country_224-United_Kingdom_of_Great_Britain_Northern_Ireland_series_342741-19367E1952_-_11th_King_George_VI_csv_include_minor_true.csv"
        val info = ImportFileNameParser.parse(fileName)

        assertEquals("Coins", info.category)
        assertEquals("United Kingdom", info.country)
        assertEquals("1936–1952 - 11th King George VI", info.title)
        assertEquals("CSV", info.format)
    }

    @Test
    fun testParseColnectCoinsTodayDateRange() {
        val fileName = "en_coins_csv_list_country_224-United_Kingdom_of_Great_Britain_Northern_Ireland_series_40788-19717EToday_-_12th_Queen_Elizabeth_-_Decimal_coinage_csv_include_minor_true.csv"
        val info = ImportFileNameParser.parse(fileName)

        assertEquals("Coins", info.category)
        assertEquals("United Kingdom", info.country)
        assertEquals("1971–Today - 12th Queen Elizabeth - Decimal coinage", info.title)
        assertEquals("CSV", info.format)
    }

    @Test
    fun testParseColnectComicsWithPublisher() {
        val fileName = "en_comics_csv_list_country_224-United_Kingdom_of_Great_Britain_Northern_Ireland_series_369078-Asterix_Hodder_Stoughton_AH_publisher_1119-Hodder_Stoughton_Ltd.csv"
        val info = ImportFileNameParser.parse(fileName)

        assertEquals("Comics", info.category)
        assertEquals("United Kingdom", info.country)
        assertEquals("Asterix Hodder Stoughton AH - Hodder Stoughton Ltd", info.title)
        assertEquals("CSV", info.format)
    }

    @Test
    fun testParseColnectPaperNapkins() {
        val fileName = "en_paper_napkins_csv_list_country_224-United_Kingdom_of_Great_Britain_Northern_Ireland_napkin_type_3-Buffet.csv"
        val info = ImportFileNameParser.parse(fileName)

        assertEquals("Paper Napkins", info.category)
        assertEquals("United Kingdom", info.country)
        assertEquals("Buffet", info.title)
        assertEquals("CSV", info.format)
    }

    @Test
    fun testParseColnectPostcardsWithTheme() {
        val fileName = "en_postcards_csv_list_country_224-United_Kingdom_of_Great_Britain_Northern_Ireland_theme_3119-Historic_Sites.csv"
        val info = ImportFileNameParser.parse(fileName)

        assertEquals("Postcards", info.category)
        assertEquals("United Kingdom", info.country)
        assertEquals("Historic Sites", info.title)
        assertEquals("CSV", info.format)
    }

    @Test
    fun testParseColnectCountryOnly() {
        val fileName = "en_stamps_csv_list_country_224-United_Kingdom_of_Great_Britain_Northern_Ireland.csv"
        val info = ImportFileNameParser.parse(fileName)

        assertEquals("Stamps", info.category)
        assertEquals("United Kingdom", info.country)
        assertEquals("All Stamps", info.title)
    }

    @Test
    fun testParseGenericJsonFile() {
        val fileName = "colnect_reference_data.json"
        val info = ImportFileNameParser.parse(fileName)

        assertEquals("Colnect reference data", info.title)
        assertNull(info.country)
        assertEquals("Reference Data", info.category)
        assertEquals("JSON", info.format)
    }

    @Test
    fun testParseArbitraryCsvFile() {
        val fileName = "custom_stamp_inventory_2026.csv"
        val info = ImportFileNameParser.parse(fileName)

        assertEquals("Custom stamp inventory 2026", info.title)
        assertNull(info.country)
        assertEquals("Stamps", info.category)
        assertEquals("CSV", info.format)
    }

    @Test
    fun testParseColnectStampsYearSingle() {
        val fileName = "en_stamps_csv_list_country_268-Southern_Rhodesia_year_1951.csv"
        val info = ImportFileNameParser.parse(fileName)

        assertEquals("Stamps", info.category)
        assertEquals("Southern Rhodesia", info.country)
        assertEquals("Year 1951", info.title)
        assertEquals("CSV", info.format)
    }

    @Test
    fun testParseColnectStampsYearLongCountry() {
        val fileName = "en_stamps_csv_list_country_224-United_Kingdom_of_Great_Britain_Northern_Ireland_year_1896.csv"
        val info = ImportFileNameParser.parse(fileName)

        assertEquals("Stamps", info.category)
        assertEquals("United Kingdom", info.country)
        assertEquals("Year 1896", info.title)
        assertEquals("CSV", info.format)
    }

    @Test
    fun testParseColnectStampsYearRange() {
        val fileName = "en_stamps_csv_list_country_224-United_Kingdom_of_Great_Britain_Northern_Ireland_year_19527E1970.csv"
        val info = ImportFileNameParser.parse(fileName)

        assertEquals("Stamps", info.category)
        assertEquals("United Kingdom", info.country)
        assertEquals("Years 1952–1970", info.title)
        assertEquals("CSV", info.format)
    }

    @Test
    fun testParseColnectStampsSeriesAndYear() {
        val fileName = "en_stamps_csv_list_country_224-United_Kingdom_of_Great_Britain_Northern_Ireland_series_123-Definitives_year_1951.csv"
        val info = ImportFileNameParser.parse(fileName)

        assertEquals("Stamps", info.category)
        assertEquals("United Kingdom", info.country)
        assertEquals("Definitives (1951)", info.title)
        assertEquals("CSV", info.format)
    }

    @Test
    fun testParseColnectStampsYearWithMinorFlag() {
        val fileName = "en_stamps_csv_list_country_224-United_Kingdom_of_Great_Britain_Northern_Ireland_year_1900_csv_include_minor_true.csv"
        val info = ImportFileNameParser.parse(fileName)

        assertEquals("Stamps", info.category)
        assertEquals("United Kingdom", info.country)
        assertEquals("Year 1900", info.title)
        assertEquals("CSV", info.format)
    }
}
