package com.github.michaelbull.result.coroutines

import com.github.michaelbull.result.Result
import com.github.michaelbull.result.runCatching
import com.github.michaelbull.result.throwIf
import kotlinx.coroutines.CancellationException
import kotlin.contracts.InvocationKind
import kotlin.contracts.contract

/**
 * Calls the specified function [block] and returns its encapsulated result if invocation was ok,
 * catching any [Throwable] exception that was thrown from the [block] function execution and
 * encapsulating it as an error. If the encapsulated error is a [CancellationException], the
 * exception is thrown to indicate _normal_ cancellation of a coroutine.
 *
 * A [TimeoutCancellationException][kotlinx.coroutines.TimeoutCancellationException] is a
 * [CancellationException], so a [withTimeout][kotlinx.coroutines.withTimeout] that expires inside
 * the [block] is rethrown as well, which cancels the calling coroutine without an error being
 * reported. To handle a timeout as a value, use
 * [withTimeoutOrNull][kotlinx.coroutines.withTimeoutOrNull] inside the [block], which returns
 * `null` when the timeout expires.
 */
public inline fun <V> runSuspendCatching(block: () -> V): Result<V, Throwable> {
    contract {
        callsInPlace(block, InvocationKind.AT_MOST_ONCE)
    }

    return runCatching(block).throwIf {
        it is CancellationException
    }
}

/**
 * Calls the specified function [block] with [this] value as its receiver and returns its
 * encapsulated result if invocation was ok, catching any [Throwable] exception that was thrown
 * from the [block] function execution and encapsulating it as an error. If the encapsulated error
 * is a [CancellationException], the exception is thrown to indicate _normal_ cancellation of a
 * coroutine.
 *
 * A [TimeoutCancellationException][kotlinx.coroutines.TimeoutCancellationException] is a
 * [CancellationException], so a [withTimeout][kotlinx.coroutines.withTimeout] that expires inside
 * the [block] is rethrown as well, which cancels the calling coroutine without an error being
 * reported. To handle a timeout as a value, use
 * [withTimeoutOrNull][kotlinx.coroutines.withTimeoutOrNull] inside the [block], which returns
 * `null` when the timeout expires.
 */
public inline infix fun <T, V> T.runSuspendCatching(block: T.() -> V): Result<V, Throwable> {
    contract {
        callsInPlace(block, InvocationKind.AT_MOST_ONCE)
    }

    return runCatching(block).throwIf {
        it is CancellationException
    }
}
