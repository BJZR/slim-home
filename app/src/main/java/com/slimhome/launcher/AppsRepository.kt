package com.slimhome.launcher

import android.content.Context
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable

data class AppInfo(
    val label: String,
    val packageName: String,
    val className: String,
    val icon: Drawable
)

class AppsRepository(context: Context) {
    private val pm = context.applicationContext.packageManager

    fun load(): List<AppInfo> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved: List<ResolveInfo> = pm.queryIntentActivities(intent, 0)
        return resolved.mapNotNull { ri ->
            try {
                AppInfo(
                    label = ri.loadLabel(pm).toString(),
                    packageName = ri.activityInfo.packageName,
                    className = ri.activityInfo.name,
                    icon = ri.loadIcon(pm)
                )
            } catch (e: Exception) {
                null
            }
        }.distinctBy { it.packageName }.sortedBy { it.label.lowercase() }
    }

    fun launchIntent(app: AppInfo): Intent = Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
        setClassName(app.packageName, app.className)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
    }
}
