package xyz.teamgravity.coresdkandroid.result

private typealias RootError = Error

/**
 * Holds the data of an operation that succeeded or the error of one that failed.
 */
sealed class Result<out D, out E : RootError> {

    companion object {
        /**
         * Creates the result of an operation that succeeded and has no data.
         *
         * @return [Success] that holds [Unit].
         */
        fun <E : RootError> success(): Result<Unit, E> {
            return Success(Unit)
        }
    }

    /**
     * Holds the data of an operation that succeeded.
     *
     * @property data
     * Data of the operation, or [Unit] when it has none.
     */
    data class Success<out D, out E : RootError>(val data: D) : Result<D, E>()
    /**
     * Holds the error of an operation that failed.
     *
     * @property error
     * Reason why the operation failed.
     */
    data class Error<out D, out E : RootError>(val error: E) : Result<D, E>()

    val isFailure: Boolean get() = this is Error

    val isSuccess: Boolean get() = this is Success

    /**
     * Gets the error of a failed operation.
     *
     * @return Error, or null when the operation succeeded.
     */
    fun errorOrNull(): E? {
        return (this as? Error)?.error
    }

    /**
     * Gets the data of a successful operation.
     *
     * @return Data, or null when the operation failed.
     */
    fun getOrNull(): D? {
        return (this as? Success)?.data
    }

    /**
     * Converts the data of the result to other data.
     *
     * @param transform
     * Returns the new data. Called only when the operation succeeded.
     * @return Result with the new data, or with the same error when the operation failed.
     */
    inline fun <R> map(transform: (data: D) -> R): Result<R, E> {
        return fold(
            onSuccess = { Success(transform(it)) },
            onFailure = { Error(it) }
        )
    }

    /**
     * Turns both outcomes into one kind of value.
     *
     * @param onSuccess
     * Returns the value for the data. Called only when the operation succeeded.
     * @param onFailure
     * Returns the value for the error. Called only when the operation failed.
     * @return Value from the function that was called.
     */
    inline fun <R> fold(
        onSuccess: (data: D) -> R,
        onFailure: (error: E) -> R
    ): R {
        return when (this) {
            is Success -> onSuccess(data)
            is Error -> onFailure(error)
        }
    }

    /**
     * Runs one of two actions, depending on the outcome.
     *
     * @param onSuccess
     * Receives the data when the operation succeeded.
     * @param onFailure
     * Receives the error when the operation failed.
     */
    inline fun onResult(
        onSuccess: (data: D) -> Unit,
        onFailure: (error: E) -> Unit
    ) {
        when (this) {
            is Success -> onSuccess(data)
            is Error -> onFailure(error)
        }
    }

    /**
     * Runs an action only when the operation failed.
     *
     * @param action
     * Receives the error.
     */
    inline fun onFailure(
        action: (error: E) -> Unit
    ) {
        if (this is Error) {
            action(error)
        }
    }

    /**
     * Runs an action only when the operation succeeded.
     *
     * @param action
     * Receives the data.
     */
    inline fun onSuccess(
        action: (data: D) -> Unit
    ) {
        if (this is Success) {
            action(data)
        }
    }

    /**
     * Drops the data and keeps the outcome.
     *
     * @return Result with [Unit] in place of the data, or with the same error when the operation failed.
     */
    fun toBasic(): Result<Unit, E> {
        return fold(
            onSuccess = { success() },
            onFailure = { Error(it) }
        )
    }
}