package com.smartgrocery.ledger.worker

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.smartgrocery.ledger.data.preferences.SettingsDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == "android.intent.action.QUICKBOOT_POWERON"
        ) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val settings = SettingsDataStore(context).settingsFlow.first()
                    if (settings.isDailyBackupEnabled &&
                        settings.backupEmail.isNotBlank() &&
                        settings.appPassword.isNotBlank()
                    ) {
                        EmailBackupWorker.scheduleDailyBackup(context)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
