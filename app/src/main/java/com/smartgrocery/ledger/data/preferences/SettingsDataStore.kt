package com.smartgrocery.ledger.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "smart_grocery_settings")

data class BackupSettings(
    val storeName: String = "متجر البقالة الحديثة",
    val backupEmail: String = "",
    val appPassword: String = "",
    val isDailyBackupEnabled: Boolean = false,
    val lastBackupTimestamp: Long = 0L
)

class SettingsDataStore(private val context: Context) {

    companion object {
        private val KEY_STORE_NAME = stringPreferencesKey("store_name")
        private val KEY_BACKUP_EMAIL = stringPreferencesKey("backup_email")
        private val KEY_APP_PASSWORD = stringPreferencesKey("app_password")
        private val KEY_DAILY_BACKUP_ENABLED = booleanPreferencesKey("daily_backup_enabled")
        private val KEY_LAST_BACKUP_TIMESTAMP = longPreferencesKey("last_backup_timestamp")
    }

    val settingsFlow: Flow<BackupSettings> = context.dataStore.data.map { prefs ->
        BackupSettings(
            storeName = prefs[KEY_STORE_NAME] ?: "متجر البقالة الحديثة",
            backupEmail = prefs[KEY_BACKUP_EMAIL] ?: "",
            appPassword = prefs[KEY_APP_PASSWORD] ?: "",
            isDailyBackupEnabled = prefs[KEY_DAILY_BACKUP_ENABLED] ?: false,
            lastBackupTimestamp = prefs[KEY_LAST_BACKUP_TIMESTAMP] ?: 0L
        )
    }

    suspend fun saveSettings(
        storeName: String,
        backupEmail: String,
        appPassword: String,
        isDailyBackupEnabled: Boolean
    ) {
        context.dataStore.edit { prefs ->
            prefs[KEY_STORE_NAME] = storeName.trim().ifEmpty { "متجر البقالة الحديثة" }
            prefs[KEY_BACKUP_EMAIL] = backupEmail.trim()
            prefs[KEY_APP_PASSWORD] = appPassword.replace(" ", "").trim()
            prefs[KEY_DAILY_BACKUP_ENABLED] = isDailyBackupEnabled
        }
    }

    suspend fun updateLastBackupTimestamp(timestamp: Long) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LAST_BACKUP_TIMESTAMP] = timestamp
        }
    }
}
