package evoleq.toolkit.types

import evoleq.toolkit.types.Either.Left
import evoleq.toolkit.types.Either.Right
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class EitherTest {
    private val values: List<Either<Int, String>> = listOf(Left(2), Right("abc"))
    private val f: (Int) -> Int = { it + 1 }
    private val g: (String) -> Int = String::length

    @Test fun onlyTheSelectedBranchRuns() {
        val (left, right) = values
        assertSame(left, left mapRight { error("unreachable") })
        assertSame(right, right mapLeft { error("unreachable") })
        assertEquals(Left(3), left mapLeft f)
        assertEquals(Right(3), right mapRight g)
        assertEquals(Right(2), left.switch())
        assertEquals(Left("abc"), right.switch())
    }

    @Test fun identityCompositionAndSymmetry() {
        val double: (Int) -> Int = { 2 * it }
        val left: (Either<Int, String>) -> Either<Int, String> = liftLeft(f)
        val right: (Either<Int, String>) -> Either<Int, Int> = liftRight(g)
        for (x in values) {
            assertEquals(x, x.mapLeft { it }.mapRight { it })
            assertEquals(x, switch<String, Int>()(x.switch()))
            assertEquals(x.mapLeft { double(f(it)) }, left(x).mapLeft(double))
            assertEquals(x.mapRight { double(g(it)) }, right(x).mapRight(double))
            assertEquals(right(left(x)), (f + g)(x))
            assertEquals(x.mapRight(g).mapLeft(f), x.bimap(f, g))
            assertEquals((g + f)(x.switch()), (f + g)(x).switch())
        }
    }

    @Test fun bothJoinsPreserveEachInjectionAndAssociate() {
        val cases: List<Either<Int, Either<Int, Either<Int, String>>>> =
            listOf(Left(1), Right(Left(2)), Right(Right(Left(3))), Right(Right(Right("x"))))
        val expected: List<Either<Int, String>> = listOf(Left(1), Left(2), Left(3), Right("x"))
        for ((x, result) in cases.zip(expected)) {
            assertEquals(result, x.multLeft().multLeft())
            assertEquals(result, x.mapRight(multLeft<Int, String>()).multLeft())
            val y = x.mapRight { it.mapRight { inner -> inner.switch() }.switch() }.switch()
            assertEquals(result.switch(), y.multRight().multRight())
            assertEquals(result.switch(), y.mapLeft(multRight<String, Int>()).multRight())
        }
        for (x in values) {
            assertEquals(x, Right(x).multLeft())
            assertEquals(x, Left(x).multRight())
            assertEquals(x, x.mapRight { Right(it) }.multLeft())
            assertEquals(x, x.mapLeft { Left(it) }.multRight())
        }
    }

    @Test fun conversionsPreserveCasesAndValues() {
        for (x in values) {
            assertEquals(x, x.toSum2().toEither())
            assertEquals(x.bimap(f, g).toSum2(), x.toSum2().bimap(f, g))
        }
        val sums: List<Sum2<Int, String>> = listOf(Sum2.Left(2), Sum2.Right("abc"))
        for (s in sums) assertEquals(s, s.toEither().toSum2())
        assertEquals(Sum2.Left(2), values.first().toSum2())
    }
}
