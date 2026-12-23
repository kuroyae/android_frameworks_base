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
class InvAccessibilityTest : SysuiTestCase() {

    @Test
    fun step_movesByOneStep() {
        assertEquals(0.55f, InvAccessibility.step(0.5f, 20, forward = true), DELTA)
        assertEquals(0.45f, InvAccessibility.step(0.5f, 20, forward = false), DELTA)
    }

    @Test
    fun step_staysInRange() {
        assertEquals(1f, InvAccessibility.step(0.98f, 20, forward = true), DELTA)
        assertEquals(0f, InvAccessibility.step(0.02f, 20, forward = false), DELTA)
    }

    @Test
    fun step_landsOnVolumeLevels() {
        // 7 of 15, read back slightly off.
        assertEquals(8 / 15f, InvAccessibility.step(0.4666f, 15, forward = true), DELTA)
    }

    @Test
    fun describe_skipsBlankAndRepeatedParts() {
        assertEquals("Internet, Home", InvAccessibility.describe("Internet", null, " ", "Home"))
        assertEquals("Bluetooth", InvAccessibility.describe("Bluetooth", "Bluetooth"))
    }

    private companion object {
        const val DELTA = 0.0001f
    }
}
