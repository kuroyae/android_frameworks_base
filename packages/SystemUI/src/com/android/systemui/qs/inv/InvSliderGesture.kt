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

import kotlin.math.abs

/** Turns touches on a slider into values. Only dragging changes the value, not tapping. */
internal class InvSliderGesture(private val vertical: Boolean, private val touchSlop: Int) {

    private enum class State { IDLE, PRESSED, DRAGGING, LONG_PRESSED }

    private var state = State.IDLE
    private var downX = 0f
    private var downY = 0f
    private var startValue = 0f

    /** Whether the finger is down but has neither dragged nor long pressed the slider. */
    val isTap: Boolean
        get() = state == State.PRESSED

    fun down(x: Float, y: Float, value: Float) {
        state = State.PRESSED
        downX = x
        downY = y
        startValue = value
    }

    /** Returns the new value for a slider that is [span] pixels long, or null to keep it. */
    fun move(x: Float, y: Float, span: Int): Float? {
        if (state == State.PRESSED && (abs(x - downX) > touchSlop || abs(y - downY) > touchSlop)) {
            state = State.DRAGGING
        }
        return valueAt(x, y, span)
    }

    /** Returns the final value, or null if the slider was not dragged. */
    fun up(x: Float, y: Float, span: Int): Float? {
        val value = valueAt(x, y, span)
        state = State.IDLE
        return value
    }

    /** Returns whether the press counts as a long press. The rest of the gesture is ignored. */
    fun longPress(): Boolean {
        if (state != State.PRESSED) return false
        state = State.LONG_PRESSED
        return true
    }

    private fun valueAt(x: Float, y: Float, span: Int): Float? {
        if (state != State.DRAGGING) return null
        val distance = if (vertical) downY - y else x - downX
        return (startValue + distance / span).coerceIn(0f, 1f)
    }
}
