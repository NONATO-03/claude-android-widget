package dev.nonato.claudelimits

import android.content.Context
import android.content.Intent
import android.net.Uri

/** The official Claude app for Android, which the widget opens on tap. */
object ClaudeApp {
    const val PACKAGE = "com.anthropic.claude"

    /** Opens Claude, or null if it isn't installed (needs the <queries> entry in the manifest). */
    fun launchIntent(context: Context): Intent? =
        context.packageManager.getLaunchIntentForPackage(PACKAGE)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun storeIntent(): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$PACKAGE"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
