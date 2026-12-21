package xyz.teamgravity.coresdkandroid.result

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import org.junit.jupiter.api.Test

class GeneralErrorTest {

    @Test
    fun entries_keepTheirOrder() {
        assertThat(GeneralError.entries.map { it.name }).containsExactly(
            "Internet",
            "Server",
            "IllegalState",
            "IllegalArgument",
            "NotFound",
            "Serialization",
            "Timeout",
            "Unauthorized",
            "Forbidden",
            "Conflict",
            "PayloadTooLarge",
            "TooManyRequests",
            "Unknown"
        )
    }

    @Test
    fun factories_returnErrorWithTheirValue() {
        val results = listOf(
            GeneralError.internet<Int>() to GeneralError.Internet,
            GeneralError.server<Int>() to GeneralError.Server,
            GeneralError.illegalState<Int>() to GeneralError.IllegalState,
            GeneralError.illegalArgument<Int>() to GeneralError.IllegalArgument,
            GeneralError.notFound<Int>() to GeneralError.NotFound,
            GeneralError.serialization<Int>() to GeneralError.Serialization,
            GeneralError.timeout<Int>() to GeneralError.Timeout,
            GeneralError.unauthorized<Int>() to GeneralError.Unauthorized,
            GeneralError.forbidden<Int>() to GeneralError.Forbidden,
            GeneralError.conflict<Int>() to GeneralError.Conflict,
            GeneralError.payloadTooLarge<Int>() to GeneralError.PayloadTooLarge,
            GeneralError.tooManyRequests<Int>() to GeneralError.TooManyRequests,
            GeneralError.unknown<Int>() to GeneralError.Unknown
        )

        results.forEach { (result, error) ->
            assertThat(result).isEqualTo(Result.Error(error))
        }
    }
}
