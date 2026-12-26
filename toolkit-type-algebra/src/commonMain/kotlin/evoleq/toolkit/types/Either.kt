package evoleq.toolkit.types

/**
 * A + B with named injections. Neither side implies success or failure.
 * [Sum2] and [Either] are isomorphic via [toEither] and [toSum2].
 */
sealed interface Either<out L, out R> {
    data class Left<L>(val value: L) : Either<L, Nothing>
    data class Right<R>(val value: R) : Either<Nothing, R>

    /** f + id */
    infix fun <K> mapLeft(f: (L) -> K): Either<K, R> = when (this) {
        is Left -> Left(f(value))
        is Right -> this
    }

    /** id + g */
    infix fun <S> mapRight(g: (R) -> S): Either<L, S> = when (this) {
        is Left -> this
        is Right -> Right(g(value))
    }

    /** Symmetry A + B → B + A. Its own inverse. */
    fun switch(): Either<R, L> = when (this) {
        is Left -> Right(value)
        is Right -> Left(value)
    }
}

/** L + (L + R) → L + R */
fun <L, R> Either<L, Either<L, R>>.multLeft(): Either<L, R> = when (this) {
    is Either.Left -> this
    is Either.Right -> value
}

/** (L + R) + R → L + R */
fun <L, R> Either<Either<L, R>, R>.multRight(): Either<L, R> = when (this) {
    is Either.Left -> value
    is Either.Right -> this
}

fun <K, L, R> liftLeft(f: (K) -> L): (Either<K, R>) -> Either<L, R> = { it mapLeft f }

fun <K, L, R> liftRight(g: (K) -> L): (Either<R, K>) -> Either<R, L> = { it mapRight g }

fun <L, R> multLeft(): (Either<L, Either<L, R>>) -> Either<L, R> = { it.multLeft() }

fun <L, R> multRight(): (Either<Either<L, R>, R>) -> Either<L, R> = { it.multRight() }

fun <L, R> switch(): (Either<L, R>) -> Either<R, L> = { it.switch() }

fun <A, B, C, D> Either<A, B>.bimap(left: (A) -> C, right: (B) -> D): Either<C, D> =
    mapLeft(left).mapRight(right)

/** (f + g)(Left(a)) = Left(f(a)), (f + g)(Right(b)) = Right(g(b)). */
operator fun <A, B, C, D> ((A) -> C).plus(g: (B) -> D): (Either<A, B>) -> Either<C, D> =
    { it.bimap(this, g) }

/** The canonical isomorphism preserves both injections. Inverse of [toEither]. */
fun <A, B> Either<A, B>.toSum2(): Sum2<A, B> = when (this) {
    is Either.Left -> Sum2.Left(value)
    is Either.Right -> Sum2.Right(value)
}

/** Inverse of [toSum2]. */
fun <A, B> Sum2<A, B>.toEither(): Either<A, B> = when (this) {
    is Sum2.Left -> Either.Left(value)
    is Sum2.Right -> Either.Right(value)
}

/** Fix L. Right is the unit, and multLeft collapses the two copies of L. */
infix fun <L, A, B> Either<L, A>.bindRight(f: (A) -> Either<L, B>): Either<L, B> =
    mapRight(f).multLeft()

/** Fix R. Left is the unit, and multRight collapses the two copies of R. */
infix fun <R, A, B> Either<A, R>.bindLeft(f: (A) -> Either<B, R>): Either<B, R> =
    mapLeft(f).multRight()

/**
 * Curried application. A bare Right fixes L to Nothing before the value arrives;
 * widen the receiver first, or use the direct overload to infer from both operands.
 */
fun <L, A, B> Either<L, (A) -> B>.applyRight(): (Either<L, A>) -> Either<L, B> =
    { value -> this.applyRight(value) }

/** Apply a Right function to a Right value, preserving the function's Left first. */
fun <L, A, B> Either<L, (A) -> B>.applyRight(value: Either<L, A>): Either<L, B> =
    this bindRight { f -> value mapRight f }

/**
 * Curried application. A bare Left fixes R to Nothing before the value arrives;
 * the direct overload lets both operands determine the rejection type instead.
 */
fun <R, A, B> Either<(A) -> B, R>.applyLeft(): (Either<A, R>) -> Either<B, R> =
    { value -> this.applyLeft(value) }

/** Apply a Left function to a Left value, preserving the function's Right first. */
fun <R, A, B> Either<(A) -> B, R>.applyLeft(value: Either<A, R>): Either<B, R> =
    this bindLeft { f -> value mapLeft f }
