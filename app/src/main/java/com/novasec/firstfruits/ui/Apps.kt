package com.novasec.firstfruits.ui

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap

data class AppInfo(val pkg: String, val label: String)

/** Scrolling apps that are ticked by default on first run, if installed. */
val SUGGESTED = listOf(
    "com.zhiliaoapp.musically", "com.ss.android.ugc.trill", "com.zhiliaoapp.musically.go",
    "com.instagram.android", "com.instagram.barcelona", "com.instagram.lite",
    "com.facebook.katana", "com.facebook.lite",
    "com.google.android.youtube", "com.twitter.android", "com.snapchat.android",
    "com.reddit.frontpage", "com.pinterest", "video.like", "com.kwai.video",
)

@Suppress("DEPRECATION")
fun appLabel(pm: PackageManager, pkg: String): String? = runCatching {
    pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
}.getOrNull()

@Suppress("DEPRECATION")
fun launchableApps(context: Context): List<AppInfo> {
    val pm = context.packageManager
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return pm.queryIntentActivities(intent, 0)
        .map { it.activityInfo.packageName }
        .distinct()
        .filter { it != context.packageName }
        .map { AppInfo(it, appLabel(pm, it) ?: it) }
        .sortedBy { it.label.lowercase() }
}

private val iconCache = HashMap<String, ImageBitmap?>()

fun appIcon(context: Context, pkg: String): ImageBitmap? = synchronized(iconCache) {
    iconCache.getOrPut(pkg) {
        runCatching {
            context.packageManager.getApplicationIcon(pkg).toBitmap(96, 96, Bitmap.Config.ARGB_8888).asImageBitmap()
        }.getOrNull()
    }
}
