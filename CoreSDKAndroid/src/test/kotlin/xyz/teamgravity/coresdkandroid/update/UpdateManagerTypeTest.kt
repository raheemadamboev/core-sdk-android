package xyz.teamgravity.coresdkandroid.update

import assertk.assertThat
import assertk.assertions.isEqualTo
import com.google.android.play.core.install.model.AppUpdateType
import org.junit.jupiter.api.Test

class UpdateManagerTypeTest {

    @Test
    fun fromPriority_returnsOptionalForPriorityUpToThree() {
        (0..3).forEach { priority ->
            assertThat(UpdateManager.Type.fromPriority(priority)).isEqualTo(UpdateManager.Type.Optional)
        }
    }

    @Test
    fun fromPriority_returnsForcedForPriorityFourAndFive() {
        (4..5).forEach { priority ->
            assertThat(UpdateManager.Type.fromPriority(priority)).isEqualTo(UpdateManager.Type.Forced)
        }
    }

    @Test
    fun value_isMatchingAppUpdateType() {
        assertThat(UpdateManager.Type.None.value).isEqualTo(-1)
        assertThat(UpdateManager.Type.Optional.value).isEqualTo(AppUpdateType.FLEXIBLE)
        assertThat(UpdateManager.Type.Forced.value).isEqualTo(AppUpdateType.IMMEDIATE)
    }
}
