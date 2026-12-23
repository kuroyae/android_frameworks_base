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

import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicReference

/**
 * Writes values on [executor], skipping those that were replaced before their turn. The last
 * submitted value is always written.
 */
internal class InvLatestWriter<T : Any>(
    private val executor: Executor,
    private val write: (T) -> Unit
) {
    private val pending = AtomicReference<T?>(null)

    fun submit(value: T) {
        // A value that is still pending already has a task, which will pick up this one instead.
        if (pending.getAndSet(value) != null) return
        executor.execute {
            val latest = pending.getAndSet(null) ?: return@execute
            try {
                write(latest)
            } catch (_: Throwable) {
            }
        }
    }
}
