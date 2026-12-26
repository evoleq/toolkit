package evoleq.toolkit.types

import evoleq.toolkit.types.Either.Left
import evoleq.toolkit.types.Either.Right
import kotlin.test.Test
import kotlin.test.assertEquals

class EitherLawsTest {
    private fun <A> right(a: A): Either<String, A> = Right(a)
    private fun <A> left(a: A): Either<A, String> = Left(a)
    private val values = listOf(Left("value"), Right(-1), Right(0), Right(2))
    private val inc: (Int) -> Int = { it + 1 }
    private val twice: (Int) -> Int = { it * 2 }
    private val functions = listOf(Left("function"), Right(inc), Right(twice))

    @Test fun monadLawsOnBothSides() {
        val f: (Int) -> Either<String, Int> = { if (it < 0) Left("f") else Right(inc(it)) }
        val g: (Int) -> Either<String, Int> = { if (it == 1) Left("g") else Right(twice(it)) }
        val l = { x: Int -> f(x).switch() }
        val r = { x: Int -> g(x).switch() }
        for (x in listOf(-1, 0, 2)) {
            assertEquals(f(x), Right(x) bindRight f)
            assertEquals(l(x), Left(x) bindLeft l)
        }
        for (m in values) {
            val n = m.switch()
            assertEquals(m, m bindRight { Right(it) })
            assertEquals(n, n bindLeft { Left(it) })
            assertEquals((m bindRight f) bindRight g, m bindRight { f(it) bindRight g })
            assertEquals((n bindLeft l) bindLeft r, n bindLeft { l(it) bindLeft r })
            assertEquals((m bindRight f).switch(), n bindLeft l)
        }
    }

    @Test fun applicativeLawsOnBothSides() {
        val id: (Int) -> Int = { it }
        val compose: ((Int) -> Int) -> ((Int) -> Int) -> (Int) -> Int =
            { f -> { g -> { x -> f(g(x)) } } }
        for (x in listOf(-1, 0, 2)) {
            assertEquals(Right(inc(x)), Right(inc).applyRight()(Right(x)))
            assertEquals(Left(inc(x)), Left(inc).applyLeft()(Left(x)))
            val atX: ((Int) -> Int) -> Int = { it(x) }
            for (u in functions) {
                assertEquals(u.applyRight()(Right(x)), right(atX).applyRight()(u))
                assertEquals(u.switch().applyLeft()(Left(x)), left(atX).applyLeft()(u.switch()))
            }
        }
        for (w in values) {
            assertEquals(w, right(id).applyRight()(w))
            assertEquals(w.switch(), left(id).applyLeft()(w.switch()))
            for (u in functions) {
                assertEquals(u.applyRight()(w).switch(), u.switch().applyLeft()(w.switch()))
                for (v in functions) {
                    assertEquals(right(compose).applyRight()(u).applyRight()(v).applyRight()(w),
                        u.applyRight()(v.applyRight()(w)))
                    assertEquals(left(compose).applyLeft()(u.switch()).applyLeft()(v.switch()).applyLeft()(w.switch()),
                        u.switch().applyLeft()(v.switch().applyLeft()(w.switch())))
                }
            }
        }
        assertEquals(Left("function"), functions.first().applyRight()(values.first()))
    }
}
