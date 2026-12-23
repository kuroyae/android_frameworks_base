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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4

@SmallTest
@RunWith(JUnit4::class)
class InvSliderGestureTest : SysuiTestCase() {

    private val vertical = InvSliderGesture(vertical = true, touchSlop = 8)
    private val horizontal = InvSliderGesture(vertical = false, touchSlop = 8)

    @Test
    fun tap_keepsValue() {
        vertical.down(10f, 20f, 0.5f)
        assertNull(vertical.up(10f, 22f, 100))
    }

    @Test
    fun isTap_untilDraggedLongPressedOrReleased() {
        assertFalse(vertical.isTap)
        vertical.down(10f, 80f, 0.5f)
        assertTrue(vertical.isTap)
        vertical.move(10f, 78f, 100)
        assertTrue(vertical.isTap)
        vertical.move(10f, 60f, 100)
        assertFalse(vertical.isTap)

        vertical.down(10f, 80f, 0.5f)
        vertical.longPress()
        assertFalse(vertical.isTap)

        vertical.down(10f, 80f, 0.5f)
        vertical.up(10f, 80f, 100)
        assertFalse(vertical.isTap)
    }

    @Test
    fun drag_isRelativeToStartValue() {
        vertical.down(10f, 80f, 0.5f)
        assertEquals(0.7f, vertical.move(10f, 60f, 100)!!, DELTA)
        assertEquals(0.8f, vertical.up(10f, 50f, 100)!!, DELTA)

        horizontal.down(10f, 10f, 0.5f)
        assertEquals(0.3f, horizontal.move(-10f, 10f, 100)!!, DELTA)
    }

    @Test
    fun drag_staysInRange() {
        vertical.down(10f, 80f, 0.5f)
        assertEquals(1f, vertical.move(10f, -500f, 100)!!, DELTA)
    }

    @Test
    fun moveWithinSlop_isIgnored() {
        vertical.down(10f, 80f, 0.5f)
        assertNull(vertical.move(14f, 76f, 100))
    }

    @Test
    fun longPress_thenDragging_doesNotChangeValue() {
        vertical.down(10f, 80f, 0.5f)
        assertTrue(vertical.longPress())
        assertNull(vertical.move(10f, 20f, 100))
        assertNull(vertical.up(10f, 20f, 100))
    }

    @Test
    fun longPress_isRejectedWhileDragging() {
        vertical.down(10f, 80f, 0.5f)
        vertical.move(10f, 60f, 100)
        assertFalse(vertical.longPress())
    }

    @Test
    fun nextGestureAfterLongPress_works() {
        vertical.down(10f, 80f, 0.5f)
        vertical.longPress()
        vertical.up(10f, 80f, 100)
        vertical.down(10f, 80f, 0.5f)
        assertEquals(0.7f, vertical.move(10f, 60f, 100)!!, DELTA)
    }

    @Test
    fun longPress_isRejectedAfterRelease() {
        vertical.down(10f, 80f, 0.5f)
        vertical.up(10f, 80f, 100)
        assertFalse(vertical.longPress())
    }

    @Test
    fun moveWithoutDown_isIgnored() {
        assertNull(vertical.move(10f, 60f, 100))
        assertNull(vertical.up(10f, 60f, 100))
    }

    private companion object {
        const val DELTA = 0.0001f
    }
}
