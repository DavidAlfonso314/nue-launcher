package com.nue.launcher.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppRepository(context: Context) {

    private val appContext = context.applicationContext
    private val packageManager: PackageManager = appContext.packageManager
    private val ownPackageName: String = appContext.packageName

    private val communicationPackages = setOf(
        "com.android.contacts", "com.google.android.contacts",
        "com.google.android.dialer", "com.android.dialer",
        "com.google.android.apps.messaging", "com.android.messaging",
        "com.google.android.gm", "com.android.email",
        "org.telegram.messenger", "com.whatsapp",
        "com.facebook.katana", "com.instagram.android",
    )

    private val socialPackages = setOf(
        "com.facebook.katana", "com.instagram.android",
        "com.twitter.android", "com.snapchat.android",
        "com.linkedin.android", "com.reddit.frontpage",
    )

    private val productivityPackages = setOf(
        "com.android.settings", "com.google.android.apps.docs",
        "com.google.android.apps.docs.editors.sheets",
        "com.google.android.apps.docs.editors.slides",
        "com.microsoft.office.excel", "com.microsoft.office.word",
        "com.evernote", "com.google.android.keep",
        "com.todoist", "com.microsoft.todos",
    )

    private val mediaPackages = setOf(
        "com.google.android.youtube", "com.google.android.apps.youtube.music",
        "com.spotify.music", "com.amazon.amazonvideo.living",
        "com.netflix.mediaclient", "com.google.android.music",
        "com.android.camera2", "com.google.android.apps.photos",
    )

    private val gamesPackages = setOf(
        "com.supercell.clashofclans", "com.supercell.brawlstars",
        "com.roblox.client", "com.mojang.minecraftpe",
        "com.ea.gp.fifamobile", "com.king.candycrushsaga",
    )

    suspend fun getLaunchableApps(): List<AppInfo> = withContext(Dispatchers.IO) {
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                launcherIntent,
                PackageManager.ResolveInfoFlags.of(0L),
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(launcherIntent, 0)
        }

        resolveInfos
            .asSequence()
            .filter { it.activityInfo.packageName != ownPackageName }
            .map { resolveInfo ->
                val activityInfo = resolveInfo.activityInfo
                val packageName = activityInfo.packageName
                val category = categorizeApp(packageName)
                AppInfo(
                    label = resolveInfo.loadLabel(packageManager).toString(),
                    packageName = packageName,
                    activityName = activityInfo.name,
                    icon = resolveInfo.loadIcon(packageManager),
                    category = category,
                )
            }
            .sortedWith(
                compareBy<AppInfo, String>(String.CASE_INSENSITIVE_ORDER) { it.label }
                    .thenBy { it.packageName }
                    .thenBy { it.activityName },
            )
            .toList()
    }

    private fun categorizeApp(packageName: String): AppCategory {
        if (gamesPackages.contains(packageName)) return AppCategory.GAMES
        if (mediaPackages.contains(packageName)) return AppCategory.MEDIA
        if (socialPackages.contains(packageName)) return AppCategory.SOCIAL
        if (communicationPackages.contains(packageName)) return AppCategory.COMMUNICATION
        if (productivityPackages.contains(packageName)) return AppCategory.PRODUCTIVITY
        return AppCategory.OTHER
    }
}
