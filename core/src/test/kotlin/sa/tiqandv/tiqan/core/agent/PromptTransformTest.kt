package sa.tiqandv.tiqan.core.agent

import sa.tiqandv.tiqan.core.assembly.toolDispatcher
import sa.tiqandv.tiqan.core.testing.fakeModel
import sa.tiqandv.tiqan.core.tool.FakeScreen
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class PromptTransformTest {
    @Test fun promptTransformAppliesToSystemPrompt() = runTest {
        val m = fakeModel { answer("hi") }
        AgentLoop(m, toolDispatcher(FakeScreen()), SystemPrompt.identity(), promptTransform = { "X" }).run("t")
        assertEquals("X", m.requests.single().system)
    }
}
