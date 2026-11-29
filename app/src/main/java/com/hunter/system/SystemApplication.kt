package com.hunter.system

import android.app.Application
import com.hunter.system.data.SystemRepository
import com.hunter.system.system.NotificationHelper
import com.hunter.system.system.SystemScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SystemApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        appScope.launch {
            val warningEnabled = try {
                SystemRepository(this@SystemApplication).current().settings.warningEnabled
            } catch (e: Exception) {
                true
            }
            SystemScheduler.scheduleAll(this@SystemApplication, warningEnabled)
        }
    }
}
