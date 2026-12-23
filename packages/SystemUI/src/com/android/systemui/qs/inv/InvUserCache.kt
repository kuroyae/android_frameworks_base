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

/** Holds one value that belongs to a user, so hot paths do not have to query it again. */
internal class InvUserCache<T : Any> {

    private class Entry<T>(val userId: Int, val value: T)

    @Volatile
    private var entry: Entry<T>? = null

    /** Returns the cached value of [userId], calling [load] if there is none. */
    fun get(userId: Int, load: () -> T): T {
        entry?.let { if (it.userId == userId) return it.value }
        // Load under the lock, so that invalidate() cannot be lost to a load that began earlier.
        return synchronized(this) {
            val current = entry
            if (current != null && current.userId == userId) {
                current.value
            } else {
                load().also { entry = Entry(userId, it) }
            }
        }
    }

    @Synchronized
    fun invalidate() {
        entry = null
    }

    /** Changes the cached value, if there is one. */
    @Synchronized
    fun update(change: (T) -> T) {
        entry = entry?.let { Entry(it.userId, change(it.value)) }
    }
}
