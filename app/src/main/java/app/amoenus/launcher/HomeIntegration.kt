package app.amoenus.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings

object HomeIntegration {

    /** Original-Launcher gängiger TV-Systeme (Android TV, Google TV, Xiaomi PatchWall). */
    val STOCK_LAUNCHERS = setOf(
        "com.google.android.tvlauncher",
        "com.google.android.apps.tv.launcherx",
        "com.google.android.leanbacklauncher",
        "com.mitv.tvhome",
    )

    const val ADB_SET_HOME = "adb shell cmd package set-home-activity app.amoenus.launcher/.MainActivity"

    fun homeIntent(context: Context): Intent =
        Intent(context, MainActivity::class.java)
            .setAction(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_HOME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)

    const val EXTRA_OPEN_ALL_APPS = "app.amoenus.launcher.OPEN_ALL_APPS"

    fun allAppsIntent(context: Context): Intent =
        homeIntent(context).putExtra(EXTRA_OPEN_ALL_APPS, true)

    /** Leitet das System die Home-Taste von sich aus zu uns? (z. B. nach dem ADB-Befehl) */
    fun isDefaultLauncher(context: Context): Boolean {
        val ri = context.packageManager.resolveActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),
            PackageManager.MATCH_DEFAULT_ONLY,
        )
        return ri?.activityInfo?.packageName == context.packageName
    }

    fun isServiceEnabled(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        val me = ComponentName(context, HomeButtonService::class.java)
        return enabled.split(':').any { ComponentName.unflattenFromString(it) == me }
    }

    fun isHomeButtonReady(context: Context) = isDefaultLauncher(context) || isServiceEnabled(context)
}
