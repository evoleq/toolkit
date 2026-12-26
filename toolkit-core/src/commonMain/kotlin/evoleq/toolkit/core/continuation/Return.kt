package evoleq.toolkit.core.continuation

/** Return passes the value to the final continuation: Return(a)(k) equals k(a). */
@Suppress("FunctionName")
fun <R, A> Return(value: A): Cont<R, A> = Cont { continuation -> continuation(value) }
