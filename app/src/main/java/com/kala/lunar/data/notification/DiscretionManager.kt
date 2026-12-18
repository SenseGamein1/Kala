package com.kala.lunar.data.notification

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.kala.lunar.data.preferences.DecoyAlias
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DiscretionManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    fun switchLauncherIcon(target: DecoyAlias) {
        val pm = context.packageManager
        DecoyAlias.entries.forEach { alias ->
            val state = if (alias == target) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            } else {
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            }
            pm.setComponentEnabledSetting(
                ComponentName(context.packageName, alias.aliasClassName),
                state,
                PackageManager.DONT_KILL_APP
            )
        }
    }
}
