/*
 * Copyright (C) 2026 ArrowOS-T
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.systemui.qs.inv

/**
 * Decides how the Extended QS layout and the QSTileHost tile list follow each other.
 *
 * Tiles that appear in the host (tile requests from apps, auto-added tiles, adb) are imported into
 * the panel. Everything else follows the panel, because that is what the user sees and edits.
 */
internal object InvHostTileSync {

    /** Tiles that the panel shows as controls instead of regular tiles. */
    private val CONTROL_SPECS = setOf("internet", "bt", "wifi")

    fun isControlSpec(spec: String): Boolean = spec.trim() in CONTROL_SPECS

    /**
     * Returns the tiles added to [host] since [lastHost] that [panel] does not show yet. Without a
     * [lastHost] there is no way to tell an added tile from one the user removed from the panel, so
     * nothing is imported.
     */
    fun tilesToImport(
        lastHost: List<String>?,
        host: List<String>,
        panel: Set<String>
    ): List<String> {
        if (lastHost == null) return emptyList()
        return host.filter { it !in lastHost && it !in panel && !isControlSpec(it) }
    }

    /**
     * Returns the list to store in the host, or null if there is nothing to store. The host drops
     * tiles that are not available, so a [panel] equal to [lastPushed] is never sent twice.
     */
    fun tilesToPush(
        host: List<String>,
        panel: List<String>,
        lastPushed: List<String>? = null
    ): List<String>? = panel.takeIf { it.isNotEmpty() && it != host && it != lastPushed }
}
