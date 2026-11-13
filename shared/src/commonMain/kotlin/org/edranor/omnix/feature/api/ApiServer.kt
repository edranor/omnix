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

package org.edranor.omnix.feature.api

import kotlinx.coroutines.flow.StateFlow

/**
 * Lifecycle execution states of the embedded local API server.
 */
enum class ApiServerStatus {
    /** The server is offline and not listening for connections. */
    STOPPED,

    /** The server is actively running and listening for inbound requests. */
    RUNNING,

    /** The server failed to start (e.g. port conflict or binding error). */
    ERROR,
}

/**
 * Service contract for the embedded local HTTP server running inside Omnix.
 * Allows external tools (such as the Chrome Clipper, mobile camera, or automation scripts)
 * to communicate directly with Omnix.
 */
interface ApiServer {
    /** Observable lifecycle state of the server. */
    val status: StateFlow<ApiServerStatus>

    /** The port number the server is currently bound to, or the configured target port. */
    val boundPort: StateFlow<Int>

    /** Detailed error description if the server entered an [ApiServerStatus.ERROR] state. */
    val lastError: StateFlow<String?>

    /**
     * Resolves the primary local network IPv4 address (e.g. 192.168.1.100) for mobile LAN pairing,
     * or null if unavailable / loopback only.
     */
    val localIpAddress: String? get() = null

    /**
     * Lists all candidate non-loopback local network IPv4 addresses available on this host,
     * ordered by likelihood for LAN phone pairing.
     */
    val availableLanIpAddresses: List<String> get() = listOfNotNull(localIpAddress)

    /**
     * Starts listening on the specified port.
     *
     * @param port Target TCP port to bind to (e.g. 8765).
     * @return True if started successfully, false if an error occurred.
     */
    fun start(port: Int): Boolean

    /**
     * Stops the running server and frees the bound port.
     */
    fun stop()

    /**
     * Restarts the server, typically after a port change or configuration update.
     *
     * @param port New or updated TCP port number.
     * @return True if restarted successfully, false if an error occurred.
     */
    fun restart(port: Int): Boolean {
        stop()
        return start(port)
    }

    /**
     * Generates a short-lived sync pairing token, or null if sync is unsupported.
     *
     * @param validitySeconds The number of seconds the token remains valid.
     * @return Generated pairing token string, or null if sync pairing is unavailable.
     */
    fun generateSyncToken(validitySeconds: Long = 600): String? = null
}
