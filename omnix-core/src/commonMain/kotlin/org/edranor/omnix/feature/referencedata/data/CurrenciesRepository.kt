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
import kotlinx.coroutines.withContext
import org.edranor.omnix.database.Currency_rate
import org.edranor.omnix.database.OmnixDatabase
import org.edranor.omnix.feature.referencedata.domain.CurrencyModel
import org.edranor.omnix.feature.referencedata.domain.repository.CurrenciesRepository

typealias CurrenciesRepository = org.edranor.omnix.feature.referencedata.domain.repository.CurrenciesRepository

/**
 * Repository implementation for managing currency and exchange rate data in the database.
 */
class CurrenciesRepositoryImpl(
    private val database: OmnixDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val settingsRepository: org.edranor.omnix.domain.repository.SettingsRepository? = null,
) : CurrenciesRepository {
    private val queries = database.collectiblesQueries

    override fun getAllCurrencies(): Flow<List<CurrencyModel>> {
        return queries.getAllCurrencyRates()
            .asFlow()
            .mapToList(dispatcher)
            .map { list -> list.map { it.toDomainModel() } }
    }

    override fun getCurrencyByCode(code: String): Flow<CurrencyModel?> {
        return queries.getCurrencyRateByCode(code.trim().uppercase())
            .asFlow()
            .mapToOneOrNull(dispatcher)
            .map { it?.toDomainModel() }
    }

    override suspend fun upsertCurrency(
        currency: CurrencyModel,
        oldCode: String?,
    ) {
        withContext(dispatcher) {
            val upperNewCode = currency.code.trim().uppercase()
            val upperOldCode = oldCode?.trim()?.uppercase()

            queries.transaction {
                if (upperOldCode != null && upperOldCode != upperNewCode) {
                    val oldRecord = queries.getCurrencyRateByCode(upperOldCode).executeAsOneOrNull()
                    checkNotNull(oldRecord) { "Currency $upperOldCode not found" }

                    val targetExisting = queries.getCurrencyRateByCode(upperNewCode).executeAsOneOrNull()
                    check(targetExisting == null) { "Currency code $upperNewCode already exists" }

                    val shouldBeBase = currency.isBase || (oldRecord.is_base == 1L)
                    if (shouldBeBase) {
                        queries.clearBaseCurrency()
                    }

                    queries.insertCurrencyRate(
                        code = upperNewCode,
                        name = currency.name.trim(),
                        symbol = currency.symbol?.trim()?.takeIf { it.isNotBlank() },
                        rate_to_base = if (shouldBeBase) 1.0 else currency.rateToBase,
                        is_base = if (shouldBeBase) 1L else 0L,
                    )

                    queries.updateInventoryFinancialCurrency(currency = upperNewCode, currency_ = upperOldCode)
                    queries.updateInventoryFinancialOriginalCurrency(original_currency = upperNewCode, original_currency_ = upperOldCode)
                    database.valuationQueries.updateCatalogBaselineCurrency(newCurrency = upperNewCode, oldCurrency = upperOldCode)
                    queries.updateInventoryItemValuationHistoryCurrency(currency = upperNewCode, currency_ = upperOldCode)
                    queries.updatePortfolioSnapshotCurrency(currency = upperNewCode, currency_ = upperOldCode)
                    queries.updateCollectibleSetValuationCurrency(currency = upperNewCode, currency_ = upperOldCode)

                    queries.deleteCurrencyRate(upperOldCode)

                    if (settingsRepository?.defaultCurrency?.value == upperOldCode) {
                        settingsRepository.updateDefaultCurrency(upperNewCode)
                    }
                } else {
                    val existing = queries.getCurrencyRateByCode(upperNewCode).executeAsOneOrNull()
                    if (existing?.is_base == 1L && !currency.isBase) {
                        val otherBaseExists =
                            queries.getAllCurrencyRates().executeAsList().any { it.code != upperNewCode && it.is_base == 1L }
                        check(otherBaseExists) {
                            "Cannot unset base currency $upperNewCode. Designate another currency as base first."
                        }
                    }
                    if (currency.isBase) {
                        queries.clearBaseCurrency()
                        queries.insertCurrencyRate(
                            code = upperNewCode,
                            name = currency.name.trim(),
                            symbol = currency.symbol?.trim()?.takeIf { it.isNotBlank() },
                            rate_to_base = 1.0,
                            is_base = 1L,
                        )
                    } else {
                        queries.insertCurrencyRate(
                            code = upperNewCode,
                            name = currency.name.trim(),
                            symbol = currency.symbol?.trim()?.takeIf { it.isNotBlank() },
                            rate_to_base = currency.rateToBase,
                            is_base = 0L,
                        )
                    }
                }
            }
        }
    }

    override suspend fun deleteCurrency(code: String): Result<Unit> {
        return withContext(dispatcher) {
            val upperCode = code.trim().uppercase()
            val existing =
                queries.getCurrencyRateByCode(upperCode).executeAsOneOrNull()
                    ?: return@withContext Result.failure(IllegalArgumentException("Currency $upperCode does not exist"))

            if (existing.is_base == 1L) {
                return@withContext Result.failure(
                    IllegalStateException("Cannot delete base currency $upperCode. Designate another currency as base first."),
                )
            }

            val usageCount = queries.countInventoryItemsUsingCurrency(upperCode, upperCode).executeAsOne()
            if (usageCount > 0) {
                return@withContext Result.failure(
                    IllegalStateException("Cannot delete currency $upperCode because it is used by $usageCount inventory item(s)."),
                )
            }

            queries.deleteCurrencyRate(upperCode)
            Result.success(Unit)
        }
    }

    override suspend fun setBaseCurrency(code: String) {
        withContext(dispatcher) {
            val upperCode = code.trim().uppercase()
            queries.transaction {
                queries.clearBaseCurrency()
                queries.setBaseCurrency(upperCode)
            }
        }
    }

    override suspend fun updateExchangeRates(rates: Map<String, Double>): Int {
        return withContext(dispatcher) {
            queries.transactionWithResult {
                var updatedCount = 0
                for ((code, rate) in rates) {
                    val upperCode = code.trim().uppercase()
                    val existing = queries.getCurrencyRateByCode(upperCode).executeAsOneOrNull()
                    if (existing != null && existing.is_base == 0L) {
                        queries.updateCurrencyRateToBase(rate, upperCode)
                        updatedCount++
                    }
                }
                updatedCount
            }
        }
    }
}

/**
 * Converts a database [Currency_rate] entity to a domain [CurrencyModel].
 */
fun Currency_rate.toDomainModel(): CurrencyModel =
    CurrencyModel(
        code = code,
        name = name,
        symbol = symbol,
        rateToBase = rate_to_base,
        isBase = is_base == 1L,
        updatedAt = updated_at,
    )

/**
 * Factory function for creating a [CurrenciesRepository].
 */
fun CurrenciesRepository(
    database: OmnixDatabase,
    dispatcher: CoroutineDispatcher = Dispatchers.Default,
    settingsRepository: org.edranor.omnix.domain.repository.SettingsRepository? = null,
): CurrenciesRepository = CurrenciesRepositoryImpl(database, dispatcher, settingsRepository)
