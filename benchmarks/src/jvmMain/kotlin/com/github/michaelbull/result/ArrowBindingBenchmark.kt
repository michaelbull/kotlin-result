package com.github.michaelbull.result

import arrow.core.Either
import arrow.core.left
import arrow.core.raise.either
import arrow.core.right
import kotlinx.benchmark.Benchmark
import kotlinx.benchmark.BenchmarkMode
import kotlinx.benchmark.BenchmarkTimeUnit
import kotlinx.benchmark.Blackhole
import kotlinx.benchmark.Mode
import kotlinx.benchmark.OutputTimeUnit
import kotlinx.benchmark.Scope
import kotlinx.benchmark.State

/**
 * Measures Arrow's [either] block with two binds, as the counterpart of [BindingBenchmark].
 *
 * The providers read mutable state. A provider that returns a constant lets the compiler fold the
 * whole block into a constant, and the benchmark then measures nothing.
 */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.Throughput)
@OutputTimeUnit(BenchmarkTimeUnit.MILLISECONDS)
class ArrowBindingBenchmark {

    private var x: Either<Error, Int> = 1.right()
    private var y: Either<Error, Int> = 2.right()
    private var z: Either<Error, Int> = Error.left()

    @Benchmark
    fun arrowEitherSuccess(blackhole: Blackhole) {
        val result: Either<Error, Int> = either {
            val x = arrowProvideX().bind()
            val y = arrowProvideY().bind()
            x + y
        }

        blackhole.consume(result)
    }

    @Benchmark
    fun arrowEitherFailure(blackhole: Blackhole) {
        val result: Either<Error, Int> = either {
            val x = arrowProvideX().bind()
            val z = arrowProvideZ().bind()
            x + z
        }

        blackhole.consume(result)
    }

    private object Error

    private fun arrowProvideX(): Either<Error, Int> = x
    private fun arrowProvideY(): Either<Error, Int> = y
    private fun arrowProvideZ(): Either<Error, Int> = z
}
