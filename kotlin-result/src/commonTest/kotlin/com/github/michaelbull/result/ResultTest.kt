package com.github.michaelbull.result

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class ResultTest {

    class AsOk {

        @Test
        fun returnsSameResultIfOk() {
            val result: Result<Int, String> = Ok(1)
            val ok: Result<Int, Nothing> = result.asOk()

            assertEquals(
                expected = Ok(1),
                actual = ok,
            )
        }
    }

    class AsErr {

        @Test
        fun returnsSameResultIfErr() {
            val result: Result<Int, String> = Err("example")
            val err: Result<Nothing, String> = result.asErr()

            assertEquals(
                expected = Err("example"),
                actual = err,
            )
        }
    }

    class Component1 {

        @Test
        fun returnsValueIfOk() {
            val result: Result<String, Int> = Ok("example")

            assertEquals(
                expected = "example",
                actual = result.component1(),
            )
        }

        @Test
        fun returnsNullIfErr() {
            val result: Result<String, Int> = Err(1)

            assertNull(result.component1())
        }
    }

    class Component2 {

        @Test
        fun returnsNullIfOk() {
            val result: Result<String, Int> = Ok("example")

            assertNull(result.component2())
        }

        @Test
        fun returnsErrorIfErr() {
            val result: Result<String, Int> = Err(1)

            assertEquals(
                expected = 1,
                actual = result.component2(),
            )
        }
    }

    class Equals {

        @Test
        fun returnsTrueIfBothOkWithEqualValues() {
            assertEquals<Result<List<Int>, String>>(
                expected = Ok(listOf(1, 2)),
                actual = Ok(listOf(1, 2)),
            )
        }

        @Test
        fun returnsTrueIfBothErrWithEqualErrors() {
            assertEquals<Result<Int, List<String>>>(
                expected = Err(listOf("example")),
                actual = Err(listOf("example")),
            )
        }

        @Test
        fun returnsFalseIfOkAndErrHoldEqualObjects() {
            assertNotEquals<Result<String, String>>(
                illegal = Ok("example"),
                actual = Err("example"),
            )
        }

        @Test
        fun returnsFalseIfBothOkWithDifferentValues() {
            assertNotEquals<Result<Int, String>>(
                illegal = Ok(1),
                actual = Ok(2),
            )
        }
    }

    class HashCode {

        @Test
        fun returnsSameHashCodeIfBothOkWithEqualValues() {
            val first: Result<List<Int>, String> = Ok(listOf(1, 2))
            val second: Result<List<Int>, String> = Ok(listOf(1, 2))

            assertEquals(
                expected = first.hashCode(),
                actual = second.hashCode(),
            )
        }

        @Test
        fun returnsSameHashCodeIfBothErrWithEqualErrors() {
            val first: Result<Int, List<String>> = Err(listOf("example"))
            val second: Result<Int, List<String>> = Err(listOf("example"))

            assertEquals(
                expected = first.hashCode(),
                actual = second.hashCode(),
            )
        }
    }

    class ToString {

        @Test
        fun returnsOkWithValueIfOk() {
            val result: Result<String, Int> = Ok("example")

            assertEquals(
                expected = "Ok(example)",
                actual = result.toString(),
            )
        }

        @Test
        fun returnsErrWithErrorIfErr() {
            val result: Result<String, Int> = Err(1)

            assertEquals(
                expected = "Err(1)",
                actual = result.toString(),
            )
        }
    }
}
