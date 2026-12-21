package xyz.teamgravity.coresdkandroid.android

import android.app.AlarmManager
import android.os.Build
import androidx.core.content.getSystemService
import androidx.test.platform.app.InstrumentationRegistry
import assertk.assertThat
import assertk.assertions.isEqualTo
import org.junit.jupiter.api.Test

class AlarmManagerExtensionTest {

    private val manager: AlarmManager = requireNotNull(InstrumentationRegistry.getInstrumentation().targetContext.getSystemService<AlarmManager>())

    @Test
    fun canSetExactAlarms_followsAlarmManager() {
        val expected = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) manager.canScheduleExactAlarms() else true

        assertThat(manager.canSetExactAlarms()).isEqualTo(expected)
    }
}
