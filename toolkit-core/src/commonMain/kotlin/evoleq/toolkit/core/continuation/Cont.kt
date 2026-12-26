package evoleq.toolkit.core.continuation

/** A pure Kleisli arrow: input A produces a continuation computation returning B. */
typealias KlCont<R, A, B> = (A) -> Cont<R, B>

/**
 * Pure continuation computation: (A -> R) -> R, in the callable SAM style of State.
 * The supplied final continuation determines how an A becomes the answer R. A computation
 * may skip it or use it more than once. No scheduler, runtime or resource ownership is implied.
 * Laws hold extensionally for pure functions: compare answers under the same final continuation.
 * Composition uses ordinary function calls and does not guarantee stack safety.
 */
fun interface Cont<R, out A> {
    fun run(continuation: (A) -> R): R

    /** Execute with the supplied final continuation. */
    operator fun invoke(continuation: (A) -> R): R = run(continuation)
}

/** Map feeds f(a) to the final continuation: map(m, f)(k) equals m(a -> k(f(a))). */
fun <R, A, B> Cont<R, A>.map(f: (A) -> B): Cont<R, B> =
    Cont { continuation -> run { value -> continuation(f(value)) } }

/** Join runs each inner computation with the final continuation: join(m)(k) equals m(c -> c(k)). */
fun <R, A> Cont<R, Cont<R, A>>.multiply(): Cont<R, A> =
    Cont { continuation -> run { inner -> inner(continuation) } }

/** Bind is map followed by join: bind(m, f)(k) equals m(a -> f(a)(k)). */
infix fun <R, A, B> Cont<R, A>.bind(kleisli: KlCont<R, A, B>): Cont<R, B> =
    map(kleisli).multiply()

/** Left-to-right Kleisli sequencing, using the same bind implementation. */
operator fun <R, A, B> Cont<R, A>.times(kleisli: KlCont<R, A, B>): Cont<R, B> =
    bind(kleisli)

/** Function first. If it escapes, neither the argument nor the final continuation runs. */
fun <R, A, B> Cont<R, (A) -> B>.apply(): (Cont<R, A>) -> Cont<R, B> =
    { value -> this bind { f -> value.map(f) } }
