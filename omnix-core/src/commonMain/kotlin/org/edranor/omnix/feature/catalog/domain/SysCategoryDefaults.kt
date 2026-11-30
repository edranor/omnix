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

import kotlinx.coroutines.runBlocking
import org.edranor.omnix.core.resources.BundledResources

/**
 * Built-in factory category layout blueprints providing default table, card, gallery,
 * and form layouts for Stamps, Coins, Banknotes, and Generic collectibles.
 *
 * Layout files are stored in composeResources/files/blueprints/ and loaded dynamically at runtime.
 */
object SysCategoryDefaults {
    private fun loadBlueprint(filename: String): String =
        runBlocking {
            BundledResources.readBytes("files/blueprints/$filename").decodeToString()
        }

    val GENERIC_LAYOUTS: String by lazy { loadBlueprint("generic_layouts.json") }
    val COINS_LAYOUT_BLUEPRINTS: String by lazy { loadBlueprint("coins_layouts.json") }
    val STAMPS_LAYOUT_BLUEPRINTS: String by lazy { loadBlueprint("stamps_layouts.json") }
    val BANKNOTES_LAYOUT_BLUEPRINTS: String by lazy { loadBlueprint("banknotes_layouts.json") }

    val FACTORY_LAYOUT_BLUEPRINTS: Map<String, String> by lazy {
        mapOf(
            "coins" to COINS_LAYOUT_BLUEPRINTS,
            "stamps" to STAMPS_LAYOUT_BLUEPRINTS,
            "banknotes" to BANKNOTES_LAYOUT_BLUEPRINTS,
            "generic" to GENERIC_LAYOUTS,
        )
    }
}
