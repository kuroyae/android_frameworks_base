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

import androidx.test.filters.SmallTest
import com.android.systemui.SysuiTestCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4

@SmallTest
@RunWith(JUnit4::class)
class InvHostTileSyncTest : SysuiTestCase() {

    @Test
    fun tileAddedToHost_isImported() {
        assertEquals(
            listOf("custom(a/.B)"),
            InvHostTileSync.tilesToImport(
                lastHost = listOf("bt", "dnd"),
                host = listOf("bt", "dnd", "custom(a/.B)"),
                panel = setOf("dnd")
            )
        )
    }

    @Test
    fun hostTileUserRemovedFromPanel_isNotImportedAgain() {
        assertEquals(
            emptyList<String>(),
            InvHostTileSync.tilesToImport(
                lastHost = listOf("dnd", "cast"),
                host = listOf("dnd", "cast"),
                panel = setOf("dnd")
            )
        )
    }

    @Test
    fun addedTileAlreadyInPanel_isNotDuplicated() {
        assertEquals(
            emptyList<String>(),
            InvHostTileSync.tilesToImport(listOf("dnd"), listOf("dnd", "dark"), setOf("dnd", "dark"))
        )
    }

    @Test
    fun connectivityTilesCoveredByControls_areNotImported() {
        assertEquals(
            emptyList<String>(),
            InvHostTileSync.tilesToImport(
                listOf("dnd"), listOf("dnd", "internet", "bt", "wifi"), setOf("dnd")
            )
        )
    }

    @Test
    fun firstSync_panelWinsOverHost() {
        assertEquals(
            emptyList<String>(),
            InvHostTileSync.tilesToImport(null, listOf("dnd", "cast"), setOf("dnd"))
        )
        assertEquals(
            listOf("dnd", "dark"),
            InvHostTileSync.tilesToPush(listOf("dnd", "cast"), listOf("dnd", "dark"))
        )
    }

    @Test
    fun hostAlreadyMatches_nothingPushed() {
        assertNull(InvHostTileSync.tilesToPush(listOf("bt", "dnd"), listOf("bt", "dnd")))
    }

    @Test
    fun panelWithoutHostTiles_neverPushesEmptyList() {
        // An empty setting makes QSTileHost restore its defaults.
        assertNull(InvHostTileSync.tilesToPush(listOf("dnd"), emptyList()))
    }

    @Test
    fun tileDroppedByHostAsUnavailable_isNotPushedAgain() {
        assertNull(
            InvHostTileSync.tilesToPush(
                host = listOf("dnd"),
                panel = listOf("dnd", "work"),
                lastPushed = listOf("dnd", "work")
            )
        )
    }

    @Test
    fun panelEditedAfterLastPush_isPushed() {
        assertEquals(
            listOf("dark", "dnd"),
            InvHostTileSync.tilesToPush(
                host = listOf("dnd", "dark"),
                panel = listOf("dark", "dnd"),
                lastPushed = listOf("dnd", "dark")
            )
        )
    }
}
