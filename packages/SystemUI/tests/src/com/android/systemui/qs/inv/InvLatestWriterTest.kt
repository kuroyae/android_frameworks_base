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
import java.util.concurrent.Executor
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.JUnit4

@SmallTest
@RunWith(JUnit4::class)
class InvLatestWriterTest : SysuiTestCase() {

    private val tasks = ArrayDeque<Runnable>()
    private val written = mutableListOf<Int>()

    private fun runTasks() {
        while (tasks.isNotEmpty()) tasks.removeFirst().run()
    }

    @Test
    fun pendingValues_areReplacedByLatest() {
        val writer = InvLatestWriter<Int>(Executor { tasks.add(it) }) { written.add(it) }
        writer.submit(1)
        writer.submit(2)
        writer.submit(3)
        assertEquals(1, tasks.size)
        runTasks()
        assertEquals(listOf(3), written)
    }

    @Test
    fun valueSubmittedDuringWrite_isWritten() {
        lateinit var writer: InvLatestWriter<Int>
        writer = InvLatestWriter(Executor { tasks.add(it) }) {
            written.add(it)
            if (it == 1) writer.submit(2)
        }
        writer.submit(1)
        runTasks()
        assertEquals(listOf(1, 2), written)
    }

    @Test
    fun failedWrite_doesNotBlockLaterOnes() {
        val writer = InvLatestWriter<Int>(Executor { tasks.add(it) }) {
            if (it == 1) throw IllegalStateException()
            written.add(it)
        }
        writer.submit(1)
        runTasks()
        writer.submit(2)
        runTasks()
        assertEquals(listOf(2), written)
    }
}
