package evoleq.toolkit.core.continuation

/** A pure Kleisli arrow: input A produces a continuation computation returning B. */
typealias KlCont<R, A, B> = (A) -> Cont<R, B>

/**
 * Pure continuation computation: (A -> R) -> R, with a callable SAM constructor.
 * The supplied final continuation determines how an A becomes the answer R. A computation
 * may skip it or use it more than once. No scheduler, runtime or resource ownership is implied.
 *
 * Execution uses only operator [invoke]: write `cont(k)` or `cont { value -> ... }`.
 * We depart from the `run` naming convention because Kotlin's standard `run` scope
 * function can silently accept a constant block: `cont.run { "finished" }` returns
 * `"finished"` without executing the computation. That block has the computation as
 * its receiver; it is not the final continuation. A computation that would ignore its
 * continuation and return `"escaped"` is therefore skipped entirely by this scope call.
 * Migrate former `cont.run(k)` calls to `cont(k)`, including constant callbacks:
 * use `cont { "finished" }`. Invocation executes the computation, which still decides
 * whether to call that callback; an escaping computation can return `"escaped"` instead.
 *
 * Laws hold extensionally for pure functions: compare answers under the same final continuation.
 * Composition uses ordinary function calls and does not guarantee stack safety.
 */
fun interface Cont<R, out A> {
    // Two overridable entry points could disagree and break map identity for custom implementations.
    operator fun invoke(continuation: (A) -> R): R
}

/** Map feeds f(a) to the final continuation: map(m, f)(k) equals m(a -> k(f(a))). */
fun <R, A, B> Cont<R, A>.map(f: (A) -> B): Cont<R, B> =
    // Explicit invocation avoids accidentally resolving Kotlin's receiver scope function run.
    Cont { continuation -> this { value -> continuation(f(value)) } }

/** Join runs each inner computation with the final continuation: join(m)(k) equals m(c -> c(k)). */
fun <R, A> Cont<R, Cont<R, A>>.multiply(): Cont<R, A> =
    Cont { continuation -> this { inner -> inner(continuation) } }

/** Bind is map followed by join: bind(m, f)(k) equals m(a -> f(a)(k)). */
infix fun <R, A, B> Cont<R, A>.bind(kleisli: KlCont<R, A, B>): Cont<R, B> =
    map(kleisli).multiply()

/** Left-to-right Kleisli sequencing, using the same bind implementation. */
operator fun <R, A, B> Cont<R, A>.times(kleisli: KlCont<R, A, B>): Cont<R, B> =
    bind(kleisli)

/** Function first. If it escapes, neither the argument nor the final continuation runs. */
fun <R, A, B> Cont<R, (A) -> B>.apply(): (Cont<R, A>) -> Cont<R, B> =
    { value -> this bind { f -> value.map(f) } }
