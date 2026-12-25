package com.github.michaelbull.result

import kotlin.contracts.InvocationKind
import kotlin.contracts.contract

@DslMarker
public annotation class BindingDsl

/**
 * Calls the specified function [block] with [BindingScope] as its receiver and returns its
 * [Result].
 *
 * When inside a binding [block], the [bind][BindingScope.bind] function is accessible on any
 * [Result]. Calling the [bind][BindingScope.bind] function will attempt to unwrap the [Result]
 * and locally return its [value][Result.value].
 *
 * If a [bind][BindingScope.bind] returns an error, the [block] will terminate immediately.
 *
 * The [block] is terminated by throwing a [BindingException], which must reach this function. Do
 * not call [bind][BindingScope.bind] inside [kotlin.runCatching], or inside a `try` that catches
 * [Exception] or [Throwable]. If the exception is caught inside the [block], the first error that
 * was bound is still returned, but the code that follows the failed
 * [bind][BindingScope.bind] has run.
 *
 * On the JVM the [BindingException] has no stack trace, so a failed [bind][BindingScope.bind] is
 * cheap. On other platforms throwing it is far more expensive than a successful
 * [bind][BindingScope.bind]. Where errors are frequent, such as validating each element of a large
 * collection, prefer functions that do not throw: [andThen], [zip] and the `try` family such as
 * [tryMap].
 *
 * Example:
 * ```
 * fun provideX(): Result<Int, ExampleErr> { ... }
 * fun provideY(): Result<Int, ExampleErr> { ... }
 *
 * val result: Result<Int, ExampleErr> = binding {
 *   val x = provideX().bind()
 *   val y = provideY().bind()
 *   x + y
 * }
 * ```
 */
public inline fun <V, E> binding(crossinline block: BindingScope<E>.() -> V): Result<V, E> {
    contract {
        callsInPlace(block, InvocationKind.AT_MOST_ONCE)
    }

    return with(BindingScopeImpl<E>()) {
        try {
            val value = block()
            result ?: Ok(value)
        } catch (ex: BindingException) {
            result ?: throw ex
        }
    }
}

/**
 * Thrown by [bind][BindingScope.bind] to terminate a [binding] block whose [Result]
 * [is an error][Result.isErr].
 *
 * It is used for control flow and carries no information about the error. It must reach the
 * enclosing [binding] call, so it should neither be caught nor thrown by calling code.
 */
public expect class BindingException() : Exception

internal const val BINDING_EXCEPTION_MESSAGE: String =
    "A binding block was short-circuited by bind(). This exception is used for control flow and " +
        "must reach the enclosing binding call: do not catch it, and do not call bind() after " +
        "the block has returned, for example from a lazy Sequence or a BindingScope that " +
        "outlived the block."

@BindingDsl
public interface BindingScope<E> {

    /**
     * Unwraps this [Result], returning the [value][Result.value] if [Ok], or short-circuiting
     * the enclosing [binding] block with the [error][Result.error] if [Err].
     *
     * This is functionally equivalent to Rust's
     * [`?` operator](https://doc.rust-lang.org/std/result/index.html#the-question-mark-operator-).
     *
     * ```
     * fun provideX(): Result<Int, ExampleErr> { ... }
     * fun provideY(): Result<Int, ExampleErr> { ... }
     *
     * val result: Result<Int, ExampleErr> = binding {
     *   val x = provideX().bind()
     *   val y = provideY().bind()
     *   x + y
     * }
     * ```
     */
    public fun <V> Result<V, E>.bind(): V
}

@PublishedApi
internal class BindingScopeImpl<E> : BindingScope<E> {

    var result: Result<Nothing, E>? = null

    override fun <V> Result<V, E>.bind(): V {
        return if (isOk) {
            value
        } else {
            if (result == null) {
                result = this.asErr()
            }

            throw BindingException()
        }
    }
}
