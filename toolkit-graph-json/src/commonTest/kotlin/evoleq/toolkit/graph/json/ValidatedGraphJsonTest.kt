package evoleq.toolkit.graph.json

import evoleq.toolkit.graph.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class ValidatedGraphJsonTest {
    @Test fun strictDecodeAndSubsequentRemovalUseCurrentHostPolicy() {
        val rows = listOf(Element("a", listOf("b", "b")), Element("b", listOf("a")), Element("keep"))
        val original = assertIs<GraphResult.Success<Snapshot>>(Snapshot.of(rows)).value
        var required = "keep"
        var calls = 0
        val policy: SnapshotPolicy<String> = { candidate ->
            calls++
            if (candidate[required] != null) GraphDecision.Accepted else GraphDecision.Rejected(required)
        }
        val decoded = assertIs<ValidatedGraphJsonResult.Success>(
            decodeValidatedGraphJson(original.encodeGraphJson(), policy)).value
        assertEquals(rows, decoded.elements())
        assertEquals(ValidatedGraphResult.Rejected("keep"), removeValidated(decoded, listOf("keep"), policy))
        assertEquals(listOf(Element("keep")), assertIs<ValidatedGraphResult.Success>(
            removeValidated(decoded, listOf("a", "b"), policy)).value.elements())
        required = "new-required"
        assertEquals(ValidatedGraphResult.Rejected(required), removeValidated(decoded, emptyList(), policy))
        assertEquals(ValidatedGraphJsonResult.Rejected(required), decodeValidatedGraphJson(original.encodeGraphJson(), policy))
        assertEquals(5, calls)
        assertEquals(rows, decoded.elements())
        assertEquals(rows, original.elements())
    }

    @Test fun jsonAndStructuralFailuresPrecedePolicy() {
        var calls = 0
        val policy: SnapshotPolicy<String> = { calls++; GraphDecision.Rejected("veto") }
        val cases = listOf(
            "{" to GraphJsonProblem.MalformedDocument,
            """{"version":1,"elements":[],"unknown":true}""" to GraphJsonProblem.MalformedDocument,
            """{"version":2,"elements":[]}""" to GraphJsonProblem.UnsupportedVersion(2),
            """{"version":1,"elements":[{"id":"a","refs":["missing"]}]}""" to
                GraphJsonProblem.InvalidStructure(GraphProblem.MissingReference("a", "missing"))
        )
        for ((wire, problem) in cases) {
            assertEquals(ValidatedGraphJsonResult.Failure(problem), decodeValidatedGraphJson(wire, policy))
        }
        assertEquals(0, calls)
        assertFailsWith<IllegalArgumentException> {
            decodeValidatedGraphJson<Nothing>("""{"version":1,"elements":[]}""") { throw IllegalArgumentException("bug") }
        }
    }
}
