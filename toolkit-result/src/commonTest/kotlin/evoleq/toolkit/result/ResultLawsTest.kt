package evoleq.toolkit.result

import kotlin.test.Test
import kotlin.test.assertEquals

/** Solawi Bid's Result algebra, observed on pure total arrows including explicit failures. */
class ResultLawsTest {
    private val values = listOf(Result.Failure.Message("value"), Result.Return(-1), Result.Return(0), Result.Return(2))
    private val inc: (Int) -> Int = { it + 1 }
    private val twice: (Int) -> Int = { it * 2 }

    @Test fun monadLaws() {
        val f: (Int) -> Result<Int> = { if (it < 0) Result.Failure.Message("f") else Result.Return(inc(it)) }
        val g: (Int) -> Result<Int> = { if (it == 1) Result.Failure.Message("g") else Result.Return(twice(it)) }
        for (x in listOf(-1, 0, 2)) assertEquals(f(x), Result.Return(x) bind f)
        for (m in values) {
            assertEquals(m, m bind { Result.Return(it) })
            assertEquals((m bind f) bind g, m bind { f(it) bind g })
        }
    }

    @Test fun applicativeLaws() {
        val id: (Int) -> Int = { it }
        val compose: ((Int) -> Int) -> ((Int) -> Int) -> (Int) -> Int =
            { f -> { g -> { x -> f(g(x)) } } }
        val functions = listOf(Result.Failure.Message("function"), Result.Return(inc), Result.Return(twice))
        val atTwo: ((Int) -> Int) -> Int = { it(2) }
        assertEquals(Result.Return(inc(2)), Result.Return(inc).apply()(Result.Return(2)))
        for (u in functions) assertEquals(u.apply()(Result.Return(2)), Result.Return(atTwo).apply()(u))
        for (w in values) {
            assertEquals(w, Result.Return(id).apply()(w))
            assertEquals(w.map(inc), Result.Return(inc).apply()(w))
            for (u in functions) for (v in functions) {
                assertEquals(Result.Return(compose).apply()(u).apply()(v).apply()(w), u.apply()(v.apply()(w)))
            }
        }
        assertEquals(Result.Failure.Message("function"), functions.first().apply()(values.first()))
    }
}
