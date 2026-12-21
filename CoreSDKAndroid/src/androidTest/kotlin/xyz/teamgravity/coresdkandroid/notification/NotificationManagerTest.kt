package xyz.teamgravity.coresdkandroid.notification

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.PendingIntent
import android.app.UiAutomation
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.getSystemService
import androidx.test.platform.app.InstrumentationRegistry
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import assertk.assertions.isTrue
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import xyz.teamgravity.coresdkandroid.android.TestActivity
import xyz.teamgravity.coresdkandroid.test.R
import android.app.NotificationManager as SystemNotificationManager

class NotificationManagerTest {

    private companion object {
        const val CHANNEL = "xyz.teamgravity.coresdkandroid.notification.NotificationManagerTest"
        const val FORCED_CHANNEL = "xyz.teamgravity.coresdkandroid.notification.NotificationManagerTest.Forced"

        // Creating a deleted channel again brings back its old settings, so each test that checks them has its own id.
        const val SETTINGS_CHANNEL = "xyz.teamgravity.coresdkandroid.notification.NotificationManagerTest.Settings"
        const val DEFAULT_CHANNEL = "xyz.teamgravity.coresdkandroid.notification.NotificationManagerTest.Default"
        const val ID = 1
        const val OTHER_ID = 2
        const val TITLE = "Groceries"
        const val MESSAGE = "Milk, bread"
        const val ACTION = "Open"
        const val TIMEOUT_MILLIS = 5_000L
        const val POLL_MILLIS = 50L
        const val SKIP_WAIT_MILLIS = 500L

        // Android's test API that takes POST_NOTIFICATIONS away without killing the process, as a normal revoke would.
        const val PERMISSION_SERVICE = "permission"
        const val PERMISSION_MANAGER = "android.permission.PermissionManager"
        const val REVOKE_WITHOUT_KILL = "revokePostNotificationPermissionWithoutKillForTest"
        const val REVOKE_WITHOUT_KILL_PERMISSION = "android.permission.REVOKE_POST_NOTIFICATIONS_WITHOUT_KILL"
        const val REVOKE_PERMISSION = "android.permission.REVOKE_RUNTIME_PERMISSIONS"
        const val PER_USER_RANGE = 100_000
    }

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val automation: UiAutomation = InstrumentationRegistry.getInstrumentation().uiAutomation
    private val manager: SystemNotificationManager = requireNotNull(context.getSystemService<SystemNotificationManager>())
    private val notifications: NotificationManager = NotificationManager(
        application = context.applicationContext as Application,
        manager = manager
    )

    @BeforeEach
    fun grantPermission() {
        automation.grantRuntimePermission(context.packageName, Manifest.permission.POST_NOTIFICATIONS)
    }

    @AfterEach
    fun removeNotificationsAndChannels() {
        manager.cancelAll()
        manager.notificationChannels.forEach { channel -> manager.deleteNotificationChannel(channel.id) }
    }

    private fun revokePermission() {
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)

        val revoke = Class.forName(PERMISSION_MANAGER).getMethod(REVOKE_WITHOUT_KILL, String::class.java, Int::class.javaPrimitiveType)
        automation.adoptShellPermissionIdentity(REVOKE_WITHOUT_KILL_PERMISSION, REVOKE_PERMISSION)
        try {
            revoke.invoke(context.getSystemService(PERMISSION_SERVICE), context.packageName, Process.myUid() / PER_USER_RANGE)
        } finally {
            automation.dropShellPermissionIdentity()
        }
    }

    private fun createChannel(
        id: String,
        force: Boolean
    ) {
        notifications.createChannel(
            id = id,
            name = R.string.channel_test_name,
            description = R.string.channel_test_description,
            importance = SystemNotificationManager.IMPORTANCE_HIGH,
            vibrate = false,
            showBadge = false,
            force = force
        )
    }

    private fun createNotification(): Notification {
        return notifications.createNotification(
            channelId = CHANNEL,
            smallIcon = R.drawable.ic_test,
            largeIcon = R.drawable.ic_test,
            message = MESSAGE
        )
    }

    private fun activeIds(expected: List<Int>): List<Int> {
        val end = SystemClock.uptimeMillis() + TIMEOUT_MILLIS
        var ids = manager.activeNotifications.map { it.id }.sorted()
        while (ids != expected && SystemClock.uptimeMillis() < end) {
            SystemClock.sleep(POLL_MILLIS)
            ids = manager.activeNotifications.map { it.id }.sorted()
        }
        return ids
    }

    private fun showTwoNotifications() {
        createChannel(
            id = CHANNEL,
            force = false
        )
        notifications.show(
            id = ID,
            notification = createNotification()
        )
        notifications.show(
            id = OTHER_ID,
            notification = createNotification()
        )
        activeIds(listOf(ID, OTHER_ID))
    }

    @Test
    fun canPostNotification_isTrueWithPermission() {
        assertThat(notifications.canPostNotification()).isTrue()
    }

    @Test
    fun canPostNotification_isFalseWithoutPermission() {
        revokePermission()

        assertThat(notifications.canPostNotification()).isFalse()
    }

    @Test
    fun createChannel_createsChannelWithItsSettings() {
        createChannel(
            id = SETTINGS_CHANNEL,
            force = false
        )

        val channel = manager.getNotificationChannel(SETTINGS_CHANNEL)
        assertThat(channel?.name).isEqualTo(context.getString(R.string.channel_test_name))
        assertThat(channel?.description).isEqualTo(context.getString(R.string.channel_test_description))
        assertThat(channel?.importance).isEqualTo(SystemNotificationManager.IMPORTANCE_HIGH)
        assertThat(channel?.shouldVibrate()).isEqualTo(false)
        assertThat(channel?.canShowBadge()).isEqualTo(false)
    }

    @Test
    fun createChannel_usesDefaultSettings() {
        notifications.createChannel(
            id = DEFAULT_CHANNEL,
            name = R.string.channel_test_name,
            description = R.string.channel_test_description
        )

        val channel = manager.getNotificationChannel(DEFAULT_CHANNEL)
        assertThat(channel?.importance).isEqualTo(SystemNotificationManager.IMPORTANCE_DEFAULT)
        assertThat(channel?.shouldVibrate()).isEqualTo(true)
        assertThat(channel?.canShowBadge()).isEqualTo(true)
    }

    @Test
    fun createChannel_skipsChannelWithoutPermission() {
        revokePermission()

        createChannel(
            id = CHANNEL,
            force = false
        )

        assertThat(manager.getNotificationChannel(CHANNEL)).isNull()
    }

    @Test
    fun createChannel_createsChannelWithoutPermissionWhenForced() {
        revokePermission()

        createChannel(
            id = FORCED_CHANNEL,
            force = true
        )

        assertThat(manager.getNotificationChannel(FORCED_CHANNEL)).isNotNull()
    }

    @Test
    fun show_postsNotification() {
        createChannel(
            id = CHANNEL,
            force = false
        )

        notifications.show(
            id = ID,
            notification = createNotification()
        )

        assertThat(activeIds(listOf(ID))).containsExactly(ID)
    }

    @Test
    fun show_skipsNotificationWithoutPermission() {
        createChannel(
            id = CHANNEL,
            force = false
        )
        revokePermission()

        notifications.show(
            id = ID,
            notification = createNotification()
        )

        SystemClock.sleep(SKIP_WAIT_MILLIS)
        assertThat(manager.activeNotifications.toList()).isEmpty()
    }

    @Test
    fun hide_removesOnlyNotificationWithId() {
        showTwoNotifications()

        notifications.hide(ID)

        assertThat(activeIds(listOf(OTHER_ID))).containsExactly(OTHER_ID)
    }

    @Test
    fun hideAll_removesEveryNotification() {
        showTwoNotifications()

        notifications.hideAll()

        assertThat(activeIds(emptyList())).isEmpty()
    }

    @Test
    fun createNotification_setsEveryField() {
        val intent = PendingIntent.getActivity(context, 0, Intent(context, TestActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val action = NotificationCompat.Action(R.drawable.ic_test, ACTION, intent)

        val notification = notifications.createNotification(
            channelId = CHANNEL,
            contentIntent = intent,
            smallIcon = R.drawable.ic_test,
            largeIcon = R.drawable.ic_test,
            title = TITLE,
            message = MESSAGE,
            visibility = NotificationCompat.VISIBILITY_PRIVATE,
            autoCancel = false,
            priority = NotificationCompat.PRIORITY_HIGH,
            action = action
        )

        assertThat(notification.channelId).isEqualTo(CHANNEL)
        assertThat(notification.contentIntent).isEqualTo(intent)
        assertThat(notification.smallIcon.resId).isEqualTo(R.drawable.ic_test)
        assertThat(notification.getLargeIcon()).isNotNull()
        assertThat(notification.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()).isEqualTo(TITLE)
        assertThat(notification.extras.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString()).isEqualTo(TITLE)
        assertThat(notification.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()).isEqualTo(MESSAGE)
        assertThat(notification.extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()).isEqualTo(MESSAGE)
        assertThat(notification.visibility).isEqualTo(NotificationCompat.VISIBILITY_PRIVATE)
        assertThat(notification.flags and Notification.FLAG_AUTO_CANCEL).isEqualTo(0)
        @Suppress("DEPRECATION")
        assertThat(notification.priority).isEqualTo(NotificationCompat.PRIORITY_HIGH)
        assertThat(notification.actions.map { it.title.toString() }).containsExactly(ACTION)
    }

    @Test
    fun createNotification_usesDefaultsWithoutOptionalFields() {
        val notification = createNotification()

        assertThat(notification.contentIntent).isNull()
        assertThat(notification.extras.getCharSequence(Notification.EXTRA_TITLE)).isNull()
        assertThat(notification.extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()).isEqualTo(MESSAGE)
        assertThat(notification.visibility).isEqualTo(NotificationCompat.VISIBILITY_PUBLIC)
        assertThat(notification.flags and Notification.FLAG_AUTO_CANCEL).isEqualTo(Notification.FLAG_AUTO_CANCEL)
        @Suppress("DEPRECATION")
        assertThat(notification.priority).isEqualTo(NotificationCompat.PRIORITY_DEFAULT)
        assertThat(notification.actions).isNull()
    }
}
