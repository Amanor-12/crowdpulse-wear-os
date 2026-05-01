package com.regan.crowdpulse

import android.app.Application
import com.regan.crowdpulse.data.CrowdRepository
import com.regan.crowdpulse.notifications.CrowdNotificationManager
import com.regan.crowdpulse.workers.CrowdPulseScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CrowdPulseApplication : Application() {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        CrowdNotificationManager(this).createChannel()
        CrowdPulseScheduler.ensureScheduled(this)
        applicationScope.launch {
            CrowdRepository(this@CrowdPulseApplication).ensureSeededSnapshot()
        }
    }
}
