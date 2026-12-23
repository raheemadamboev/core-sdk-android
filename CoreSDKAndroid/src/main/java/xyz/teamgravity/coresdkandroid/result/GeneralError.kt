package xyz.teamgravity.coresdkandroid.result

/**
 * Names the common reasons why an operation can fail.
 */
enum class GeneralError : Error {

    // New values are always added at the end, so that existing values keep their position.

    /**
     * There is no working internet connection. For an HTTP call, the server could not be reached or its host name could
     * not be resolved.
     */
    Internet,

    /**
     * The remote server failed. For an HTTP call, it answered with a 5xx status code or refused the connection.
     */
    Server,

    /**
     * Something was used while it was not in the right state, such as before it was ready.
     */
    IllegalState,

    /**
     * The operation got an invalid value. For an HTTP call, the server answered 400 Bad Request.
     */
    IllegalArgument,

    /**
     * The requested data does not exist. For an HTTP call, the server answered 404 Not Found.
     */
    NotFound,

    /**
     * Data could not be converted to or from the format it is stored or sent in. For an HTTP call, the response body
     * did not match the expected type.
     */
    Serialization,

    /**
     * The operation did not finish in time. For an HTTP call, it timed out on the device, or the server answered 408
     * Request Timeout.
     */
    Timeout,

    /**
     * The user is not signed in, or the credentials are invalid or expired. For an HTTP call, the server answered 401
     * Unauthorized.
     */
    Unauthorized,

    /**
     * The user is signed in but not allowed to do this. For an HTTP call, the server answered 403 Forbidden.
     */
    Forbidden,

    /**
     * The operation conflicts with the current state of the data, such as creating something that already exists. For
     * an HTTP call, the server answered 409 Conflict.
     */
    Conflict,

    /**
     * The sent data is larger than the receiver accepts. For an HTTP call, the server answered 413 Payload Too Large.
     */
    PayloadTooLarge,

    /**
     * Too many operations were started in a short time. For an HTTP call, the server answered 429 Too Many Requests.
     */
    TooManyRequests,

    /**
     * The failure matches no other value. For an HTTP call, the server answered with any other status code, or the call
     * failed with an unexpected error.
     */
    Unknown;

    companion object {

        /**
         * Creates a failed result.
         *
         * @return [Result.Error] that holds [Internet].
         */
        fun <D> internet(): Result<D, GeneralError> {
            return Result.Error(Internet)
        }

        /**
         * Creates a failed result.
         *
         * @return [Result.Error] that holds [Server].
         */
        fun <D> server(): Result<D, GeneralError> {
            return Result.Error(Server)
        }

        /**
         * Creates a failed result.
         *
         * @return [Result.Error] that holds [IllegalState].
         */
        fun <D> illegalState(): Result<D, GeneralError> {
            return Result.Error(IllegalState)
        }

        /**
         * Creates a failed result.
         *
         * @return [Result.Error] that holds [IllegalArgument].
         */
        fun <D> illegalArgument(): Result<D, GeneralError> {
            return Result.Error(IllegalArgument)
        }

        /**
         * Creates a failed result.
         *
         * @return [Result.Error] that holds [NotFound].
         */
        fun <D> notFound(): Result<D, GeneralError> {
            return Result.Error(NotFound)
        }

        /**
         * Creates a failed result.
         *
         * @return [Result.Error] that holds [Serialization].
         */
        fun <D> serialization(): Result<D, GeneralError> {
            return Result.Error(Serialization)
        }

        /**
         * Creates a failed result.
         *
         * @return [Result.Error] that holds [Timeout].
         */
        fun <D> timeout(): Result<D, GeneralError> {
            return Result.Error(Timeout)
        }

        /**
         * Creates a failed result.
         *
         * @return [Result.Error] that holds [Unauthorized].
         */
        fun <D> unauthorized(): Result<D, GeneralError> {
            return Result.Error(Unauthorized)
        }

        /**
         * Creates a failed result.
         *
         * @return [Result.Error] that holds [Forbidden].
         */
        fun <D> forbidden(): Result<D, GeneralError> {
            return Result.Error(Forbidden)
        }

        /**
         * Creates a failed result.
         *
         * @return [Result.Error] that holds [Conflict].
         */
        fun <D> conflict(): Result<D, GeneralError> {
            return Result.Error(Conflict)
        }

        /**
         * Creates a failed result.
         *
         * @return [Result.Error] that holds [PayloadTooLarge].
         */
        fun <D> payloadTooLarge(): Result<D, GeneralError> {
            return Result.Error(PayloadTooLarge)
        }

        /**
         * Creates a failed result.
         *
         * @return [Result.Error] that holds [TooManyRequests].
         */
        fun <D> tooManyRequests(): Result<D, GeneralError> {
            return Result.Error(TooManyRequests)
        }

        /**
         * Creates a failed result.
         *
         * @return [Result.Error] that holds [Unknown].
         */
        fun <D> unknown(): Result<D, GeneralError> {
            return Result.Error(Unknown)
        }
    }
}
