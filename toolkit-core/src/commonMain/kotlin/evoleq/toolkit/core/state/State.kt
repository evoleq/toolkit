package evoleq.toolkit.core.state

/**
 * A stateful Kleisli arrow: given an input [A], produce a pure state computation
 * which returns a value of type [B].
 *
 * This is a normal function type, not necessarily a Kleisli arrow in a
 * suspendable/effectful runtime. Those variants belong to an effects module.
 */
typealias KlState<S, A, B> = (A) -> State<S, B>

/**
 * Pure state computation: state S -> (result A, next state S).
 *
 * It is intentionally NOT suspend; suspending state belongs to an effects module.
 * Monad operations retain the established Evoleq names Return, map,
 * multiply and bind.
 *
 * Execute with `Run(m)(s)` or `m(s)`. For every state `s`, lawful implementations
 * obey `Run(m)(s) == m(s) && m(s) == m.run(s)`, including both the result and successor
 * state. Custom implementors are responsible for this law. They
 * should implement [run] and inherit [invoke]. Any override of [invoke] must
 * remain coherent with [run].
 *
 * With an expected type such as `State<S, A>`, `State { s -> t to s }` uses SAM
 * construction to implement [run]. It does not call an existing instance's
 * [invoke]. No companion is involved.
 */
fun interface State<S, out A> {
    /**
     * Legacy implementation hook and canonical execution semantics retained
     * from 0.7.1, also used by [map] and [multiply]. Consumers should migrate
     * execution to `Run(m)(s)` or `m(s)`. This hook remains available without
     * deprecation for source and binary compatibility. Removal may happen only
     * at a later breaking boundary.
     */
    fun run(state: S): Pair<A, S>

    /**
     * Execute without requiring consumers to import a separate invoke extension.
     * The single abstract method remains run, so State { ... } is still a SAM.
     */
    operator fun invoke(state: S): Pair<A, S> = run(state)
}

/**
 * Expose [m]'s canonical [State.run] as a function without executing it eagerly.
 * Each application `Run(m)(s)` calls `m.run(s)` once. For lawful [State]
 * implementations, `Run(m)(s) == m(s) && m(s) == m.run(s)` for every `s`, including
 * both the result and successor state.
 */
@Suppress("FunctionName")
fun <S, A> Run(m: State<S, A>): (S) -> Pair<A, S> = m::run

/** Functor mapping: transform only the result; preserve the successor state. */
fun <S, A, B> State<S, A>.map(f: (A) -> B): State<S, B> =
    State { state ->
        val (value, nextState) = run(state)
        f(value) to nextState
    }

/**
 * Monad multiplication / join. Run the inner State on the *updated* state
 * produced by the outer State, not on the original state.
 */
fun <S, A> State<S, State<S, A>>.multiply(): State<S, A> =
    State { state ->
        val (inner, nextState) = run(state)
        inner.run(nextState)
    }

/** Monad bind is derived from map and multiplication. */
infix fun <S, A, B> State<S, A>.bind(
    kleisli: KlState<S, A, B>
): State<S, B> = map(kleisli).multiply()

/** Left-to-right composition with a stateful Kleisli arrow. */
operator fun <S, A, B> State<S, A>.times(
    kleisli: KlState<S, A, B>
): State<S, B> = bind(kleisli)
