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

package org.edranor.omnix.feature.reports.domain.dsl.emitters

import org.edranor.omnix.feature.reports.domain.dsl.OmnixReportAst

/**
 * Common contract for formatting and emitting an [OmnixReportAst] into a concrete medium.
 */
interface ReportEmitter<T> {
    /** Emits the provided [OmnixReportAst] into format [T]. */
    suspend fun emit(ast: OmnixReportAst): T
}

/**
 * Emitter producing formatted text or markup (HTML, CSV, Markdown, code components).
 */
interface StringReportEmitter : ReportEmitter<String>
