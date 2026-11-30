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

package org.edranor.omnix.feature.referencedata.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CertificationServiceModelTest {
    @Test
    fun testBuildVerificationUrl_withPlaceholder() {
        val service =
            CertificationServiceModel(
                code = "PSA",
                name = "Professional Sports Authenticator",
                verificationUrlPattern = "https://www.psacard.com/cert/{certNumber}",
            )
        val url = service.buildVerificationUrl("12345678")
        assertEquals("https://www.psacard.com/cert/12345678", url)
    }

    @Test
    fun testBuildVerificationUrl_withQueryParamPlaceholder() {
        val service =
            CertificationServiceModel(
                code = "ANACS",
                name = "American Numismatic Association Certification Service",
                verificationUrlPattern = "https://www.anacs.com/verify-cert/?certNumber={certNumber}",
            )
        val url = service.buildVerificationUrl("998877")
        assertEquals("https://www.anacs.com/verify-cert/?certNumber=998877", url)
    }

    @Test
    fun testBuildVerificationUrl_trailingSlashFallback() {
        val service =
            CertificationServiceModel(
                code = "CUSTOM",
                name = "Custom Grading",
                verificationUrlPattern = "https://example.com/lookup/",
            )
        val url = service.buildVerificationUrl("ABC123")
        assertEquals("https://example.com/lookup/ABC123", url)
    }

    @Test
    fun testBuildVerificationUrl_blankCertNumberReturnsNull() {
        val service =
            CertificationServiceModel(
                code = "PSA",
                name = "PSA",
                verificationUrlPattern = "https://www.psacard.com/cert/{certNumber}",
            )
        assertNull(service.buildVerificationUrl(""))
        assertNull(service.buildVerificationUrl("   "))
    }

    @Test
    fun testBuildVerificationUrl_nullOrBlankPatternReturnsNull() {
        val serviceNoPattern =
            CertificationServiceModel(
                code = "PSA",
                name = "PSA",
                verificationUrlPattern = null,
            )
        assertNull(serviceNoPattern.buildVerificationUrl("12345"))

        val serviceBlankPattern =
            CertificationServiceModel(
                code = "PSA",
                name = "PSA",
                verificationUrlPattern = "  ",
            )
        assertNull(serviceBlankPattern.buildVerificationUrl("12345"))
    }
}
