package evoleq.toolkit.serialization.graph

import kotlin.test.*

private val definition = Step(
    "plan", root("approval"),
    Actor("human", "HUMAN", "owner-1"),
    Actor("implementor", "IMPLEMENTOR", "agent-2")
)
private val history = listOf(
    Evidence("z-first", 1, definition.edge),
    Evidence("unknown", 2, null),
    Evidence("m-repeat", 3, definition.edge),
    Evidence("a-later", 4, definition.edge)
)
private val run = Run("mission", 4, definition, history)

class BreedProjectionTest {
    @Test fun definitionObservedRunAndPrefixPreserveDifferentFacts() {
        val possible = projectDefinition(definition)
        assertEquals(definition, possible.step)
        assertTrue(possible.events.isEmpty())
        val prefix = projectRun(run, through = 3)
        assertEquals("mission", prefix.mission)
        assertEquals(3, prefix.revision)
        assertEquals(definition, prefix.step)
        assertEquals(listOf("z-first", "m-repeat"), prefix.events)
        assertEquals(listOf("unknown"), prefix.unknown)
        assertEquals(prefix, projectRun(run, through = 3))
        val observed = projectRun(run, through = 4)
        assertEquals(listOf("z-first", "m-repeat", "a-later"), observed.events)
        assertEquals(run, decodeRun(encodeRun(run)).valid())
        assertEquals(prefix, projectRun(decodeRun(encodeRun(run)).valid(), through = 3))
        val comment = Text(root("first"), "Why?", "m-repeat")
        assertTrue(prefix.supports(comment))
        assertFalse(prefix.supports(comment.copy(event = "a-later")))
        assertFalse(prefix.supports(comment.copy(event = "unknown")))
    }

    @Test fun theSameDisplayedStepCannotAuthorizeApproval() {
        val gate = Gate("mission", 4, "PLAN_GATE", "proposal", definition.from, blocked = false)
        val current = Request("mission", 4, "proposal", definition.from, replay = false)
        assertTrue(mayApprove(gate, current))
        assertFalse(mayApprove(gate, current.copy(mission = "other")))
        assertFalse(mayApprove(gate, current.copy(revision = 3)))
        assertFalse(mayApprove(gate, current.copy(target = "previous")))
        assertFalse(mayApprove(gate, current.copy(actor = definition.to)))
        assertFalse(mayApprove(gate, current.copy(actor = definition.from.copy(agent = "other"))))
        assertFalse(mayApprove(gate.copy(phase = "IMPLEMENT"), current))
        assertFalse(mayApprove(gate.copy(blocked = true), current))
        assertFalse(mayApprove(gate, current.copy(replay = true)))
        assertEquals(4, gate.revision)
        assertEquals(history, run.evidence)
    }
}
