package evoleq.toolkit.core.monoid

/**
 * M = (A, e, ·) with e = identity and (·) = combine.
 *
 *     e · a = a = a · e
 *     (a · b) · c = a · (b · c)
 *
 * The caller supplies an immutable identity and a pure operation satisfying these laws.
 * Order matters in general. The same carrier can admit distinct monoids.
 */
class Monoid<A>(val identity: A, val combine: (A, A) -> A) {
    /** M(a, b) = a · b. Explicit M avoids shadowing by a carrier's own times operator. */
    operator fun invoke(a: A, b: A): A = combine(a, b)

    /** Ordered product of the values. The empty product is e. */
    fun fold(values: Iterable<A>): A = values.fold(identity, combine)
}
