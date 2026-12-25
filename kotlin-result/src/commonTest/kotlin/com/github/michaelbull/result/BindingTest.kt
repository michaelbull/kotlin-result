package com.github.michaelbull.result

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull

class BindingTest {

    object BindingError

    @Test
    fun returnsOkIfAllBindsSuccessful() {
        fun provideX(): Result<Int, BindingError> = Ok(1)
        fun provideY(): Result<Int, BindingError> = Ok(2)

        val result = binding {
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
    fun returnsOkIfAllBindsOfDifferentTypeAreSuccessful() {
        fun provideX(): Result<String, BindingError> = Ok("1")
        fun provideY(x: Int): Result<Int, BindingError> = Ok(x + 2)

        val result = binding {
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
    fun returnsFirstErrIfBindingFailed() {
        fun provideX(): Result<Int, BindingError> = Ok(1)
        fun provideY(): Result<Int, BindingError> = Err(BindingError)
        fun provideZ(): Result<Int, BindingError> = Ok(2)

        val result = binding {
            val x = provideX().bind()
            val y = provideY().bind()
            val z = provideZ().bind()
            x + y + z
        }

        assertEquals(
            expected = Err(BindingError),
            actual = result,
        )
    }

    @Test
    fun returnsFirstErrIfBindingsOfDifferentTypesFailed() {
        fun provideX(): Result<Int, BindingError> = Ok(1)
        fun provideY(): Result<String, BindingError> = Err(BindingError)
        fun provideZ(): Result<Int, BindingError> = Ok(2)

        val result: Result<Int, BindingError> = binding {
            val x = provideX().bind()
            val y = provideY().bind()
            val z = provideZ().bind()
            x + y.toInt() + z
        }

        assertEquals(
            expected = Err(BindingError),
            actual = result,
        )
    }

    @Test
    fun runCatchingInsideBindingDoesNotSwallow() {
        fun provideX(): Result<Int, BindingError> = Err(BindingError)

        val result: Result<Int, BindingError> = binding {
            val caught: Result<Int, Throwable> = runCatching {
                provideX().bind()
            }

            caught.getOr(42)
        }

        assertEquals(
            expected = Err(BindingError),
            actual = result,
        )
    }

    @Test
    fun runCatchingInsideBindingTerminatesBlockIfBindingFailed() {
        fun provideX(): Result<Int, BindingError> = Err(BindingError)

        var reached = false

        val _: Result<Int, BindingError> = binding {
            val caught: Result<Int, Throwable> = runCatching {
                provideX().bind()
            }

            reached = true
            caught.getOr(42)
        }

        assertFalse(reached)
    }

    @Test
    fun runCatchingWithReceiverInsideBindingDoesNotSwallow() {
        fun provideX(): Result<Int, BindingError> = Err(BindingError)

        val result: Result<Int, BindingError> = binding {
            val caught: Result<Int, Throwable> = 42 runCatching {
                provideX().bind() + this
            }

            caught.getOr(42)
        }

        assertEquals(
            expected = Err(BindingError),
            actual = result,
        )
    }

    @Test
    fun mapCatchingInsideBindingDoesNotSwallow() {
        fun provideX(): Result<Int, BindingError> = Err(BindingError)

        val result: Result<Int, BindingError> = binding {
            val initial: Result<Int, Throwable> = Ok(1)

            val caught: Result<Int, Throwable> = initial.mapCatching { value ->
                value + provideX().bind()
            }

            caught.getOr(42)
        }

        assertEquals(
            expected = Err(BindingError),
            actual = result,
        )
    }

    @Test
    fun recoverCatchingInsideBindingDoesNotSwallow() {
        fun provideX(): Result<Int, BindingError> = Err(BindingError)

        val result: Result<Int, BindingError> = binding {
            val initial: Result<Int, Throwable> = Err(RuntimeException())

            val caught: Result<Int, Throwable> = initial.recoverCatching {
                provideX().bind()
            }

            caught.getOr(42)
        }

        assertEquals(
            expected = Err(BindingError),
            actual = result,
        )
    }

    @Test
    fun returnsErrIfStandardLibraryRunCatchingSwallowsFailedBind() {
        fun provideX(): Result<Int, BindingError> = Err(BindingError)

        val result: Result<Int, BindingError> = binding {
            val caught: kotlin.Result<Int> = kotlin.runCatching {
                provideX().bind()
            }

            caught.getOrDefault(42)
        }

        assertEquals(
            expected = Err(BindingError),
            actual = result,
        )
    }

    @Test
    fun returnsErrIfCatchSwallowsFailedBind() {
        fun provideX(): Result<Int, BindingError> = Err(BindingError)

        val result: Result<Int, BindingError> = binding {
            try {
                provideX().bind()
            } catch (_: Exception) {
                42
            }
        }

        assertEquals(
            expected = Err(BindingError),
            actual = result,
        )
    }

    @Test
    fun returnsFirstErrIfSwallowedBindIsFollowedByFailedBind() {
        fun provideX(): Result<Int, String> = Err("first")
        fun provideY(): Result<Int, String> = Err("second")

        val result: Result<Int, String> = binding {
            val x = try {
                provideX().bind()
            } catch (_: Exception) {
                1
            }

            val y = provideY().bind()
            x + y
        }

        assertEquals(
            expected = Err("first"),
            actual = result,
        )
    }

    @Test
    fun returnsErrOfNestedBindingToEnclosingBlock() {
        fun provideX(): Result<Int, String> = Err("inner")

        val result: Result<Int, BindingError> = binding {
            val inner: Result<Int, String> = binding {
                provideX().bind()
            }

            inner.getOr(1)
        }

        assertEquals(
            expected = Ok(1),
            actual = result,
        )
    }

    @Test
    fun returnsErrIfEnclosingScopeIsBoundInsideNestedBinding() {
        fun provideX(): Result<Int, String> = Err("outer")

        val result: Result<Int, String> = binding {
            val outer = this

            val inner: Result<Int, BindingError> = binding {
                with(outer) {
                    provideX().bind()
                }
            }

            inner.getOr(1)
        }

        assertEquals(
            expected = Err("outer"),
            actual = result,
        )
    }

    @Test
    fun rethrowsBindingExceptionThatNoBindThrew() {
        assertFailsWith<BindingException> {
            binding<Int, BindingError> {
                throw BindingException()
            }
        }
    }

    @Test
    fun bindingExceptionHasMessage() {
        assertNotNull(BindingException().message)
    }
}
