package evoleq.toolkit.types

/** Option<A> ≅ 1 + A. Some(null) is a present value when A is nullable. */
sealed interface Option<out A> {
    companion object {}

    data object None : Option<Nothing>
    data class Some<A>(val value: A) : Option<A>

    /** Under the isomorphism with Either this is id + f. */
    infix fun <B> map(f: (A) -> B): Option<B> = when (this) {
        None -> None
        is Some -> Some(f(value))
    }
}

/** None ↦ Left(Unit), Some(a) ↦ Right(a). Inverse of [toOption]. */
fun <A> Option<A>.toEither(): Either<Unit, A> = when (this) {
    Option.None -> Either.Left(Unit)
    is Option.Some -> Either.Right(value)
}

/** The unique value of Unit represents absence. Inverse of [toEither]. */
fun <A> Either<Unit, A>.toOption(): Option<A> = when (this) {
    is Either.Left -> Option.None
    is Either.Right -> Option.Some(value)
}

/** The unit preserves every value, including null. */
@Suppress("FunctionName")
fun <A> Option.Companion.Return(value: A): Option<A> = Option.Some(value)

/** Join removes one layer of presence. */
fun <A> Option<Option<A>>.multiply(): Option<A> = when (this) {
    Option.None -> Option.None
    is Option.Some -> value
}

infix fun <A, B> Option<A>.bind(f: (A) -> Option<B>): Option<B> =
    map(f).multiply()

/** The applicative induced by bind. Absence on either side yields None. */
fun <A, B> Option<(A) -> B>.apply(): (Option<A>) -> Option<B> =
    { value -> this bind { f -> value map f } }
