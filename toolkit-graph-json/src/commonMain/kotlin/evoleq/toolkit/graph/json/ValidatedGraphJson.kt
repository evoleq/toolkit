package evoleq.toolkit.graph.json

import evoleq.toolkit.graph.GraphDecision
import evoleq.toolkit.graph.Snapshot
import evoleq.toolkit.graph.SnapshotPolicy
import evoleq.toolkit.graph.validateSnapshot

/** JSON/structural failure and application-owned rejection remain distinct. */
sealed interface ValidatedGraphJsonResult<out E> {
    /** Raw structure only: this value confers no authority and retains no typed policy. */
    data class Success(val value: Snapshot) : ValidatedGraphJsonResult<Nothing>
    data class Failure(val problem: GraphJsonProblem) : ValidatedGraphJsonResult<Nothing>
    data class Rejected<E>(val reason: E) : ValidatedGraphJsonResult<E>
}

/**
 * Reuses strict JSON v1 decoding and its document/version/structure precedence, then evaluates the
 * mandatory host-selected policy exactly once. Policy exceptions propagate. Before publishing later
 * removal candidates the host must call removeValidated with its current authoritative policy;
 * neither imported structure nor a previous acceptance supplies authority after a policy change.
 */
fun <E> decodeValidatedGraphJson(wire: String, policy: SnapshotPolicy<E>): ValidatedGraphJsonResult<E> =
    when (val decoded = decodeGraphJson(wire)) {
        is GraphJsonResult.Failure -> ValidatedGraphJsonResult.Failure(decoded.problem)
        is GraphJsonResult.Success -> when (val decision = validateSnapshot(decoded.value, policy)) {
            GraphDecision.Accepted -> ValidatedGraphJsonResult.Success(decoded.value)
            is GraphDecision.Rejected -> ValidatedGraphJsonResult.Rejected(decision.reason)
        }
    }
