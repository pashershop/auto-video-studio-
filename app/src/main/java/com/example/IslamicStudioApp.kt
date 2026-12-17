package com.example

import android.app.Application
import com.example.automation.AutomationScheduler
import com.example.notifications.StudioNotificationHelper
import com.example.repositories.StudioRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class IslamicStudioApp : Application() {

    lateinit var repository: StudioRepository
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        repository = StudioRepository(this)
        StudioNotificationHelper.ensureChannel(this)

        appScope.launch {
            repository.ensureSeededIfEmpty()
            val settings = repository.settingsFlow.first()
            if (settings.automationEnabled) {
                AutomationScheduler.syncSchedule(this@IslamicStudioApp, settings)
            }
        }
    }
}
