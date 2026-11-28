package com.smartgrocery.ledger

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.smartgrocery.ledger.data.preferences.SettingsDataStore
import com.smartgrocery.ledger.data.repository.LedgerRepository

class SmartGroceryApp : Application() {

    lateinit var repository: LedgerRepository
        private set

    lateinit var settingsDataStore: SettingsDataStore
        private set

    override fun onCreate() {
        super.onCreate()
        repository = LedgerRepository(this)
        settingsDataStore = SettingsDataStore(this)
        createBackupNotificationChannel()
    }

    private fun createBackupNotificationChannel() {
        val name = getString(R.string.backup_channel_name)
        val descriptionText = getString(R.string.backup_channel_desc)
        val importance = NotificationManager.IMPORTANCE_DEFAULT
        val channel = NotificationChannel(BACKUP_CHANNEL_ID, name, importance).apply {
            description = descriptionText
        }
        val notificationManager =
            getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
    }

    companion object {
        const val BACKUP_CHANNEL_ID = "smart_grocery_backup_channel"
    }
}
