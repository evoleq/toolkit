package evoleq.toolkit.types

import evoleq.toolkit.types.Option.None
import evoleq.toolkit.types.Option.Some
import kotlin.test.Test
import kotlin.test.assertEquals

class OptionLawsTest {
    private val values = listOf(None, Some(-1), Some(0), Some(2))
    private val inc: (Int) -> Int = { it + 1 }
    private val twice: (Int) -> Int = { it * 2 }
    private val functions = listOf(None, Some(inc), Some(twice))

    @Test fun monadLawsAndCompatibilityWithEither() {
        val f: (Int) -> Option<Int> = { if (it < 0) None else Some(inc(it)) }
        val g: (Int) -> Option<Int> = { if (it == 1) None else Some(twice(it)) }
        for (x in listOf(-1, 0, 2)) assertEquals(f(x), Option.Return(x) bind f)
        for (m in values) {
            assertEquals(m, m bind { Option.Return(it) })
            assertEquals((m bind f) bind g, m bind { f(it) bind g })
            assertEquals((m bind f).toEither(), m.toEither() bindRight { f(it).toEither() })
        }
        assertEquals(Some(null), Some(Some(null)).multiply())
    }

    @Test fun applicativeIdentityHomomorphismInterchangeAndComposition() {
        val id: (Int) -> Int = { it }
        val compose: ((Int) -> Int) -> ((Int) -> Int) -> (Int) -> Int =
            { f -> { g -> { x -> f(g(x)) } } }
        for (x in listOf(-1, 0, 2)) {
            assertEquals(Option.Return(inc(x)), Option.Return(inc).apply()(Option.Return(x)))
            val atX: ((Int) -> Int) -> Int = { it(x) }
            for (u in functions) assertEquals(u.apply()(Some(x)), Some(atX).apply()(u))
        }
        for (w in values) {
            assertEquals(w, Some(id).apply()(w))
            assertEquals(w.map(inc), Some(inc).apply()(w))
            for (u in functions) {
                assertEquals(u.apply()(w).toEither(), u.toEither().applyRight()(w.toEither()))
                for (v in functions) {
                    assertEquals(Some(compose).apply()(u).apply()(v).apply()(w), u.apply()(v.apply()(w)))
                }
            }
        }
    }
}
