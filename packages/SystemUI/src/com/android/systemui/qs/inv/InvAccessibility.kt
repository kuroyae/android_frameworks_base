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

import kotlin.math.roundToInt

/** Helpers for what Extended QS reports to accessibility services. */
internal object InvAccessibility {

    /** Moves [current], a fraction of a range with [steps] steps, to the next or previous step. */
    fun step(current: Float, steps: Int, forward: Boolean): Float {
        val next = (current * steps).roundToInt() + if (forward) 1 else -1
        return next.coerceIn(0, steps) / steps.toFloat()
    }

    /** Joins the parts of a description, leaving out blank and repeated ones. */
    fun describe(vararg parts: CharSequence?): String =
        parts.mapNotNull { it?.toString()?.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .joinToString()
}
