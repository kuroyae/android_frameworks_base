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
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4

@SmallTest
@RunWith(JUnit4::class)
class InvUserCacheTest : SysuiTestCase() {

    private val cache = InvUserCache<String>()
    private var loads = 0

    private fun read(userId: Int) = cache.get(userId) { "user$userId#${++loads}" }

    @Test
    fun repeatedReads_loadOnce() {
        read(0)
        read(0)
        assertEquals("user0#1", read(0))
    }

    @Test
    fun otherUser_loadsAgain() {
        read(0)
        assertEquals("user10#2", read(10))
    }

    @Test
    fun invalidate_loadsAgain() {
        read(0)
        cache.invalidate()
        assertEquals("user0#2", read(0))
    }

    @Test
    fun update_changesCachedValueWithoutLoading() {
        read(0)
        cache.update { "$it!" }
        assertEquals("user0#1!", read(0))
    }

    @Test
    fun updateBeforeFirstRead_keepsLoading() {
        cache.update { "$it!" }
        assertEquals("user0#1", read(0))
    }
}
