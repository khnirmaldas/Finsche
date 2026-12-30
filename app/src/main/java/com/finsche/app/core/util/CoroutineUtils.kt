package com.finsche.app.core.util

import kotlinx.coroutines.CancellationException

/**
 * Executes a suspending block and wraps the outcome in [Result], always rethrowing
 * [CancellationException] so structured coroutine cancellation propagates properly.
 */
suspend inline fun <T> suspendRunCatching(
    crossinline block: suspend () -> T
): Result<T> = try {
    Result.success(block())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    Result.failure(e)
}
