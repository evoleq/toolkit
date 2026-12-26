package evoleq.toolkit.graph

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class ValidatedGraphTest {
    private enum class Veto { Required }

    @Test fun hostPolicyOwnsAcceptanceEvenWithSharedRejectionTypeAndChangedConfiguration() {
        val permissive: SnapshotPolicy<Veto> = { GraphDecision.Accepted }
        var required = "required"
        var calls = 0
        val restrictive: SnapshotPolicy<Veto> = { candidate ->
            calls++
            if (candidate[required] != null) GraphDecision.Accepted else GraphDecision.Rejected(Veto.Required)
        }
        val foreign = assertIs<ValidatedGraphResult.Success>(
            createValidatedSnapshot(listOf(Element("optional")), permissive)
        ).value
        assertEquals(GraphDecision.Rejected(Veto.Required), validateSnapshot(foreign, restrictive))
        assertEquals(ValidatedGraphResult.Rejected(Veto.Required),
            createValidatedSnapshot(foreign.elements(), restrictive))
        val rows = listOf(Element("required"), Element("optional"))
        val original = assertIs<ValidatedGraphResult.Success>(createValidatedSnapshot(rows, restrictive)).value
        assertEquals(3, calls)
        required = "new-required"
        assertEquals(ValidatedGraphResult.Rejected(Veto.Required), removeValidated(original, emptyList(), restrictive))
        assertEquals(4, calls)
        assertEquals(rows, original.elements())
    }

    @Test fun structuralPrecedenceSkipsPolicyAndRemovalIgnoresForeignLegacyPolicy() {
        var calls = 0
        val policy: SnapshotPolicy<Veto> = { calls++; GraphDecision.Accepted }
        assertEquals(ValidatedGraphResult.InvalidStructure(GraphProblem.DuplicateIdentity("a")),
            createValidatedSnapshot(listOf(Element("a", listOf("missing")), Element("a")), policy))
        var legacyCalls = 0
        val rows = listOf(Element("a", listOf("b")), Element("b", listOf("a")), Element("keep"))
        val foreign = assertIs<GraphResult.Success<Snapshot>>(Snapshot.of(rows) { legacyCalls++ }).value
        assertEquals(ValidatedGraphResult.InvalidStructure(GraphProblem.UnknownIdentity("missing")),
            removeValidated(foreign, listOf("missing", "missing"), policy))
        assertEquals(ValidatedGraphResult.InvalidStructure(GraphProblem.DuplicateRemoval("a")),
            removeValidated(foreign, listOf("a", "a"), policy))
        assertEquals(ValidatedGraphResult.InvalidStructure(GraphProblem.ReferencedIdentity("b", "a")),
            removeValidated(foreign, listOf("b"), policy))
        assertEquals(0, calls)
        assertEquals(listOf(Element("keep")), assertIs<ValidatedGraphResult.Success>(
            removeValidated(foreign, listOf("a", "b"), policy)).value.elements())
        assertEquals(1, calls)
        assertEquals(1, legacyCalls)
        assertEquals(GraphDecision.Accepted, validateSnapshot(foreign) { candidate ->
            assertIs<GraphResult.Success<Snapshot>>(candidate.remove(emptyList()))
            GraphDecision.Accepted
        })
        assertEquals(1, legacyCalls)
        assertEquals(rows, foreign.elements())
    }

    @Test fun validationDoesNotTransformAndExceptionsAreNotTypedRejections() {
        val original = assertIs<GraphResult.Success<Snapshot>>(Snapshot.of(listOf(Element("a")))).value
        assertEquals(GraphDecision.Accepted, validateSnapshot(original) { GraphDecision.Accepted })
        assertFailsWith<IllegalStateException> {
            removeValidated<Nothing>(original, emptyList()) { error("policy bug") }
        }
        var calls = 0
        val legacy = assertIs<GraphResult.Success<Snapshot>>(Snapshot.of(original.elements()) { calls++ }).value
        legacy.remove(emptyList())
        assertEquals(2, calls)
    }
}
