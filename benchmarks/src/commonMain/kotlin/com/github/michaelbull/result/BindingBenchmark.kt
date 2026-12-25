package com.github.michaelbull.result

import kotlinx.benchmark.Benchmark
import kotlinx.benchmark.BenchmarkMode
import kotlinx.benchmark.BenchmarkTimeUnit
import kotlinx.benchmark.Blackhole
import kotlinx.benchmark.Mode
import kotlinx.benchmark.OutputTimeUnit
import kotlinx.benchmark.Scope
import kotlinx.benchmark.State

/**
 * Measures a [binding] block with two binds.
 *
 * The providers read mutable state. A provider that returns a constant lets the compiler fold the
 * whole block into a constant, and the benchmark then measures nothing.
 */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.Throughput)
@OutputTimeUnit(BenchmarkTimeUnit.MILLISECONDS)
class BindingBenchmark {

    private var x: Result<Int, Error> = Ok(1)
    private var y: Result<Int, Error> = Ok(2)
    private var z: Result<Int, Error> = Err(Error)

    @Benchmark
    fun bindingSuccess(blackhole: Blackhole) {
        val result: Result<Int, Error> = binding {
            val x = provideX().bind()
            val y = provideY().bind()
            x + y
        }

        blackhole.consume(result)
    }

    @Benchmark
    fun bindingFailure(blackhole: Blackhole) {
        val result: Result<Int, Error> = binding {
            val x = provideX().bind()
            val z = provideZ().bind()
            x + z
        }

        blackhole.consume(result)
    }

    private object Error

    private fun provideX(): Result<Int, Error> = x
    private fun provideY(): Result<Int, Error> = y
    private fun provideZ(): Result<Int, Error> = z
}
