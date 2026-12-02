package com.msmedia.player

import android.app.Application
import com.msmedia.player.data.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Application entry point.  Owns the single settings repository and a scope
 * that survives configuration changes.  The playback service is in the same
 * process, so it can read the same [SettingsRepository] instance directly.
 */
class MsMediaApp : Application() {

    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    lateinit var settings: SettingsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        settings = SettingsRepository(this, applicationScope)
        applicationScope.launch {
            // Warm the translation cache off the UI thread: the first load reads
            // and parses assets/i18n/<language>.json.
            try {
                withContext(Dispatchers.IO) {
                    com.msmedia.player.i18n.I18n.load(this@MsMediaApp, settings.value.language)
                }
            } catch (_: Throwable) {
            }
        }
    }

    override fun onTerminate() {
        settings.persistNow()
        super.onTerminate()
    }
}
