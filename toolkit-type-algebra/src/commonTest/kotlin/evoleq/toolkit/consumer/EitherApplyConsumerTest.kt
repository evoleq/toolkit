package evoleq.toolkit.consumer

import evoleq.toolkit.types.Either
import evoleq.toolkit.types.Either.Left
import evoleq.toolkit.types.Either.Right
import evoleq.toolkit.types.applyLeft
import evoleq.toolkit.types.applyRight
import kotlin.test.Test
import kotlin.test.assertEquals

class EitherApplyConsumerTest {
    @Test fun directArgumentsInferBothInjectionsWithoutWideningHelpers() {
        val calls = mutableListOf<Int>()
        val inc: (Int) -> Int = { calls.add(it); it + 1 }
        val rightSuccess = Right(inc).applyRight(Right(2))
        val rightFailure = Right(inc).applyRight(Left("argument"))
        val leftSuccess = Left(inc).applyLeft(Left(3))
        val leftFailure = Left(inc).applyLeft(Right("argument"))
        assertEquals(Right(3), rightSuccess)
        assertEquals(Left("argument"), rightFailure)
        assertEquals(Left(4), leftSuccess)
        assertEquals(Right("argument"), leftFailure)
        assertEquals(listOf(2, 3), calls)
    }

    @Test fun functionFailurePrecedesArgumentFailureOnBothSides() {
        val rightFunction: Either<String, (Int) -> Int> = Left("function")
        val leftFunction: Either<(Int) -> Int, String> = Right("function")
        assertEquals(Left("function"), rightFunction.applyRight(Left("argument")))
        assertEquals(Left("function"), rightFunction.applyRight(Right(1)))
        assertEquals(Right("function"), leftFunction.applyLeft(Right("argument")))
        assertEquals(Right("function"), leftFunction.applyLeft(Left(1)))
        assertEquals(rightFunction.applyRight()(Left("argument")),
            rightFunction.applyRight(Left("argument")))
        assertEquals(leftFunction.applyLeft()(Right("argument")),
            leftFunction.applyLeft(Right("argument")))
    }
}
