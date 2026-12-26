package evoleq.toolkit.core.continuation

import evoleq.toolkit.types.Either
import kotlin.test.Test
import kotlin.test.assertEquals

class ContTest {
    private val finals: List<(Int) -> String> = listOf(
        { "value=$it" }, { "square=${it * it}" }, { "constant" }
    )
    // Observe ordinary return, repeated continuation use, and early escape extensionally.
    private val computations: List<Cont<String, Int>> = listOf(
        Return(3), Cont { k -> "[${k(2)}|${k(5)}]" }, Cont { "escaped" }
    )

    @Test fun functorIdentityAndComposition() {
        val f: (Int) -> Int = { it + 2 }
        val g: (Int) -> Int = { it * 3 }
        for (m in computations) for (k in finals) {
            assertEquals(m(k), m.map { it }(k))
            assertEquals(m.map { g(f(it)) }(k), m.map(f).map(g)(k))
        }
    }

    @Test fun monadIdentitiesAndExplicitGrouping() {
        val f: KlCont<String, Int, Int> = { a -> Cont { k -> "f(${k(a + 1)},${k(a - 1)})" } }
        val g: KlCont<String, Int, Int> = { a ->
            if (a < 0) Cont { "stopped" } else Return(a * 2)
        }
        for (k in finals) {
            for (a in listOf(-2, 0, 4)) {
                assertEquals(f(a)(k), (Return<String, Int>(a) bind f)(k))
            }
            for (m in computations) {
                assertEquals(m(k), (m bind { Return<String, Int>(it) })(k))
                assertEquals(((m bind f) bind g)(k), (m bind { a -> f(a) bind g })(k))
                assertEquals((m bind f)(k), (m * f)(k))
            }
        }
    }

    @Test fun multiplicationPassesTheFinalContinuationToTheInnerComputation() {
        val nested = Cont<String, Cont<String, Int>> { outer ->
            "outer[${outer(Cont { inner -> "inner[${inner(7)}]" })}]"
        }
        assertEquals("outer[inner[value=7]]", nested.multiply()({ "value=$it" }))
    }

    // A pure model of an OK/Cancel dialog, following Prism's Left-success convention.
    private fun dialog(answer: Either<String, Unit>): Cont<Either<String, Unit>, String> =
        Cont { next ->
            when (answer) {
                is Either.Left -> next(answer.value)
                is Either.Right -> answer
            }
        }

    @Test fun okContinuesAndCancelSkipsDownstreamWork() {
        val decorate: KlCont<Either<String, Unit>, String, String> = { Return("saved:$it") }
        val finish: (String) -> Either<String, Unit> = { Either.Left(it) }
        assertEquals(Either.Left("saved:draft"), (dialog(Either.Left("draft")) * decorate)(finish))
        val forbidden: KlCont<Either<String, Unit>, String, String> = {
            error("Cancel must skip downstream work")
        }
        assertEquals(Either.Right(Unit), (dialog(Either.Right(Unit)) * forbidden) {
            error("Cancel must skip the final continuation")
        })
    }
}
