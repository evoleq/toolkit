package evoleq.toolkit.graph

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertSame

class SnapshotPolicyTest {
    private fun snapshot(vararg ids: String): Snapshot =
        assertIs<GraphResult.Success<Snapshot>>(Snapshot.of(ids.map { Element(it) })).value

    @Test fun acceptanceIsLeftAndRightIdentity() {
        val candidate = snapshot("required")
        val identity = acceptingSnapshotPolicy<String>()
        val rejection = GraphDecision.Rejected("veto")
        val policies: List<SnapshotPolicy<String>> = listOf(
            { GraphDecision.Accepted },
            { rejection }
        )
        assertSame(GraphDecision.Accepted, identity(candidate))
        for (policy in policies) {
            assertSame(policy(candidate), (identity * policy)(candidate))
            assertSame(policy(candidate), (policy * identity)(candidate))
        }
    }

    @Test fun policiesReceiveSameCandidateInOrderAndStopAtFirstRejection() {
        val candidate = snapshot("a")
        val calls = mutableListOf<String>()
        val veto = GraphDecision.Rejected("first veto")
        val first: SnapshotPolicy<String> = {
            assertSame(candidate, it)
            calls += "first"
            GraphDecision.Accepted
        }
        val second: SnapshotPolicy<String> = {
            assertSame(candidate, it)
            calls += "second"
            veto
        }
        val third: SnapshotPolicy<String> = { error("must be skipped") }
        assertSame(veto, (first * second * third)(candidate))
        assertEquals(listOf("first", "second"), calls)
        calls.clear()
        assertSame(veto, (second * first)(candidate))
        assertEquals(listOf("second"), calls)
    }

    @Test fun exceptionsPropagateUnchangedAndSkipRemainingPolicies() {
        val candidate = snapshot()
        val failure = IllegalStateException("policy bug")
        val throwing: SnapshotPolicy<String> = { throw failure }
        val unreachable: SnapshotPolicy<String> = { error("must be skipped") }
        assertSame(failure, assertFailsWith<IllegalStateException> {
            (throwing * unreachable)(candidate)
        })
        assertSame(failure, assertFailsWith<IllegalStateException> {
            (acceptingSnapshotPolicy<String>() * throwing * unreachable)(candidate)
        })
    }

    @Test fun stablePurePoliciesAssociateForEveryRejectionPositionAndAcceptance() {
        val first: SnapshotPolicy<String> = {
            if (it["first"] == null) GraphDecision.Rejected("first") else GraphDecision.Accepted
        }
        val second: SnapshotPolicy<String> = {
            if (it["second"] == null) GraphDecision.Rejected("second") else GraphDecision.Accepted
        }
        val third: SnapshotPolicy<String> = {
            if (it["third"] == null) GraphDecision.Rejected("third") else GraphDecision.Accepted
        }
        val candidates = listOf(snapshot(), snapshot("first"), snapshot("first", "second"),
            snapshot("first", "second", "third"))
        val expected = listOf(GraphDecision.Rejected("first"), GraphDecision.Rejected("second"),
            GraphDecision.Rejected("third"), GraphDecision.Accepted)
        candidates.zip(expected).forEach { (candidate, decision) ->
            assertEquals(decision, ((first * second) * third)(candidate))
            assertEquals(decision, (first * (second * third))(candidate))
        }
    }

    @Test fun regroupingPreservesObservableEvaluationOrder() {
        val candidate = snapshot()
        for (rejectAt in 0..3) {
            val calls = mutableListOf<Int>()
            fun policy(index: Int): SnapshotPolicy<Int> = {
                assertSame(candidate, it)
                calls += index
                if (index == rejectAt) GraphDecision.Rejected(index) else GraphDecision.Accepted
            }
            val first = policy(1)
            val second = policy(2)
            val third = policy(3)
            val left = ((first * second) * third)(candidate)
            val leftCalls = calls.toList()
            calls.clear()
            assertEquals(left, (first * (second * third))(candidate))
            assertEquals(if (rejectAt == 0) listOf(1, 2, 3) else (1..rejectAt).toList(), leftCalls)
            assertEquals(leftCalls, calls)
        }
    }

    @Test fun hostComposesApplicationRulesForCheckedConstructionAndRemoval() {
        // Application meaning stays here; the host supplies this policy at each checked boundary.
        val requiresRoot: SnapshotPolicy<String> = { candidate ->
            if (candidate["root"] != null) GraphDecision.Accepted else GraphDecision.Rejected("root required")
        }
        val limitsSize: SnapshotPolicy<String> = { candidate ->
            if (candidate.elements().size <= 2) GraphDecision.Accepted else GraphDecision.Rejected("too large")
        }
        val hostPolicy = requiresRoot * limitsSize
        val original = assertIs<ValidatedGraphResult.Success>(createValidatedSnapshot(
            listOf(Element("root"), Element("optional")), hostPolicy
        )).value
        assertEquals(ValidatedGraphResult.Rejected("too large"), createValidatedSnapshot(
            listOf(Element("root"), Element("optional"), Element("extra")), hostPolicy
        ))
        assertEquals(ValidatedGraphResult.Rejected("root required"),
            removeValidated(original, listOf("root"), hostPolicy))
        val remaining = assertIs<ValidatedGraphResult.Success>(
            removeValidated(original, listOf("optional"), hostPolicy)
        ).value
        assertEquals(listOf(Element("root")), remaining.elements())
        assertEquals(listOf(Element("root"), Element("optional")), original.elements())
    }
}
