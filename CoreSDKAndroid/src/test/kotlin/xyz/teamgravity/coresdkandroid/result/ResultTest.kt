package xyz.teamgravity.coresdkandroid.result

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import org.junit.jupiter.api.Test

class ResultTest {

    private val success: Result<Int, GeneralError> = Result.Success(1)
    private val error: Result<Int, GeneralError> = Result.Error(GeneralError.Server)

    @Test
    fun success_returnsSuccessWithUnit() {
        assertThat(Result.success<GeneralError>()).isEqualTo(Result.Success(Unit))
    }

    @Test
    fun isSuccess_isTrueOnlyForSuccess() {
        assertThat(success.isSuccess).isTrue()
        assertThat(error.isSuccess).isFalse()
    }

    @Test
    fun isFailure_isTrueOnlyForError() {
        assertThat(success.isFailure).isFalse()
        assertThat(error.isFailure).isTrue()
    }

    @Test
    fun getOrNull_returnsDataOfSuccess() {
        assertThat(success.getOrNull()).isEqualTo(1)
    }

    @Test
    fun getOrNull_returnsNullForError() {
        assertThat(error.getOrNull()).isNull()
    }

    @Test
    fun errorOrNull_returnsErrorOfError() {
        assertThat(error.errorOrNull()).isEqualTo(GeneralError.Server)
    }

    @Test
    fun errorOrNull_returnsNullForSuccess() {
        assertThat(success.errorOrNull()).isNull()
    }

    @Test
    fun map_transformsDataOfSuccess() {
        assertThat(success.map { it + 1 }).isEqualTo(Result.Success(2))
    }

    @Test
    fun map_keepsError() {
        assertThat(error.map { it + 1 }).isEqualTo(Result.Error(GeneralError.Server))
    }

    @Test
    fun fold_returnsOnSuccessForSuccess() {
        val value = success.fold(
            onSuccess = { data -> "data $data" },
            onFailure = { error -> "error $error" }
        )

        assertThat(value).isEqualTo("data 1")
    }

    @Test
    fun fold_returnsOnFailureForError() {
        val value = error.fold(
            onSuccess = { data -> "data $data" },
            onFailure = { error -> "error $error" }
        )

        assertThat(value).isEqualTo("error Server")
    }

    @Test
    fun onResult_callsOnlyOnSuccessForSuccess() {
        val calls = mutableListOf<Any>()

        success.onResult(
            onSuccess = { data -> calls += data },
            onFailure = { error -> calls += error }
        )

        assertThat(calls).containsExactly(1)
    }

    @Test
    fun onResult_callsOnlyOnFailureForError() {
        val calls = mutableListOf<Any>()

        error.onResult(
            onSuccess = { data -> calls += data },
            onFailure = { error -> calls += error }
        )

        assertThat(calls).containsExactly(GeneralError.Server)
    }

    @Test
    fun onSuccess_runsActionForSuccess() {
        val calls = mutableListOf<Int>()

        success.onSuccess { calls += it }

        assertThat(calls).containsExactly(1)
    }

    @Test
    fun onSuccess_skipsActionForError() {
        val calls = mutableListOf<Int>()

        error.onSuccess { calls += it }

        assertThat(calls).isEmpty()
    }

    @Test
    fun onFailure_runsActionForError() {
        val calls = mutableListOf<GeneralError>()

        error.onFailure { calls += it }

        assertThat(calls).containsExactly(GeneralError.Server)
    }

    @Test
    fun onFailure_skipsActionForSuccess() {
        val calls = mutableListOf<GeneralError>()

        success.onFailure { calls += it }

        assertThat(calls).isEmpty()
    }

    @Test
    fun toBasic_dropsDataOfSuccess() {
        assertThat(success.toBasic()).isEqualTo(Result.Success(Unit))
    }

    @Test
    fun toBasic_keepsError() {
        assertThat(error.toBasic()).isEqualTo(Result.Error(GeneralError.Server))
    }

    @Test
    fun toString_describesSuccess() {
        assertThat(success.toString()).isEqualTo("Success(data=1)")
    }

    @Test
    fun toString_describesError() {
        assertThat(error.toString()).isEqualTo("Error(error=Server)")
    }
}
