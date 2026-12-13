package com.manicpanic82.survivor.domain.intelligence

import com.manicpanic82.survivor.domain.DomainError
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeModelProviderTest {

    @Test fun `chunks are emitted in order then completed`() = runTest {
        val chunks = listOf(ModelChunk.TextDelta("a"), ModelChunk.TextDelta("b"), ModelChunk.Completed("stop"))
        val fake = FakeModelProvider(chunks)
        assertEquals(chunks, fake.generate(ModelRequest("hi")).toList())
        assertEquals(chunks, fake.emitted)
    }

    @Test fun `configured failure emits single Failed chunk`() = runTest {
        val fake = FakeModelProvider.failing(DomainError.NoModelAvailable)
        assertEquals(listOf(ModelChunk.Failed(DomainError.NoModelAvailable)), fake.generate(ModelRequest("hi")).toList())
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    @Test fun `cancellation stops emission cooperatively`() = runTest {
        val chunks = (1..5).map { ModelChunk.TextDelta("chunk$it") } + ModelChunk.Completed("stop")
        val fake = FakeModelProvider(chunks, delayBetweenMs = 1_000L)
        val received = mutableListOf<ModelChunk>()
        val job = launch { fake.generate(ModelRequest("hi")).collect { received.add(it) } }
        runCurrent() // first chunk emitted, then the flow yields
        assertEquals(1, received.size)
        job.cancel()
        advanceUntilIdle()
        assertTrue("cancellation must stop emission, got $received", received.size < chunks.size)
        assertEquals(received, fake.emitted.toList())
        assertTrue(job.isCancelled)
    }

    @Test fun `NoModelProvider always fails with NoModelAvailable`() = runTest {
        val out = NoModelProvider().generate(ModelRequest("hi")).toList()
        assertEquals(listOf(ModelChunk.Failed(DomainError.NoModelAvailable)), out)
    }
}
