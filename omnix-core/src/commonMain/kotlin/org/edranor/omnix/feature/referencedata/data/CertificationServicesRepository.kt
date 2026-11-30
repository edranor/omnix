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

package org.edranor.omnix.feature.referencedata.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.edranor.omnix.core.resources.BundledResources
import org.edranor.omnix.core.serialization.AppJson
import org.edranor.omnix.database.Certification_service
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.referencedata.domain.CertificationServiceModel
import org.edranor.omnix.feature.referencedata.domain.repository.CertificationServicesRepository

typealias CertificationServicesRepository = org.edranor.omnix.feature.referencedata.domain.repository.CertificationServicesRepository

/**
 * Implementation of [CertificationServicesRepository] backed by SQLDelight database.
 */
class CertificationServicesRepositoryImpl(
    private val database: OmnixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) : CertificationServicesRepository {
    private val queries = database.collectiblesQueries

    override fun getAllCertificationServices(): Flow<List<CertificationServiceModel>> {
        return queries.getAllCertificationServices()
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    override fun getCertificationServicesForCategory(categoryId: String?): Flow<List<CertificationServiceModel>> {
        return if (categoryId.isNullOrBlank()) {
            getAllCertificationServices()
        } else {
            queries.getCertificationServicesByCategoryId(categoryId)
                .asFlow()
                .mapToList(dispatcher)
                .map { list -> list.map { it.toDomainModel() } }
        }
    }

    override fun getCertificationServiceByCode(code: String): Flow<CertificationServiceModel?> {
        return queries.getCertificationServiceByCode(code.trim().uppercase())
            .asFlow()
            .mapToOneOrNull(dispatcher)
            .map { it?.toDomainModel() }
    }

    override suspend fun upsertCertificationService(service: CertificationServiceModel) {
        withContext(dispatcher) {
            val resolvedCategoryId =
                service.categoryId?.trim()?.takeIf { it.isNotBlank() }
                    ?: service.categoryCode?.trim()?.takeIf { it.isNotBlank() }?.let { code ->
                        queries.getCategoryByCode(code).executeAsOneOrNull()?.id
                            ?: queries.getCategoryByCodeOrName(code).executeAsOneOrNull()?.id
                    }
            queries.insertCertificationService(
                code = service.code.trim().uppercase(),
                name = service.name.trim(),
                category_id = resolvedCategoryId,
                website_url = service.websiteUrl?.trim()?.takeIf { it.isNotBlank() },
                verification_url_pattern = service.verificationUrlPattern?.trim()?.takeIf { it.isNotBlank() },
            )
        }
    }

    override suspend fun deleteCertificationService(code: String): Result<Unit> {
        return withContext(dispatcher) {
            val upperCode = code.trim().uppercase()
            val usageCount = queries.countCertificationServiceUsages(upperCode).executeAsOne()
            if (usageCount > 0L) {
                return@withContext Result.failure(
                    IllegalStateException(
                        "Cannot delete certification service $upperCode because it is used by $usageCount inventory item(s).",
                    ),
                )
            }
            queries.deleteCertificationService(upperCode)
            Result.success(Unit)
        }
    }

    override suspend fun seedDefaultsIfEmpty() {
        withContext(dispatcher) {
            queries.transaction {
                val existingServices = queries.getAllCertificationServices().executeAsList()
                val existingMap = existingServices.associateBy { it.code.uppercase() }
                DEFAULT_SERVICES.forEach { service ->
                    val upperCode = service.code.uppercase()
                    val existing = existingMap[upperCode]
                    val resolvedCategoryId =
                        service.categoryId?.trim()?.takeIf { it.isNotBlank() }
                            ?: service.categoryCode?.trim()?.takeIf { it.isNotBlank() }?.let { code ->
                                queries.getCategoryByCode(code).executeAsOneOrNull()?.id
                                    ?: queries.getCategoryByCodeOrName(code).executeAsOneOrNull()?.id
                            }

                    if (existing == null) {
                        queries.insertCertificationService(
                            code = service.code,
                            name = service.name,
                            category_id = resolvedCategoryId,
                            website_url = service.websiteUrl,
                            verification_url_pattern = service.verificationUrlPattern,
                        )
                    } else if (existing.category_id == null && resolvedCategoryId != null) {
                        queries.insertCertificationService(
                            code = existing.code,
                            name = existing.name,
                            category_id = resolvedCategoryId,
                            website_url = existing.website_url,
                            verification_url_pattern = existing.verification_url_pattern,
                        )
                    }
                }
            }
        }
    }

    companion object {
        private val json = AppJson

        /**
         * Reads the raw JSON content of the built-in certification services resource.
         */
        fun loadCertificationServicesJson(): String =
            runBlocking {
                BundledResources.readBytes("files/reference_data/certification_services.json").decodeToString()
            }

        /**
         * Parses certification services JSON string, falling back to [FALLBACK_DEFAULT_SERVICES] if malformed or blank.
         */
        fun parseCertificationServicesJson(jsonContent: String): List<CertificationServiceModel> =
            try {
                if (jsonContent.isBlank()) {
                    FALLBACK_DEFAULT_SERVICES
                } else {
                    json.decodeFromString<List<CertificationServiceModel>>(jsonContent)
                }
            } catch (_: Exception) {
                FALLBACK_DEFAULT_SERVICES
            }

        /**
         * Default certification services loaded dynamically from composeResources, falling back to static definitions.
         */
        val DEFAULT_SERVICES: List<CertificationServiceModel> by lazy {
            try {
                parseCertificationServicesJson(loadCertificationServicesJson())
            } catch (_: Exception) {
                FALLBACK_DEFAULT_SERVICES
            }
        }

        val FALLBACK_DEFAULT_SERVICES: List<CertificationServiceModel> =
            listOf(
                CertificationServiceModel(
                    code = "PSA",
                    name = "Professional Sports Authenticator",
                    categoryCode = "trading_cards",
                    websiteUrl = "https://www.psacard.com",
                    verificationUrlPattern = "https://www.psacard.com/cert/{certNumber}",
                ),
                CertificationServiceModel(
                    code = "PCGS",
                    name = "Professional Coin Grading Service",
                    categoryCode = "coins",
                    websiteUrl = "https://www.pcgs.com",
                    verificationUrlPattern = "https://www.pcgs.com/cert/{certNumber}",
                ),
                CertificationServiceModel(
                    code = "NGC",
                    name = "Numismatic Guaranty Company",
                    categoryCode = "coins",
                    websiteUrl = "https://www.ngccoin.com",
                    verificationUrlPattern = "https://www.ngccoin.com/certlookup/{certNumber}",
                ),
                CertificationServiceModel(
                    code = "PMG",
                    name = "Paper Money Guaranty",
                    categoryCode = "banknotes",
                    websiteUrl = "https://www.pmgnotes.com",
                    verificationUrlPattern = "https://www.pmgnotes.com/certlookup/{certNumber}",
                ),
                CertificationServiceModel(
                    code = "CGC",
                    name = "Certified Guaranty Company",
                    categoryCode = "comics",
                    websiteUrl = "https://www.cgccomics.com",
                    verificationUrlPattern = "https://www.cgccomics.com/certlookup/{certNumber}",
                ),
                CertificationServiceModel(
                    code = "ANACS",
                    name = "American Numismatic Association Certification Service",
                    categoryCode = "coins",
                    websiteUrl = "https://www.anacs.com",
                    verificationUrlPattern = "https://www.anacs.com/verify-cert/?certNumber={certNumber}",
                ),
                CertificationServiceModel(
                    code = "CAC",
                    name = "Certified Acceptance Corporation",
                    categoryCode = "coins",
                    websiteUrl = "https://www.cacgrading.com",
                    verificationUrlPattern = "https://www.cacgrading.com/cert-lookup?cert={certNumber}",
                ),
                CertificationServiceModel(
                    code = "SGC",
                    name = "Sportscard Guaranty Corporation",
                    categoryCode = "trading_cards",
                    websiteUrl = "https://www.gosgc.com",
                    verificationUrlPattern = "https://www.gosgc.com/cert-code-lookup?certNumber={certNumber}",
                ),
                CertificationServiceModel(
                    code = "ACE",
                    name = "Ace Grading",
                    categoryCode = "trading_cards",
                    websiteUrl = "https://acegrading.com",
                    verificationUrlPattern = "https://acegrading.com/lookup/{certNumber}",
                ),
                CertificationServiceModel(
                    code = "LCGS",
                    name = "London Coin Grading Service",
                    categoryCode = "coins",
                    websiteUrl = "https://www.coingrading.co.uk",
                    verificationUrlPattern = "https://www.coingrading.co.uk/cert/{certNumber}",
                ),
                CertificationServiceModel(
                    code = "BPA",
                    name = "British Philatelic Association",
                    categoryCode = "stamps",
                    websiteUrl = "https://www.bpaexpertising.com",
                    verificationUrlPattern = "https://www.bpaexpertising.com/certificate/{certNumber}",
                ),
                CertificationServiceModel(
                    code = "RPSL",
                    name = "Royal Philatelic Society London",
                    categoryCode = "stamps",
                    websiteUrl = "https://www.rpsl.org.uk",
                    verificationUrlPattern = "https://www.rpsl.org.uk/expertising/{certNumber}",
                ),
                CertificationServiceModel(
                    code = "MGC",
                    name = "Majestic Grading Company",
                    categoryCode = "trading_cards",
                    websiteUrl = "https://majesticgrading.co.uk",
                    verificationUrlPattern = "https://majesticgrading.co.uk/verify/{certNumber}",
                ),
                CertificationServiceModel(
                    code = "TRM",
                    name = "The Royal Mint Collector Services",
                    categoryCode = "coins",
                    websiteUrl = "https://www.royalmint.com/collector-services/authentication/",
                    verificationUrlPattern = "https://www.royalmint.com",
                ),
            )
    }
}

/**
 * Extension mapper from DB [Certification_service] to domain [CertificationServiceModel].
 */
fun Certification_service.toDomainModel(): CertificationServiceModel {
    return CertificationServiceModel(
        code = code,
        name = name,
        categoryId = category_id,
        websiteUrl = website_url,
        verificationUrlPattern = verification_url_pattern,
    )
}
