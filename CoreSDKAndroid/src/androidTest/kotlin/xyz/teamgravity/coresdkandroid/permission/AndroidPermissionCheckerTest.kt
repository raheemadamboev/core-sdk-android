package xyz.teamgravity.coresdkandroid.permission

import android.Manifest
import androidx.test.platform.app.InstrumentationRegistry
import assertk.assertThat
import assertk.assertions.isFalse
import assertk.assertions.isTrue
import org.junit.jupiter.api.Test

class AndroidPermissionCheckerTest {

    private val checker: AndroidPermissionChecker = AndroidPermissionChecker(InstrumentationRegistry.getInstrumentation().targetContext)

    @Test
    fun isGranted_isTrueForGrantedPermission() {
        assertThat(checker.isGranted(Manifest.permission.INTERNET)).isTrue()
    }

    @Test
    fun isGranted_isFalseForPermissionThatIsNotGranted() {
        assertThat(checker.isGranted(Manifest.permission.CAMERA)).isFalse()
    }

    @Test
    fun isGrantedAll_isTrueWhenEveryPermissionIsGranted() {
        assertThat(checker.isGrantedAll(arrayOf(Manifest.permission.INTERNET))).isTrue()
        assertThat(checker.isGrantedAll(emptyArray())).isTrue()
    }

    @Test
    fun isGrantedAll_isFalseWhenOnePermissionIsNotGranted() {
        assertThat(checker.isGrantedAll(arrayOf(Manifest.permission.INTERNET, Manifest.permission.CAMERA))).isFalse()
    }
}
