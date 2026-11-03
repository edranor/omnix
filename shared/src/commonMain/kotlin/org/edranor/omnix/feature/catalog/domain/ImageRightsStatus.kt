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

/**
 * Indicates legal ownership and copyright provenance for an image asset.
 */
enum class ImageRightsStatus(val code: String, val displayName: String) {
    /** The image was created/photographed by the seller and is clear for public/commercial distribution (e.g. eBay). */
    OWNED("OWNED", "Seller-Owned / Self-Captured"),

    /** The image is from a third-party source (e.g. Colnect, web scrape) with potential copyright restrictions. */
    THIRD_PARTY_RESTRICTED("THIRD_PARTY_RESTRICTED", "Third-Party Copyrighted"),

    /** The image is confirmed public domain. */
    PUBLIC_DOMAIN("PUBLIC_DOMAIN", "Public Domain"),
    ;

    companion object {
        fun fromCode(code: String?): ImageRightsStatus =
            when (code?.uppercase()) {
                "THIRD_PARTY_RESTRICTED", "RESTRICTED", "COPYRIGHTED" -> THIRD_PARTY_RESTRICTED
                "PUBLIC_DOMAIN" -> PUBLIC_DOMAIN
                else -> OWNED
            }
    }
}
