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

package org.edranor.omnix.core.utils

/**
 * Indicates whether the host platform supports executing local child processes / external plugins
 * (e.g. Python, Node.js scripts via stdin/stdout IPC).
 * True on JVM Desktop (macOS, Linux, Windows), false on mobile/sandboxed platforms (iOS, iPadOS, Android).
 */
expect val supportsLocalPlugins: Boolean

/**
 * Indicates whether the host platform supports running the embedded local HTTP API server.
 * True on JVM Desktop, false on mobile/sandboxed platforms (iOS, iPadOS, Android).
 */
expect val supportsLocalApiServer: Boolean
