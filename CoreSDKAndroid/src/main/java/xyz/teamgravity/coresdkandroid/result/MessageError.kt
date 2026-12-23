package xyz.teamgravity.coresdkandroid.result


/**
 * Describes a failure with messages.
 *
 * @property errors
 * Messages that say what went wrong, or an empty list when there are none.
 */
data class MessageError(
    val errors: List<String>
) : Error {
    companion object {
        /**
         * Creates a failed result.
         *
         * @param errors
         * Messages that say what went wrong. None by default.
         * @return [Result.Error] that holds a [MessageError] with these messages.
         */
        fun <D> create(errors: List<String> = emptyList()): Result<D, MessageError> {
            return Result.Error(MessageError(errors))
        }
    }
}