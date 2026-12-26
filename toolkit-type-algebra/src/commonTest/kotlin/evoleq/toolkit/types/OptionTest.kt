package evoleq.toolkit.types

import evoleq.toolkit.types.Either.Left
import evoleq.toolkit.types.Either.Right
import evoleq.toolkit.types.Option.None
import evoleq.toolkit.types.Option.Some
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class OptionTest {
    @Test fun bothInjectionsAndBothRoundTrips() {
        val forward = Option<String?>::toEither
        val backward = Either<Unit, String?>::toOption
        val options = listOf(None, Some(null), Some("value"))
        val sums = listOf(Left(Unit), Right(null), Right("value"))
        for ((option, sum) in options.zip(sums)) {
            assertEquals(sum, forward(option))
            assertEquals(option, backward(sum))
            assertEquals(option, backward(forward(option)))
            assertEquals(sum, forward(backward(sum)))
        }
    }

    @Test fun mappingPreservesAbsenceAndCommutesWithTheIsomorphism() {
        val options: List<Option<String?>> = listOf(None, Some(null), Some("abc"))
        val length: (String?) -> Int = { it?.length ?: 0 }
        val double: (Int) -> Int = { it * 2 }
        assertSame(None, None.map { error("absent") })
        assertEquals(Some(0), Some(null).map(length))
        for (x in options) {
            assertEquals(x, x.map { it })
            assertEquals(x.map { double(length(it)) }, x.map(length).map(double))
            assertEquals(x.toEither().mapRight(length), x.map(length).toEither())
        }
    }
}
