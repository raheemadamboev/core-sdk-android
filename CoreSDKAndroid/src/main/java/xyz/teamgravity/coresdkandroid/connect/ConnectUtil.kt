package xyz.teamgravity.coresdkandroid.connect

import android.content.Context
import android.content.Intent
import androidx.core.app.ShareCompat
import androidx.core.net.toUri
import xyz.teamgravity.coresdkandroid.android.safelyStartActivity

object ConnectUtil {

    /**
     * Path of Gravity's Play Store page, the same in a link to the app and in one to the web.
     */
    private const val GRAVITY = "dev?id=5173702047357476752"

    ///////////////////////////////////////////////////////////////////////////
    // API
    ///////////////////////////////////////////////////////////////////////////

    /**
     * Builds the web link to the Play Store page of an app.
     *
     * @param context
     * Context whose package name is the default for [packageName].
     * @param packageName
     * Package name of the app. This app by default.
     * @return Link that starts with `https`.
     */
    fun getAppPlayStorePageUrl(
        context: Context,
        packageName: String = context.packageName
    ): String {
        return "https://play.google.com/store/apps/details?id=$packageName"
    }

    /**
     * Shares text with an app that the user picks.
     *
     * @param context
     * Context of an activity, which the list of apps opens from.
     * @param text
     * Text to share.
     * @param chooserTitle
     * Title of the list of apps.
     */
    fun shareText(
        context: Context,
        text: String,
        chooserTitle: String
    ) {
        ShareCompat.IntentBuilder(context)
            .setType("text/plain")
            .setText(text)
            .setChooserTitle(chooserTitle)
            .startChooser()
    }

    /**
     * Opens a new email in an app that the user picks.
     *
     * @param context
     * Context of an activity, which the list of apps opens from.
     * @param email
     * Address that the email goes to.
     * @param subject
     * Subject of the email.
     * @param chooserTitle
     * Title of the list of apps.
     */
    fun connectViaEmail(
        context: Context,
        email: String,
        subject: String,
        chooserTitle: String
    ) {
        ShareCompat.IntentBuilder(context)
            .setType("message/rfc822")
            .addEmailTo(email)
            .setSubject(subject)
            .setChooserTitle(chooserTitle)
            .startChooser()
    }

    /**
     * Opens the Play Store page of an app, on the web when the Play Store is not installed. Does nothing when no app
     * can open the web page either.
     *
     * @param context
     * Context of an activity, which the page opens from.
     * @param packageName
     * Package name of the app. This app by default.
     */
    fun viewAppPlayStorePage(
        context: Context,
        packageName: String = context.packageName
    ) {
        context.safelyStartActivity(
            intent = Intent(Intent.ACTION_VIEW, "market://details?id=$packageName".toUri()),
            onError = {
                context.safelyStartActivity(
                    Intent(
                        Intent.ACTION_VIEW,
                        getAppPlayStorePageUrl(
                            context = context,
                            packageName = packageName
                        ).toUri()
                    )
                )
            }
        )
    }

    /**
     * Opens Gravity's Play Store page, on the web when the Play Store is not installed. Does nothing when no app can
     * open the web page either.
     *
     * @param context
     * Context of an activity, which the page opens from.
     */
    fun viewGravityPlayStorePage(context: Context) {
        context.safelyStartActivity(
            intent = Intent(Intent.ACTION_VIEW, "market://$GRAVITY".toUri()),
            onError = {
                context.safelyStartActivity(
                    Intent(Intent.ACTION_VIEW, "https://play.google.com/store/apps/$GRAVITY".toUri())
                )
            }
        )
    }
}