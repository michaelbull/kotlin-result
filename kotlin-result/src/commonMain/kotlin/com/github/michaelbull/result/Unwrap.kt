package com.github.michaelbull.result

import kotlin.contracts.InvocationKind
import kotlin.contracts.contract

/**
 * Thrown when a [Result] is unwrapped as the wrong variant.
 *
 * The [message] includes the string representation of the [value][Result.value] or
 * [error][Result.error] that the [Result] held. If an [error][Result.error] is a [Throwable], it is
 * the [cause].
 */
public class UnwrapException : Exception {

    public constructor(message: String) : super(message)

    public constructor(message: String, cause: Throwable?) : super(message, cause)
}

/**
 * Returns the [value][Result.value] if this result [is ok][Result.isOk], otherwise throws an
 * [UnwrapException].
 *
 * The message of the [UnwrapException] includes the string representation of the
 * [error][Result.error], which can expose it in logs. If the [error][Result.error] is a
 * [Throwable], it is the [cause][Throwable.cause] of the [UnwrapException].
 *
 * - Rust: [Result.unwrap](https://doc.rust-lang.org/std/result/enum.Result.html#method.unwrap)
 *
 * @throws UnwrapException if this result [is an error][Result.isErr].
 */
public fun <V, E> Result<V, E>.unwrap(): V {
    return when {
        isOk -> value
        else -> throw UnwrapException("called Result.unwrap on an Err value $error", error as? Throwable)
    }
}

/**
 * Returns the [value][Result.value] if this result [is ok][Result.isOk], otherwise throws an
 * [UnwrapException] with the specified [message].
 *
 * The message of the [UnwrapException] includes the string representation of the
 * [error][Result.error], which can expose it in logs. If the [error][Result.error] is a
 * [Throwable], it is the [cause][Throwable.cause] of the [UnwrapException].
 *
 * - Rust: [Result.expect](https://doc.rust-lang.org/std/result/enum.Result.html#method.expect)
 *
 * @param message The message to include in the [UnwrapException] if this result
 * [is an error][Result.isErr].
 *
 * @throws UnwrapException if this result [is an error][Result.isErr].
 */
public inline infix fun <V, E> Result<V, E>.expect(message: () -> Any): V {
    contract {
        callsInPlace(message, InvocationKind.AT_MOST_ONCE)
    }

    return when {
        isOk -> value
        else -> throw UnwrapException("${message()} $error", error as? Throwable)
    }
}

/**
 * Returns the [error][Result.error] if this result [is an error][Result.isErr], otherwise throws
 * an [UnwrapException].
 *
 * The message of the [UnwrapException] includes the string representation of the
 * [value][Result.value], which can expose it in logs.
 *
 * - Rust: [Result.unwrap_err](https://doc.rust-lang.org/std/result/enum.Result.html#method.unwrap_err)
 *
 * @throws UnwrapException if this result [is ok][Result.isOk].
 */
public fun <V, E> Result<V, E>.unwrapError(): E {
    return when {
        isErr -> error
        else -> throw UnwrapException("called Result.unwrapError on an Ok value $value")
    }
}

/**
 * Returns the [error][Result.error] if this result [is an error][Result.isErr], otherwise throws
 * an [UnwrapException] with the specified [message].
 *
 * The message of the [UnwrapException] includes the string representation of the
 * [value][Result.value], which can expose it in logs.
 *
 * - Rust: [Result.expect_err](https://doc.rust-lang.org/std/result/enum.Result.html#method.expect_err)
 *
 * @param message The message to include in the [UnwrapException] if this result
 * [is ok][Result.isOk].
 *
 * @throws UnwrapException if this result [is ok][Result.isOk].
 */
public inline infix fun <V, E> Result<V, E>.expectError(message: () -> Any): E {
    contract {
        callsInPlace(message, InvocationKind.AT_MOST_ONCE)
    }

    return when {
        isErr -> error
        else -> throw UnwrapException("${message()} $value")
    }
}
