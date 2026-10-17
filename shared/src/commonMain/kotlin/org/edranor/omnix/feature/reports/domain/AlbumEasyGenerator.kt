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

package org.edranor.omnix.feature.reports.domain

import kotlinx.coroutines.flow.first
import org.edranor.omnix.core.utils.BuiltInTemplates
import org.edranor.omnix.feature.catalog.domain.ReferenceItemModel
import org.edranor.omnix.feature.catalog.domain.repository.ReferenceItemsRepository
import org.edranor.omnix.feature.reports.domain.dsl.AlbumEasyAstEmitter
import org.edranor.omnix.feature.reports.domain.dsl.OmnixAlbumAst
import org.edranor.omnix.feature.reports.domain.dsl.OmnixAstBuilder

/**
 * Generator responsible for building canonical [OmnixAlbumAst] trees from page sets/pages
 * using the Omnix Page DSL (`[OmnixAstBuilder]`) and emitting AlbumEasy 4.x `.txt` files
 * (`[AlbumEasyAstEmitter]`).
 *
 * @param referenceItemsRepository Repository for looking up item dimensions and titles.
 * @param settingsRepository Optional settings repository for retrieving custom fonts.
 */
class AlbumEasyGenerator(
    private val referenceItemsRepository: ReferenceItemsRepository,
    private val settingsRepository: org.edranor.omnix.domain.repository.SettingsRepository? = null,
) {
    /**
     * Secondary constructor preserving source compatibility with callers passing a [org.edranor.omnix.core.utils.TemplateEngine].
     */
    constructor(
        referenceItemsRepository: ReferenceItemsRepository,
        @Suppress("UNUSED_PARAMETER") templateEngine: org.edranor.omnix.core.utils.TemplateEngine?,
        settingsRepository: org.edranor.omnix.domain.repository.SettingsRepository? = null,
    ) : this(referenceItemsRepository, settingsRepository)

    private val astBuilder = OmnixAstBuilder()
    private val astEmitter = AlbumEasyAstEmitter()

    /**
     * Evaluates an Omnix Page DSL template against [pageSet] and [pages] to produce the canonical [OmnixAlbumAst].
     */
    suspend fun buildAst(
        pageSet: PageSetModel,
        pages: List<Pair<PageModel, List<PageElementModel>>>,
        templateContent: String = BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE,
        customFonts: List<AlbumEasyCustomFont>? = null,
        resolvedImagePaths: Map<String, String> = emptyMap(),
        sampleReferenceItems: Map<String, ReferenceItemModel> = emptyMap(),
    ): OmnixAlbumAst {
        val allIds =
            pages
                .flatMap { it.second }
                .mapNotNull { it.referenceItemId }
                .filter { it !in sampleReferenceItems.keys }
                .distinct()
        val refItemsById =
            if (allIds.isNotEmpty()) {
                val map = mutableMapOf<String, ReferenceItemModel>()
                for (chunk in allIds.chunked(450)) {
                    for (item in referenceItemsRepository.getReferenceItemsByIds(chunk).first()) {
                        map[item.id] = item
                    }
                }
                map.putAll(sampleReferenceItems)
                map
            } else {
                sampleReferenceItems
            }

        val effectiveCustomFonts = customFonts ?: settingsRepository?.albumEasyCustomFonts?.value ?: emptyList()
        val effectiveTemplate = templateContent.ifBlank { BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE }

        return astBuilder.buildFromPageSet(
            pageSet = pageSet,
            pages = pages,
            referenceItems = refItemsById,
            templateContent = effectiveTemplate,
            customFonts = effectiveCustomFonts,
            resolvedImagePaths = resolvedImagePaths,
        )
    }

    /**
     * Generates the AlbumEasy 4.x `.txt` content from [pageSet], [pages], and [templateContent].
     */
    suspend fun generateContent(
        pageSet: PageSetModel,
        pages: List<Pair<PageModel, List<PageElementModel>>>,
        templateContent: String = BuiltInTemplates.FACTORY_DEFAULT_TEMPLATE,
        customFonts: List<AlbumEasyCustomFont>? = null,
        sampleReferenceItems: Map<String, ReferenceItemModel> = emptyMap(),
    ): String {
        val ast =
            buildAst(
                pageSet = pageSet,
                pages = pages,
                templateContent = templateContent,
                customFonts = customFonts,
                sampleReferenceItems = sampleReferenceItems,
            )
        return astEmitter.emit(ast)
    }
}

/**
 * Wraps text inside a stamp or image border if any line approaches the border.
 */
internal fun wrapBoxText(
    text: String,
    boxWidthMm: Double,
    fontSizePt: Double = 8.0,
    minMarginMm: Double = 2.5,
    newline: String = "\\n",
): String {
    if (text.isBlank() || boxWidthMm <= 0.0) return text
    val wrapped =
        AlbumEasyAstEmitter.wrapInsideTextForBox(
            text = text.replace("\\n", "\n"),
            boxWidthMm = boxWidthMm,
            fontSizePt = fontSizePt,
            minMarginMm = minMarginMm,
        )
    return if (newline == "\n") wrapped else wrapped.replace("\n", newline)
}
