package com.sabbirtop111.sabbircloud.presentation.platform

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.FileProvider
import java.io.File
import java.text.Collator
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AndroidInstalledApps(private val context: Context) : InstalledAppsLoader {

    private val packageManager get() = context.packageManager
    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()

    override suspend fun loadApps(): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = packageManager.queryIntentActivities(launcherIntent, 0)
        val seen = HashSet<String>()
        val apps = ArrayList<InstalledAppInfo>(resolved.size)
        for (resolveInfo in resolved) {
            val info = resolveInfo.activityInfo.applicationInfo
            val packageName = info.packageName
            if (!seen.add(packageName)) continue

            val versionName = runCatching {
                packageManager.getPackageInfo(packageName, 0).versionName
            }.getOrNull().orEmpty()

            var sizeBytes = File(info.sourceDir).length()
            info.splitSourceDirs?.forEach { sizeBytes += File(it).length() }

            apps += InstalledAppInfo(
                packageName = packageName,
                label = info.loadLabel(packageManager).toString(),
                versionName = versionName,
                sizeBytes = sizeBytes,
                isSystem = info.flags and ApplicationInfo.FLAG_SYSTEM != 0
            )
        }
        apps.sortWith(compareBy(Collator.getInstance(Locale.getDefault())) { it.label })
        apps
    }

    override suspend fun loadIcon(packageName: String): ImageBitmap? {
        iconCache[packageName]?.let { return it }
        val bitmap = withContext(Dispatchers.IO) {
            runCatching {
                val drawable = packageManager.getApplicationIcon(packageName)
                val sizePx = (48 * context.resources.displayMetrics.density).toInt().coerceAtLeast(96)
                val target = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(target)
                drawable.setBounds(0, 0, sizePx, sizePx)
                drawable.draw(canvas)
                target
            }.getOrNull()
        } ?: return null
        val image = bitmap.asImageBitmap()
        iconCache[packageName] = image
        return image
    }

    override fun openAppInfo(packageName: String) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:$packageName")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    override suspend fun shareAppApk(app: InstalledAppInfo) {
        val uri = withContext(Dispatchers.IO) {
            runCatching {
                val info = packageManager.getApplicationInfo(app.packageName, 0)
                val safeName = app.label
                    .replace(Regex("[^A-Za-z0-9._-]"), "_")
                    .ifBlank { app.packageName }
                val dir = File(context.cacheDir, "apps_share").apply { mkdirs() }
                val target = File(dir, "$safeName.apk")
                File(info.sourceDir).inputStream().use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    target
                )
            }.getOrNull()
        } ?: return

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/vnd.android.package-archive"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(intent, app.label).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
