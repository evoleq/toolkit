package evoleq.toolkit.graph.json

import evoleq.toolkit.graph.Element
import evoleq.toolkit.graph.GraphProblem
import evoleq.toolkit.graph.GraphResult
import evoleq.toolkit.graph.Snapshot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class GraphJsonTest {
    @Test fun v1RoundTripPreservesOrderedRepeatedReferencesAndCycles() {
        val rows = listOf(Element("a", listOf("b", "b")), Element("b", listOf("a")))
        val snapshot = assertIs<GraphResult.Success<Snapshot>>(Snapshot.of(rows)).value
        val json = snapshot.encodeGraphJson()
        assertEquals(
            GraphJsonResult.Success(snapshot),
            decodeGraphJson(json)
        )
        assertEquals("""{"version":1,"elements":[{"id":"a","refs":["b","b"]},{"id":"b","refs":["a"]}]}""", json)
    }

    @Test fun malformedUnknownVersionAndInvalidReferencesAreDistinct() {
        assertEquals(
            GraphJsonResult.Failure(GraphJsonProblem.MalformedDocument),
            decodeGraphJson("{")
        )
        assertEquals(
            GraphJsonResult.Failure(GraphJsonProblem.UnsupportedVersion(2)),
            decodeGraphJson("""{"version":2,"elements":[]}""")
        )
        assertEquals(
            GraphJsonResult.Failure(
                GraphJsonProblem.InvalidStructure(GraphProblem.MissingReference("a", "absent"))
            ),
            decodeGraphJson("""{"version":1,"elements":[{"id":"a","refs":["absent"]}]}""")
        )
    }
}