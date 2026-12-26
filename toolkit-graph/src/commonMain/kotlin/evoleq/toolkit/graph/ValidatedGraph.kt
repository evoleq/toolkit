package evoleq.toolkit.graph

/** Application-owned rejection data; exceptions from a policy propagate unchanged. */
sealed interface GraphDecision<out E> {
    data object Accepted : GraphDecision<Nothing>
    data class Rejected<E>(val reason: E) : GraphDecision<E>
}

/** A pure decision on a structural snapshot. E identifies rejection data, never policy authority. */
typealias SnapshotPolicy<E> = (Snapshot) -> GraphDecision<E>

/** Acceptance identity for policy composition with `*`; accepts every candidate without transforming it. */
fun <E> acceptingSnapshotPolicy(): SnapshotPolicy<E> = { GraphDecision.Accepted }

/**
 * `first * next` evaluates first, then [next] only on acceptance, using the same candidate instance.
 * Returns the first rejection unchanged; policy exceptions propagate unchanged and stop evaluation.
 * For stable pure policies, [acceptingSnapshotPolicy] is a left and right identity and regrouping
 * is associative, preserving decision and evaluation order. Order itself is significant.
 * Adds no candidate copies; evaluation costs the sum of the policies reached.
 */
operator fun <E> SnapshotPolicy<E>.times(next: SnapshotPolicy<E>): SnapshotPolicy<E> = { candidate ->
    when (val decision = this(candidate)) {
        GraphDecision.Accepted -> next(candidate)
        is GraphDecision.Rejected -> decision
    }
}

/**
 * A candidate accepted under the explicitly supplied policy, or a structural failure or typed veto.
 * Success contains raw structure: it confers no authority and retains no typed policy. The host must
 * validate imports and every subsequent candidate with its current authoritative policy before
 * publication, including after configuration changes. Use [removeValidated] for domain removals.
 */
sealed interface ValidatedGraphResult<out E> {
    data class Success(val value: Snapshot) : ValidatedGraphResult<Nothing>
    data class InvalidStructure(val problem: GraphProblem) : ValidatedGraphResult<Nothing>
    data class Rejected<E>(val reason: E) : ValidatedGraphResult<E>
}

/**
 * Checks without transforming or granting authority. The host explicitly selects [policy] each time.
 * A foreign snapshot contributes structure only; its hidden legacy policy is never invoked.
 */
fun <E> validateSnapshot(snapshot: Snapshot, policy: SnapshotPolicy<E>): GraphDecision<E> =
    policy(snapshot.structuralValue())

/** Structural checks precede exactly one policy decision. The returned structure carries no authority. */
fun <E> createValidatedSnapshot(elements: List<Element>, policy: SnapshotPolicy<E>): ValidatedGraphResult<E> =
    acceptCandidate(Snapshot.of(elements), policy)

/**
 * Builds a removal candidate using the legacy structural checks and exact failure precedence, then
 * validates it with the current host policy, including for empty removal. Never invokes a foreign
 * snapshot's legacy policy. Failure leaves [snapshot] unchanged; success carries no authority.
 * Cost is the legacy removal cost plus one policy evaluation.
 */
fun <E> removeValidated(snapshot: Snapshot, ids: List<String>, policy: SnapshotPolicy<E>): ValidatedGraphResult<E> =
    acceptCandidate(snapshot.removeWithPolicy(ids) {}, policy)

private fun <E> acceptCandidate(candidate: GraphResult<Snapshot>, policy: SnapshotPolicy<E>): ValidatedGraphResult<E> =
    when (candidate) {
        is GraphResult.Failure -> ValidatedGraphResult.InvalidStructure(candidate.problem)
        is GraphResult.Success -> when (val decision = validateSnapshot(candidate.value, policy)) {
            GraphDecision.Accepted -> ValidatedGraphResult.Success(candidate.value)
            is GraphDecision.Rejected -> ValidatedGraphResult.Rejected(decision.reason)
        }
    }
