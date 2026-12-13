package com.manicpanic82.survivor.domain.intelligence

import com.manicpanic82.survivor.domain.AppResult
import com.manicpanic82.survivor.domain.DomainError
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolPipelineTest {

    private class CountingExecutor(private val result: AppResult<String> = AppResult.Success("ok")) : ToolExecutor {
        var calls = 0
        override suspend fun execute(validated: ValidationResult.Validated): AppResult<String> {
            calls++
            return result
        }
    }

    private val searchDef = BuiltInTools.knowledgeSearch
    private val consequentialDef = ToolDefinition(
        id = "test.consequential", version = "1", description = "test consequential",
        requiredArgs = setOf("target"), argTypes = mapOf("target" to ArgType.STRING), consequential = true,
    )

    @Test fun `schema invalid denies and executor is not called`() = runBlocking {
        val exec = CountingExecutor()
        val prov = InMemoryProvenanceRecorder()
        val pipeline = ToolPipeline(mapOf(searchDef.id to searchDef), mapOf(searchDef.id to exec), prov)
        val out = pipeline.execute(searchDef, emptyMap())
        assertTrue(out is ToolOutcome.Denied)
        assertEquals(0, exec.calls)
        assertTrue(prov.recorded.isEmpty())
    }

    @Test fun `wrong arg type is invalid and executor is not called`() = runBlocking {
        val exec = CountingExecutor()
        val pipeline = ToolPipeline(mapOf(searchDef.id to searchDef), mapOf(searchDef.id to exec), InMemoryProvenanceRecorder())
        val out = pipeline.execute(searchDef, mapOf("query" to 42))
        assertTrue(out is ToolOutcome.Denied)
        assertEquals(0, exec.calls)
    }

    @Test fun `consequential without confirmation requires confirmation and does not execute`() = runBlocking {
        val exec = CountingExecutor()
        val pipeline = ToolPipeline(mapOf(consequentialDef.id to consequentialDef), mapOf(consequentialDef.id to exec), InMemoryProvenanceRecorder())
        val out = pipeline.execute(consequentialDef, mapOf("target" to "x"), confirmed = false)
        assertTrue(out is ToolOutcome.ConfirmationRequired)
        assertEquals(0, exec.calls)
    }

    @Test fun `consequential schema failure is Denied not ConfirmationRequired`() = runBlocking {
        val exec = CountingExecutor()
        val pipeline = ToolPipeline(mapOf(consequentialDef.id to consequentialDef), mapOf(consequentialDef.id to exec), InMemoryProvenanceRecorder())
        val out = pipeline.execute(consequentialDef, emptyMap(), confirmed = false)
        assertTrue(out is ToolOutcome.Denied)
        assertEquals(0, exec.calls)
    }

    @Test fun `confirmed consequential executes exactly once and records provenance`() = runBlocking {
        val exec = CountingExecutor(AppResult.Success("done"))
        val prov = InMemoryProvenanceRecorder()
        val pipeline = ToolPipeline(mapOf(consequentialDef.id to consequentialDef), mapOf(consequentialDef.id to exec), prov)
        val out = pipeline.execute(consequentialDef, mapOf("target" to "x"), confirmed = true)
        assertEquals(ToolOutcome.Executed("done"), out)
        assertEquals(1, exec.calls)
        assertEquals(listOf("tool:test.consequential@1"), prov.recorded)
    }

    @Test fun `unknown tool is denied by the safety supervisor and never executes`() = runBlocking {
        val exec = CountingExecutor()
        val unknown = ToolDefinition(id = "evil.unknown", version = "1", description = "not registered")
        val pipeline = ToolPipeline(mapOf(searchDef.id to searchDef), mapOf(unknown.id to exec, searchDef.id to exec), InMemoryProvenanceRecorder())
        val out = pipeline.execute(unknown, emptyMap())
        assertTrue(out is ToolOutcome.Denied)
        assertEquals(0, exec.calls)
    }

    @Test fun `successful execution records provenance only on success`() = runBlocking {
        val okExec = CountingExecutor(AppResult.Success("hits"))
        val prov = InMemoryProvenanceRecorder()
        val pipeline = ToolPipeline(mapOf(searchDef.id to searchDef), mapOf(searchDef.id to okExec), prov)
        pipeline.execute(searchDef, mapOf("query" to "lost"))
        assertEquals(listOf("tool:knowledge.search@1"), prov.recorded)

        val failExec = CountingExecutor(AppResult.Failure(DomainError.StorageExhausted))
        val prov2 = InMemoryProvenanceRecorder()
        val pipeline2 = ToolPipeline(mapOf(searchDef.id to searchDef), mapOf(searchDef.id to failExec), prov2)
        val out = pipeline2.execute(searchDef, mapOf("query" to "lost"))
        assertTrue(out is ToolOutcome.Denied)
        assertTrue(prov2.recorded.isEmpty())
    }

    @Test fun `validator accepts Int for DOUBLE and Long for INT args`() {
        val def = ToolDefinition(
            id = "t", version = "1", description = "t",
            argTypes = mapOf("n" to ArgType.INT, "x" to ArgType.DOUBLE, "b" to ArgType.BOOLEAN),
        )
        assertTrue(ToolValidator.validate(def, mapOf("n" to 3L, "x" to 2, "b" to true)) is ValidationResult.Validated)
    }
}
