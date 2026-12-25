package com.github.michaelbull.result

import arrow.core.Either
import arrow.core.raise.either
import arrow.core.right
import com.github.michaelbull.result.coroutines.coroutineBinding
import kotlinx.benchmark.Benchmark
import kotlinx.benchmark.BenchmarkMode
import kotlinx.benchmark.BenchmarkTimeUnit
import kotlinx.benchmark.Blackhole
import kotlinx.benchmark.Mode
import kotlinx.benchmark.OutputTimeUnit
import kotlinx.benchmark.Scope
import kotlinx.benchmark.State
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.runBlocking

/**
 * Measures [binding] and [coroutineBinding] against Arrow's [either] block, with and without
 * [async].
 *
 * The providers read mutable state, so that the compiler cannot fold a block into a constant. They
 * do not sleep or delay: a provider that waits makes every benchmark measure the wait.
 */
@State(Scope.Benchmark)
@BenchmarkMode(Mode.AverageTime)
@OutputTimeUnit(BenchmarkTimeUnit.NANOSECONDS)
class CoroutineBindingBenchmark {

    private var x: Result<Int, Error> = Ok(1)
    private var y: Result<Int, Error> = Ok(2)
    private var arrowX: Either<Error, Int> = 1.right()
    private var arrowY: Either<Error, Int> = 2.right()

    @Benchmark
    fun nonSuspendableBinding(blackhole: Blackhole) {
        blackhole.consume(nonSuspend().get())
    }

    @Benchmark
    fun suspendableBinding(blackhole: Blackhole) = runBlocking {
        blackhole.consume(withSuspend().get())
    }

    @Benchmark
    fun asyncSuspendableBinding(blackhole: Blackhole) = runBlocking {
        blackhole.consume(withAsyncSuspend().get())
    }

    @Benchmark
    fun arrowNonSuspendableBinding(blackhole: Blackhole) {
        blackhole.consume(arrowNonSuspend().getOrNull())
    }

    @Benchmark
    fun arrowSuspendableBinding(blackhole: Blackhole) = runBlocking {
        blackhole.consume(arrowWithSuspend().getOrNull())
    }

    @Benchmark
    fun arrowAsyncSuspendableBinding(blackhole: Blackhole) = runBlocking {
        blackhole.consume(arrowWithAsyncSuspend().getOrNull())
    }

    private object Error

    private fun nonSuspend(): Result<Int, Error> = binding {
        val x = provideXBlocking().bind()
        val y = provideYBlocking().bind()
        x + y
    }

    private suspend fun withSuspend(): Result<Int, Error> = coroutineBinding {
        val x = provideX().bind()
        val y = provideY().bind()
        x + y
    }

    private suspend fun withAsyncSuspend(): Result<Int, Error> = coroutineBinding {
        val x = async { provideX() }
        val y = async { provideY() }
        x.await() + y.await()
    }

    private fun provideXBlocking(): Result<Int, Error> = x
    private fun provideYBlocking(): Result<Int, Error> = y

    @Suppress("RedundantSuspendModifier")
    private suspend fun provideX(): Result<Int, Error> = x

    @Suppress("RedundantSuspendModifier")
    private suspend fun provideY(): Result<Int, Error> = y

    private fun arrowNonSuspend(): Either<Error, Int> = either {
        val x = arrowProvideXBlocking().bind()
        val y = arrowProvideYBlocking().bind()
        x + y
    }

    private suspend fun arrowWithSuspend(): Either<Error, Int> = either {
        val x = arrowProvideX().bind()
        val y = arrowProvideY().bind()
        x + y
    }

    private suspend fun arrowWithAsyncSuspend(): Either<Error, Int> = either {
        coroutineScope {
            val x = async { arrowProvideX().bind() }
            val y = async { arrowProvideY().bind() }
            x.await() + y.await()
        }
    }

    private fun arrowProvideXBlocking(): Either<Error, Int> = arrowX
    private fun arrowProvideYBlocking(): Either<Error, Int> = arrowY

    @Suppress("RedundantSuspendModifier")
    private suspend fun arrowProvideX(): Either<Error, Int> = arrowX

    @Suppress("RedundantSuspendModifier")
    private suspend fun arrowProvideY(): Either<Error, Int> = arrowY
}
