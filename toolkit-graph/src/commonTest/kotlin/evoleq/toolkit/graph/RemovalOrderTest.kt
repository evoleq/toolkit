package evoleq.toolkit.graph

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** One oracle for the shared structural rule, with each API's policy boundary checked separately. */
class RemovalOrderTest {
    private val rows = listOf(
        Element("source", listOf("c", "b", "c")),
        Element("later", listOf("b")), Element("b"), Element("c"), Element("keep")
    )

    private fun permutations(ids: List<String>): List<List<String>> =
        if (ids.isEmpty()) listOf(emptyList()) else ids.indices.flatMap { index ->
            permutations(ids.filterIndexed { position, _ -> position != index }).map { listOf(ids[index]) + it }
        }

    private fun exercise(ids: List<String>, problem: GraphProblem?, remaining: List<Element> = rows) {
        listOf(false, true).forEach { checked ->
            var legacyCalls = 0
            var hostCalls = 0
            val graph = assertIs<GraphResult.Success<Snapshot>>(Snapshot.of(rows) { legacyCalls++ }).value
            val observed = graph.elements()
            val references = graph["source"]
            val request = ids.toMutableList()
            var traversals = 0
            val caller = object : AbstractList<String>() {
                override val size: Int get() = request.size
                override fun get(index: Int): String = request[index]
                override fun iterator(): Iterator<String> {
                    traversals++
                    return request.iterator()
                }
            }
            val result = if (checked) {
                when (val decision = removeValidated<Nothing>(graph, caller) {
                    hostCalls++
                    GraphDecision.Accepted
                }) {
                    is ValidatedGraphResult.Success -> GraphResult.Success(decision.value)
                    is ValidatedGraphResult.InvalidStructure -> GraphResult.Failure(decision.problem)
                    is ValidatedGraphResult.Rejected -> error("accepting host rejected")
                }
            } else graph.remove(caller)

            if (problem == null) {
                assertEquals(remaining, assertIs<GraphResult.Success<Snapshot>>(result).value.elements())
            } else assertEquals(GraphResult.Failure(problem), result, "checked=$checked, ids=$ids")
            assertEquals(1, traversals, "caller collection must be captured in one traversal")
            assertEquals(ids, request)
            assertEquals(rows, graph.elements())
            assertEquals(rows, observed)
            assertEquals(listOf("c", "b", "c"), references)
            assertEquals(if (problem == null && !checked) 2 else 1, legacyCalls)
            assertEquals(if (problem == null && checked) 1 else 0, hostCalls)
        }
    }

    @Test fun unknownMinimumPrecedesDuplicatesAndDanglingReferencesForEveryPermutation() {
        permutations(listOf("z", "a")).forEach { exercise(it, GraphProblem.UnknownIdentity("a")) }
        // Distinct permutations retain both occurrences of the known b and the dangling survivor.
        permutations(listOf("b", "b", "z", "a")).distinct().forEach {
            exercise(it, GraphProblem.UnknownIdentity("a"))
        }
        exercise(listOf("z", "z", "a"), GraphProblem.UnknownIdentity("a"))
    }

    @Test fun duplicateMeansFirstSecondOccurrenceRatherThanFirstGroupedIdentity() {
        listOf(
            listOf("b", "c", "c", "b") to "c",
            listOf("c", "b", "b", "c") to "b",
            listOf("b", "b", "b") to "b"
        ).forEach { (ids, repeated) -> exercise(ids, GraphProblem.DuplicateRemoval(repeated)) }
    }

    @Test fun danglingFailureUsesSurvivingRowThenReferenceOrder() {
        permutations(listOf("b", "c")).forEach {
            exercise(it, GraphProblem.ReferencedIdentity("c", "source"))
        }
        exercise(listOf("source", "b", "c"), GraphProblem.ReferencedIdentity("b", "later"))
    }

    @Test fun successfulAndEmptyRemovalRespectEachPolicyBoundaryAndPreserveOriginal() {
        exercise(emptyList(), null)
        permutations(listOf("source", "later", "b", "c")).forEach {
            exercise(it, null, listOf(Element("keep")))
        }
    }
}
