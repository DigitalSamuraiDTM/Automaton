package com.digitalsamurai.automaton.grabber.representation

import com.digitalsamurai.automaton.grabber.representation.exception.AutomatonGrabberException
import java.util.concurrent.CancellationException

public sealed interface AutomatonGrabberResult<out T, out E : AutomatonGrabberException> {

    public data class Success<T>(
        val value: T,
    ) : AutomatonGrabberResult<T, Nothing>

    public data class Failure<E : AutomatonGrabberException>(
        val error: E,
    ) : AutomatonGrabberResult<Nothing, E>
}

/**
 * Returns the successful value or throws the typed error.
 *
 * @return successful value.
 */
public fun <T, E : AutomatonGrabberException> AutomatonGrabberResult<T, E>.getOrThrow(): T {
    return when (this) {
        is AutomatonGrabberResult.Success -> value
        is AutomatonGrabberResult.Failure -> throw error
    }
}

/**
 * Returns the successful value or null.
 *
 * @return successful value, or null for a failure.
 */
public fun <T, E : AutomatonGrabberException> AutomatonGrabberResult<T, E>.getOrNull(): T? {
    return when (this) {
        is AutomatonGrabberResult.Success -> value
        is AutomatonGrabberResult.Failure -> null
    }
}

/**
 * Returns the typed error or null.
 *
 * @return failure error, or null for a success.
 */
public fun <T, E : AutomatonGrabberException> AutomatonGrabberResult<T, E>.exceptionOrNull(): E? {
    return when (this) {
        is AutomatonGrabberResult.Success -> null
        is AutomatonGrabberResult.Failure -> error
    }
}

/**
 * Returns the successful value or the supplied default.
 *
 * @param defaultValue value used for a failure.
 * @return successful or default value.
 */
public fun <T, E : AutomatonGrabberException> AutomatonGrabberResult<T, E>.getOrDefault(defaultValue: T): T {
    return when (this) {
        is AutomatonGrabberResult.Success -> value
        is AutomatonGrabberResult.Failure -> defaultValue
    }
}

/**
 * Returns the successful value or computes a fallback from the typed error.
 *
 * @param onFailure fallback computation.
 * @return successful or computed fallback value.
 */
public inline fun <T, E : AutomatonGrabberException> AutomatonGrabberResult<T, E>.getOrElse(
    onFailure: (E) -> T,
): T {
    return when (this) {
        is AutomatonGrabberResult.Success -> value
        is AutomatonGrabberResult.Failure -> onFailure(error)
    }
}

/**
 * Transforms a successful value without changing the error type.
 *
 * @param transform successful value transformation.
 * @return transformed result.
 */
public inline fun <T, R, E : AutomatonGrabberException> AutomatonGrabberResult<T, E>.map(
    transform: (T) -> R,
): AutomatonGrabberResult<R, E> {
    return when (this) {
        is AutomatonGrabberResult.Success -> AutomatonGrabberResult.Success(transform(value))
        is AutomatonGrabberResult.Failure -> this
    }
}

/**
 * Transforms a typed error without changing the successful value type.
 *
 * @param transform error transformation.
 * @return result with the transformed error type.
 */
public inline fun <T, E : AutomatonGrabberException, F : AutomatonGrabberException> AutomatonGrabberResult<T, E>.mapError(
    transform: (E) -> F,
): AutomatonGrabberResult<T, F> {
    return when (this) {
        is AutomatonGrabberResult.Success -> this
        is AutomatonGrabberResult.Failure -> AutomatonGrabberResult.Failure(transform(error))
    }
}

/**
 * Handles both result variants.
 *
 * @param onSuccess successful value handler.
 * @param onFailure typed error handler.
 * @return value produced by the matching handler.
 */
public inline fun <T, R, E : AutomatonGrabberException> AutomatonGrabberResult<T, E>.fold(
    onSuccess: (T) -> R,
    onFailure: (E) -> R,
): R {
    return when (this) {
        is AutomatonGrabberResult.Success -> onSuccess(value)
        is AutomatonGrabberResult.Failure -> onFailure(error)
    }
}

/**
 * Runs an action for a successful value.
 *
 * @param action successful value consumer.
 * @return original result.
 */
public inline fun <T, E : AutomatonGrabberException> AutomatonGrabberResult<T, E>.onSuccess(
    action: (T) -> Unit,
): AutomatonGrabberResult<T, E> {
    if (this is AutomatonGrabberResult.Success) action(value)
    return this
}

/**
 * Runs an action for a typed error.
 *
 * @param action typed error consumer.
 * @return original result.
 */
public inline fun <T, E : AutomatonGrabberException> AutomatonGrabberResult<T, E>.onFailure(
    action: (E) -> Unit,
): AutomatonGrabberResult<T, E> {
    if (this is AutomatonGrabberResult.Failure) action(error)
    return this
}

/**
 * Runs a block and captures only the requested typed exception.
 *
 * @param block operation to execute.
 * @return success or a failure containing the requested exception type.
 */
public inline fun <T, reified E : AutomatonGrabberException> runCatching(
    block: () -> T,
): AutomatonGrabberResult<T, E> {
    return try {
        AutomatonGrabberResult.Success(block())
    } catch (exception: Throwable) {
        if (exception is E) {
            AutomatonGrabberResult.Failure(exception)
        } else {
            throw exception
        }
    }
}

/**
 * Runs a block and maps thrown exceptions to the requested typed error.
 * Cancellation is rethrown to preserve coroutine cancellation semantics.
 *
 * @param errorMapper exception to typed error transformation.
 * @param block operation to execute.
 * @return success or a mapped failure.
 */
public inline fun <T, E : AutomatonGrabberException> runCatching(
    errorMapper: (Throwable) -> E,
    block: () -> T,
): AutomatonGrabberResult<T, E> {
    return try {
        AutomatonGrabberResult.Success(block())
    } catch (exception: Throwable) {
        if (exception is CancellationException) throw exception
        AutomatonGrabberResult.Failure(errorMapper(exception))
    }
}
