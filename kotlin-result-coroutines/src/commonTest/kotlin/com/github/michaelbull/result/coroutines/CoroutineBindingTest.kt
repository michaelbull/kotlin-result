package com.github.michaelbull.result.coroutines

import com.github.michaelbull.result.Err
import com.github.michaelbull.result.Ok
import com.github.michaelbull.result.Result
import com.github.michaelbull.result.getError
import com.github.michaelbull.result.getOr
import com.github.michaelbull.result.runCatching
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.milliseconds

class CoroutineBindingTest {

    private sealed interface BindingError {
        data object BindingErrorA : BindingError
        data object BindingErrorB : BindingError
        data object BindingErrorC : BindingError
    }

    @Test
    fun returnsOkIfAllBindsSuccessful() = runTest {
        suspend fun provideX(): Result<Int, BindingError> {
            delay(1.milliseconds)
            return Ok(1)
        }

        suspend fun provideY(): Result<Int, BindingError> {
            delay(1.milliseconds)
            return Ok(2)
        }

        val result: Result<Int, BindingError> = coroutineBinding {
            val x = provideX().bind()
            val y = provideY().bind()
            x + y
        }

        assertEquals(
            expected = Ok(3),
            actual = result,
        )
    }

    @Test
    fun returnsOkIfAllBindsOfDifferentTypeAreSuccessful() = runTest {
        suspend fun provideX(): Result<String, BindingError> {
            delay(1.milliseconds)
            return Ok("1")
        }

        suspend fun provideY(x: Int): Result<Int, BindingError> {
            delay(1.milliseconds)
            return Ok(x + 2)
        }

        val result: Result<Int, BindingError> = coroutineBinding {
            val x = provideX().bind()
            val y = provideY(x.toInt()).bind()
            y
        }

        assertEquals(
            expected = Ok(3),
            actual = result,
        )
    }

    @Test
    fun returnsFirstErrIfBindingFailed() = runTest {
        suspend fun provideX(): Result<Int, BindingError> {
            delay(1.milliseconds)
            return Ok(1)
        }

        suspend fun provideY(): Result<Int, BindingError> {
            delay(1.milliseconds)
            return Err(BindingError.BindingErrorA)
        }

        suspend fun provideZ(): Result<Int, BindingError> {
            delay(1.milliseconds)
            return Ok(2)
        }

        val result: Result<Int, BindingError> = coroutineBinding {
            val x = provideX().bind()
            val y = provideY().bind()
            val z = provideZ().bind()
            x + y + z
        }

        assertEquals(
            expected = Err(BindingError.BindingErrorA),
            actual = result,
        )
    }

    @Test
    fun returnsStateChangedUntilFirstBindFailed() = runTest {
        var xStateChange = false
        var yStateChange = false
        var zStateChange = false

        suspend fun provideX(): Result<Int, BindingError> {
            delay(1.milliseconds)
            xStateChange = true
            return Ok(1)
        }

        suspend fun provideY(): Result<Int, BindingError> {
            delay(10.milliseconds)
            yStateChange = true
            return Err(BindingError.BindingErrorA)
        }

        suspend fun provideZ(): Result<Int, BindingError> {
            delay(1.milliseconds)
            zStateChange = true
            return Err(BindingError.BindingErrorA)
        }

        val result: Result<Int, BindingError> = coroutineBinding {
            val x = provideX().bind()
            val y = provideY().bind()
            val z = provideZ().bind()
            x + y + z
        }

        assertEquals(
            expected = Err(BindingError.BindingErrorA),
            actual = result,
        )

        assertTrue(xStateChange)
        assertTrue(yStateChange)
        assertFalse(zStateChange)
    }

    @Test
    fun returnsFirstErrIfBindingsOfDifferentTypesFailed() = runTest {
        suspend fun provideX(): Result<Int, BindingError> {
            delay(1.milliseconds)
            return Ok(1)
        }

        suspend fun provideY(): Result<String, BindingError> {
            delay(1.milliseconds)
            return Err(BindingError.BindingErrorA)
        }

        suspend fun provideZ(): Result<Int, BindingError> {
            delay(1.milliseconds)
            return Ok(2)
        }

        val result: Result<Int, BindingError> = coroutineBinding {
            val x = provideX().bind()
            val y = provideY().bind()
            val z = provideZ().bind()
            x + y.toInt() + z
        }

        assertEquals(
            expected = Err(BindingError.BindingErrorA),
            actual = result,
        )
    }

    @Test
    fun shouldHandleExceptionsWithMultipleNestedBindings() = runTest {
        val result: Result<Int, BindingError> = coroutineBinding {
            val b: Result<Int, BindingError> = coroutineBinding {
                val c: Result<Int, BindingError> = coroutineBinding {
                    Err(BindingError.BindingErrorC).bind()
                }

                assertEquals(Err(BindingError.BindingErrorC), c)

                Ok(2).bind()
            }

            assertEquals(Ok(2), b)

            Err(BindingError.BindingErrorB).bind()
        }

        assertEquals(
            expected = Err(BindingError.BindingErrorB),
            actual = result,
        )
    }

    @Test
    fun returnsErrIfRunCatchingSwallowsFailedBind() = runTest {
        suspend fun provideX(): Result<Int, BindingError> {
            delay(1.milliseconds)
            return Err(BindingError.BindingErrorA)
        }

        val result: Result<Int, BindingError> = coroutineBinding {
            val caught: Result<Int, Throwable> = runCatching {
                provideX().bind()
            }

            caught.getOr(42)
        }

        assertEquals(
            expected = Err(BindingError.BindingErrorA),
            actual = result,
        )
    }

    @Test
    fun returnsBoundErrIfManyAsyncBindsFailConcurrently() = runTest {
        val errors = (0..<8).toList()

        val results = withContext(Dispatchers.Default) {
            (1..2_000).map {
                coroutineBinding<Unit, Int> {
                    val gate = CompletableDeferred<Unit>()

                    for (error in errors) {
                        val _ = async {
                            gate.await()
                            Err(error)
                        }
                    }

                    val _ = gate.complete(Unit)
                }
            }
        }

        assertEquals(
            expected = emptyList(),
            actual = results.filterNot { result -> result.getError() in errors },
        )
    }

    @Test
    fun bindingCancellationExceptionHasMessage() {
        assertNotNull(BindingCancellationException().message)
    }
}
