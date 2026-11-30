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

package org.edranor.omnix.core.logging

/**
 * Unified logging utility for Omnix across common, desktop, and mobile targets.
 * Supports configurable log levels, tags, and exception logging.
 */
object OmnixLogger {
    /**
     * Log severity levels.
     */
    enum class Level {
        /** Verbose/debug level information. */
        DEBUG,

        /** Informational lifecycle messages. */
        INFO,

        /** Warning condition that did not abort operation. */
        WARN,

        /** Error condition resulting in failure or exception. */
        ERROR,
    }

    /**
     * Minimum level of log messages that will be emitted.
     */
    var minLevel: Level = Level.INFO

    /**
     * Global toggle for logging output.
     */
    var isEnabled: Boolean = true

    /**
     * Log a debug level message.
     *
     * @param tag Component or class emitting the log.
     * @param message Text description to log.
     */
    fun d(
        tag: String,
        message: String,
    ) {
        log(Level.DEBUG, tag, message, null)
    }

    /**
     * Log an informational message.
     *
     * @param tag Component or class emitting the log.
     * @param message Text description to log.
     */
    fun i(
        tag: String,
        message: String,
    ) {
        log(Level.INFO, tag, message, null)
    }

    /**
     * Log a warning message with an optional exception.
     *
     * @param tag Component or class emitting the log.
     * @param message Text description to log.
     * @param throwable Optional exception associated with warning.
     */
    fun w(
        tag: String,
        message: String,
        throwable: Throwable? = null,
    ) {
        log(Level.WARN, tag, message, throwable)
    }

    /**
     * Log an error message with an optional exception.
     *
     * @param tag Component or class emitting the log.
     * @param message Text description to log.
     * @param throwable Optional exception associated with error.
     */
    fun e(
        tag: String,
        message: String,
        throwable: Throwable? = null,
    ) {
        log(Level.ERROR, tag, message, throwable)
    }

    private fun log(
        level: Level,
        tag: String,
        message: String,
        throwable: Throwable?,
    ) {
        if (!isEnabled || level.ordinal < minLevel.ordinal) return
        val prefix = "[${level.name}] [$tag]"
        println("$prefix $message")
        throwable?.let { t ->
            val exMsg = t.message?.takeIf { it.isNotBlank() }?.let { ": $it" } ?: ""
            println("$prefix Exception: ${t::class.simpleName}$exMsg")
        }
    }
}
