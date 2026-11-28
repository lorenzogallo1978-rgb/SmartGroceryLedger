package com.smartgrocery.ledger

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.smartgrocery.ledger.ui.navigation.AppNavigation
import com.smartgrocery.ledger.ui.theme.SmartGroceryLedgerTheme
import com.smartgrocery.ledger.ui.viewmodel.LedgerViewModel

class MainActivity : ComponentActivity() {

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestNotificationPermissionIfNeeded()

        val app = application as SmartGroceryApp

        setContent {
            SmartGroceryLedgerTheme {
                val ledgerViewModel: LedgerViewModel = viewModel(
                    factory = LedgerViewModel.Factory(
                        repository = app.repository,
                        settingsDataStore = app.settingsDataStore
                    )
                )
                AppNavigation(viewModel = ledgerViewModel)
            }
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
```
