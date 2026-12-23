package xyz.teamgravity.coresdkandroid.notification

import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationCompat.Action

/**
 * Creates, posts and removes the notifications of the app and creates their channels.
 *
 * @property application
 * Application that the notifications belong to. Its resources provide their texts and icons.
 * @property manager
 * System service that the notifications go through.
 */
class NotificationManager(
    private val application: Application,
    private val manager: NotificationManager
) {

    ///////////////////////////////////////////////////////////////////////////
    // API
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Checks if the user lets the app post notifications.
     *
     * @return True if notifications are turned on for the app, false if the user turned them off or, on Android 13 and
     * newer, has not granted the notification permission.
     */
    fun areNotificationsEnabled(): Boolean {
        return manager.areNotificationsEnabled()
    }

    /**
     * Creates the channel with [id], whether or not the app can post notifications. A channel that already exists gets
     * the new name and description, and keeps its vibration and badge.
     *
     * @param id
     * Id of the channel, unique in the app.
     * @param name
     * String resource id of the name that the system settings show.
     * @param description
     * String resource id of the description that the system settings show.
     * @param importance
     * How much the notifications of the channel interrupt the user, such as [NotificationManager.IMPORTANCE_HIGH].
     * @param vibrate
     * True if the notifications of the channel vibrate, false otherwise.
     * @param showBadge
     * True if the notifications of the channel show a badge on the app icon, false otherwise.
     */
    fun createChannel(
        id: String,
        @StringRes name: Int,
        @StringRes description: Int,
        importance: Int = NotificationManager.IMPORTANCE_DEFAULT,
        vibrate: Boolean = true,
        showBadge: Boolean = true
    ) {
        val channel = NotificationChannel(
            id,
            application.getString(name),
            importance
        )
        channel.description = application.getString(description)
        channel.enableVibration(vibrate)
        channel.setShowBadge(showBadge)
        manager.createNotificationChannel(channel)
    }

    /**
     * Creates a notification that shows the whole [message] when the user expands it. Nothing is posted until [show].
     *
     * @param channelId
     * Id of the channel that the notification belongs to.
     * @param contentIntent
     * Intent that a tap on the notification sends, or null when a tap opens nothing.
     * @param smallIcon
     * Drawable resource id of the status bar icon.
     * @param largeIcon
     * Drawable resource id of the image next to the text.
     * @param title
     * Title above the text, or null for a notification without a title.
     * @param message
     * Text of the notification.
     * @param visibility
     * How much of the notification the lock screen may show. [NotificationCompat.VISIBILITY_PRIVATE] by default, which
     * lets the lock screen hide the text.
     * @param autoCancel
     * True if a tap removes the notification, false otherwise.
     * @param priority
     * One of the priorities of [NotificationCompat]. Android 8 and newer use the importance of the channel instead.
     * @param action
     * Button of the notification, or null for a notification without a button.
     * @return Notification that belongs to the channel with [channelId].
     */
    fun createNotification(
        channelId: String,
        contentIntent: PendingIntent? = null,
        @DrawableRes smallIcon: Int,
        @DrawableRes largeIcon: Int,
        title: String? = null,
        message: String,
        visibility: Int = NotificationCompat.VISIBILITY_PRIVATE,
        autoCancel: Boolean = true,
        priority: Int = NotificationCompat.PRIORITY_DEFAULT,
        action: Action? = null
    ): Notification {
        val builder = NotificationCompat.Builder(application, channelId).apply {
            if (contentIntent != null) setContentIntent(contentIntent)
            setSmallIcon(smallIcon)
            setLargeIcon(BitmapFactory.decodeResource(application.resources, largeIcon))
            if (title != null) setContentTitle(title)
            setContentText(message)
            setVisibility(visibility)
            setAutoCancel(autoCancel)
            setPriority(priority)
            if (action != null) addAction(action)
        }

        val style = NotificationCompat.BigTextStyle(builder)
        if (title != null) style.setBigContentTitle(title)
        style.bigText(message)
        return style.build() ?: builder.build()
    }

    /**
     * Posts a notification. Does nothing while [areNotificationsEnabled] returns false.
     *
     * @param id
     * Id of the notification, unique in the app. A visible notification with the same id is replaced.
     * @param notification
     * Notification to post.
     */
    fun show(
        id: Int,
        notification: Notification
    ) {
        if (areNotificationsEnabled()) {
            manager.notify(id, notification)
        }
    }

    /**
     * Removes a notification.
     *
     * @param id
     * Id that the notification was posted with.
     */
    fun hide(id: Int) {
        manager.cancel(id)
    }

    /**
     * Removes every notification of the app.
     */
    fun hideAll() {
        manager.cancelAll()
    }
}