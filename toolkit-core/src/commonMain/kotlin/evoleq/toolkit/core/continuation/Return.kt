package evoleq.toolkit.core.continuation

/**
 * Return passes the value to the final continuation: Return(a)(k) equals k(a).
 * State.Return has the same argument signature; use import aliases when mixing constructors.
 */
@Suppress("FunctionName")
fun <R, A> Return(value: A): Cont<R, A> = Cont { continuation -> continuation(value) }
