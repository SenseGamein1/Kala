package com.kala.lunar.data.notification

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.kala.lunar.data.preferences.AppIconStyle
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DiscretionManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun switchLauncherIcon(target: AppIconStyle) {
        val pm = context.packageManager
        AppIconStyle.entries.forEach { style ->
            val state = if (style == target) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            pm.setComponentEnabledSetting(
                ComponentName(context.packageName, style.aliasClassName),
                state,
                PackageManager.DONT_KILL_APP
            )
        }
    }
}
