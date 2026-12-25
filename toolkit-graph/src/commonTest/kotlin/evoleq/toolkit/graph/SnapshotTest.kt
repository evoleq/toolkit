package evoleq.toolkit.graph

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class SnapshotTest {
    private fun snapshot(vararg rows: Element): Snapshot =
        assertIs<GraphResult.Success<Snapshot>>(Snapshot.of(rows.toList())).value

    @Test fun preservesEnumerationReferenceOrderMultiplicityAndCycles() {
        val rows = listOf(
            Element("edge", listOf("b", "a", "b")),
            Element("a", listOf("a")),
            Element("b", listOf("edge"))
        )
        val graph = snapshot(*rows.toTypedArray())
        assertEquals(rows, graph.elements())
        assertEquals(listOf("b", "a", "b"), graph["edge"])
        assertEquals(linkedSetOf("edge"), graph.referringTo("b"))
    }

    @Test fun constructionReturnsTypedFailuresDeterministically() {
        assertEquals(
            GraphResult.Failure(GraphProblem.BlankIdentity(" ")),
            Snapshot.of(listOf(Element(" ")))
        )
        assertEquals(
            GraphResult.Failure(GraphProblem.DuplicateIdentity("a")),
            Snapshot.of(listOf(Element("a"), Element("a")))
        )
        assertEquals(
            GraphResult.Failure(GraphProblem.MissingReference("a", "missing")),
            Snapshot.of(listOf(Element("a", listOf("missing"))))
        )
    }

    @Test fun ownsInputAndOutputListsAndEqualityIsOrderedValueEquality() {
        val refs = mutableListOf("target")
        val rows = mutableListOf(Element("source", refs), Element("target"))
        val graph = snapshot(*rows.toTypedArray())
        refs.clear()
        rows.clear()
        val exposed = graph.elements()
        runCatching { (exposed.first().refs as MutableList).clear() }
        runCatching { (graph["source"] as MutableList).clear() }
        assertEquals(listOf(Element("source", listOf("target")), Element("target")), graph.elements())
        assertEquals(graph, snapshot(Element("source", listOf("target")), Element("target")))
        assertEquals(
            GraphProblem.MissingReference("source", "absent"),
            assertIs<GraphResult.Failure>(Snapshot.of(listOf(Element("source", listOf("absent"))))).problem
        )
        assertEquals(false, graph == snapshot(Element("target"), Element("source", listOf("target"))))
    }

    @Test fun equalityIsStructuralAndPolicyStillControlsUpdates() {
        val rows = listOf(Element("required"), Element("optional"))
        val accepting = assertIs<GraphResult.Success<Snapshot>>(Snapshot.of(rows)).value
        val requiringOptional = assertIs<GraphResult.Success<Snapshot>>(
            Snapshot.of(rows) { candidate -> require(candidate.any { it.id == "optional" }) }
        ).value

        assertEquals(accepting, requiringOptional)
        assertEquals(accepting.hashCode(), requiringOptional.hashCode())
        assertIs<GraphResult.Success<Snapshot>>(accepting.remove(listOf("optional")))
        assertFailsWith<IllegalArgumentException> { requiringOptional.remove(listOf("optional")) }
        assertEquals(rows, requiringOptional.elements())
    }

    @Test fun removalIsAtomicClosedAndDoesNotCascade() {
        val graph = snapshot(Element("a", listOf("b")), Element("b", listOf("a")), Element("keep"))
        assertEquals(
            GraphResult.Failure(GraphProblem.ReferencedIdentity("b", "a")),
            graph.remove(listOf("b"))
        )
        assertEquals(
            GraphResult.Failure(GraphProblem.DuplicateRemoval("a")),
            graph.remove(listOf("a", "a"))
        )
        assertEquals(
            GraphResult.Failure(GraphProblem.UnknownIdentity("absent")),
            graph.remove(listOf("keep", "absent"))
        )
        val result = assertIs<GraphResult.Success<Snapshot>>(graph.remove(listOf("a", "b"))).value
        assertEquals(listOf(Element("keep")), result.elements())
        assertEquals(3, graph.elements().size)
    }

    @Test fun policyReceivesDetachedRowsAfterValidationAndRunsAgainAfterRemoval() {
        val expected = listOf(Element("required", listOf("target")), Element("target"), Element("spare"))
        val afterAllowedRemoval = expected.filterNot { it.id == "spare" }
        var invocations = 0
        val policy: GraphPolicy = { candidate ->
            invocations += 1
            require(candidate.any { it.id == "required" })
            assertEquals(if (invocations == 1) expected else afterAllowedRemoval, candidate)
            if (invocations == 1) {
                runCatching { (candidate.first().refs as MutableList<*>).clear() }
                runCatching { (candidate as MutableList<*>).clear() }
            }
        }

        val graph = assertIs<GraphResult.Success<Snapshot>>(Snapshot.of(expected, policy)).value

        assertEquals(1, invocations)
        assertEquals(expected, graph.elements())
        assertFailsWith<IllegalArgumentException> { graph.remove(listOf("required")) }
        assertEquals(expected, graph.elements())
        assertEquals(2, invocations)
        assertEquals(
            afterAllowedRemoval,
            assertIs<GraphResult.Success<Snapshot>>(graph.remove(listOf("spare"))).value.elements()
        )
        assertEquals(3, invocations)
    }

    @Test fun structuralFailurePrecedesPolicyEvaluation() {
        var invoked = false
        val result = Snapshot.of(listOf(Element("source", listOf("missing")))) {
            invoked = true
        }

        assertEquals(GraphResult.Failure(GraphProblem.MissingReference("source", "missing")), result)
        assertEquals(false, invoked)
    }
}