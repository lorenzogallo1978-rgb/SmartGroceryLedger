package com.smartgrocery.ledger.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.smartgrocery.ledger.data.local.entity.CustomerEntity
import com.smartgrocery.ledger.data.local.entity.CustomerTransactionEntity
import com.smartgrocery.ledger.data.local.entity.SupplierEntity
import com.smartgrocery.ledger.data.local.entity.SupplierTransactionEntity
import com.smartgrocery.ledger.data.local.model.CustomerWithBalance
import com.smartgrocery.ledger.data.local.model.RecentTransactionItem
import com.smartgrocery.ledger.data.local.model.SupplierWithBalance
import com.smartgrocery.ledger.data.preferences.BackupSettings
import com.smartgrocery.ledger.data.preferences.SettingsDataStore
import com.smartgrocery.ledger.data.repository.LedgerRepository
import com.smartgrocery.ledger.util.BackupManager
import com.smartgrocery.ledger.util.PdfExportHelper
import com.smartgrocery.ledger.worker.EmailBackupWorker
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LedgerViewModel(
    private val repository: LedgerRepository,
    private val settingsDataStore: SettingsDataStore
) : ViewModel() {

    // رسائل التنبيه الفورية (Snackbar / Toast)
    private val _uiMessage = MutableSharedFlow<String>()
    val uiMessage = _uiMessage.asSharedFlow()

    // مؤشر التحميل للعمليات الثقيلة (توليد PDF، إرسال بريد، نسخ احتياطي)
    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    // ==================== لوحة التحكم ====================
    val totalCustomerDebt: StateFlow<Double> = repository.getTotalCustomersRemainingDebt()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val totalSupplierDebt: StateFlow<Double> = repository.getTotalSuppliersRemainingDebt()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val recentTransactions: StateFlow<List<RecentTransactionItem>> = repository.getRecentCombinedTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ==================== البحث وقوائم الزبائن ====================
    private val _customerSearchQuery = MutableStateFlow("")
    val customerSearchQuery: StateFlow<String> = _customerSearchQuery.asStateFlow()

    val allCustomers: StateFlow<List<CustomerWithBalance>> = repository.getAllCustomersWithBalance()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredCustomers: StateFlow<List<CustomerWithBalance>> = combine(
        allCustomers,
        _customerSearchQuery
    ) { list, query ->
        if (query.isBlank()) list
        else {
            val q = query.trim().lowercase()
            list.filter {
                it.customer.name.lowercase().contains(q) ||
                    it.customer.phone.lowercase().contains(q) ||
                    it.customer.notes.lowercase().contains(q)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun updateCustomerSearchQuery(query: String) {
        _customerSearchQuery.value = query
    }

    // ==================== البحث وقوائم الموردين ====================
    private val _supplierSearchQuery = MutableStateFlow("")
    val supplierSearchQuery: StateFlow<String> = _supplierSearchQuery.asStateFlow()

    val allSuppliers: StateFlow<List<SupplierWithBalance>> = repository.getAllSuppliersWithBalance()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredSuppliers: StateFlow<List<SupplierWithBalance>> = combine(
        allSuppliers,
        _supplierSearchQuery
    ) { list, query ->
        if (query.isBlank()) list
        else {
            val q = query.trim().lowercase()
            list.filter {
                it.supplier.companyName.lowercase().contains(q) ||
                    it.supplier.agentName.lowercase().contains(q) ||
                    it.supplier.phone.lowercase().contains(q)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun updateSupplierSearchQuery(query: String) {
        _supplierSearchQuery.value = query
    }

    // ==================== الإعدادات والنسخ الاحتياطي ====================
    val backupSettings: StateFlow<BackupSettings> = settingsDataStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BackupSettings())

    // ==================== عمليات الزبائن ====================
    fun getCustomerWithBalance(customerId: Long): Flow<CustomerWithBalance?> =
        repository.getCustomerWithBalanceById(customerId)

    fun getCustomerTransactions(customerId: Long): Flow<List<CustomerTransactionEntity>> =
        repository.getTransactionsForCustomer(customerId)

    fun addOrUpdateCustomer(id: Long = 0L, name: String, phone: String, notes: String) {
        viewModelScope.launch {
            val cleanName = name.trim()
            if (cleanName.isEmpty()) {
                _uiMessage.emit("يرجى إدخال اسم الزبون")
                return@launch
            }
            if (id == 0L) {
                repository.insertCustomer(
                    CustomerEntity(name = cleanName, phone = phone.trim(), notes = notes.trim())
                )
                _uiMessage.emit("تمت إضافة الزبون ($cleanName) بنجاح")
            } else {
                repository.updateCustomer(
                    CustomerEntity(id = id, name = cleanName, phone = phone.trim(), notes = notes.trim())
                )
                _uiMessage.emit("تم تحديث بيانات الزبون بنجاح")
            }
        }
    }

    fun deleteCustomer(customer: CustomerEntity) {
        viewModelScope.launch {
            repository.deleteCustomer(customer)
            _uiMessage.emit("تم حذف الزبون (${customer.name}) وجميع معاملاته")
        }
    }

    fun addCustomerTransaction(
        customerId: Long,
        type: String,
        amount: Double,
        description: String
    ) {
        viewModelScope.launch {
            if (amount <= 0.0) {
                _uiMessage.emit("يرجى إدخال مبلغ صحيح أكبر من الصفر")
                return@launch
            }
            val defaultDesc = if (type == CustomerTransactionEntity.TYPE_DEBT) "مشتريات بالآجل" else "دفعة سداد نقدية"
            repository.insertCustomerTransaction(
                CustomerTransactionEntity(
                    customerId = customerId,
                    type = type,
                    amount = amount,
                    description = description.trim().ifEmpty { defaultDesc }
                )
            )
            val msg = if (type == CustomerTransactionEntity.TYPE_DEBT) "تم تسجيل الدين بنجاح" else "تم تسجيل دفعة السداد بنجاح"
            _uiMessage.emit(msg)
        }
    }

    fun deleteCustomerTransaction(tx: CustomerTransactionEntity) {
        viewModelScope.launch {
            repository.deleteCustomerTransaction(tx)
            _uiMessage.emit("تم حذف المعاملة وتحديث الرصيد")
        }
    }

    // ==================== عمليات الموردين ====================
    fun getSupplierWithBalance(supplierId: Long): Flow<SupplierWithBalance?> =
        repository.getSupplierWithBalanceById(supplierId)

    fun getSupplierTransactions(supplierId: Long): Flow<List<SupplierTransactionEntity>> =
        repository.getTransactionsForSupplier(supplierId)

    fun addOrUpdateSupplier(id: Long = 0L, companyName: String, agentName: String, phone: String) {
        viewModelScope.launch {
            val cleanCompany = companyName.trim()
            if (cleanCompany.isEmpty()) {
                _uiMessage.emit("يرجى إدخال اسم المورد أو الشركة")
                return@launch
            }
            if (id == 0L) {
                repository.insertSupplier(
                    SupplierEntity(
                        companyName = cleanCompany,
                        agentName = agentName.trim(),
                        phone = phone.trim()
                    )
                )
                _uiMessage.emit("تمت إضافة المورد ($cleanCompany) بنجاح")
            } else {
                repository.updateSupplier(
                    SupplierEntity(
                        id = id,
                        companyName = cleanCompany,
                        agentName = agentName.trim(),
                        phone = phone.trim()
                    )
                )
                _uiMessage.emit("تم تحديث بيانات المورد بنجاح")
            }
        }
    }

    fun deleteSupplier(supplier: SupplierEntity) {
        viewModelScope.launch {
            repository.deleteSupplier(supplier)
            _uiMessage.emit("تم حذف المورد (${supplier.companyName}) وجميع معاملاته")
        }
    }

    fun addSupplierTransaction(
        supplierId: Long,
        type: String,
        amount: Double,
        invoiceDetails: String
    ) {
        viewModelScope.launch {
            if (amount <= 0.0) {
                _uiMessage.emit("يرجى إدخال مبلغ صحيح أكبر من الصفر")
                return@launch
            }
            val defaultDetails = if (type == SupplierTransactionEntity.TYPE_CREDIT_PURCHASE) "بضاعة بالآجل" else "سداد دفعة للمورد"
            repository.insertSupplierTransaction(
                SupplierTransactionEntity(
                    supplierId = supplierId,
                    type = type,
                    amount = amount,
                    invoiceDetails = invoiceDetails.trim().ifEmpty { defaultDetails }
                )
            )
            val msg = if (type == SupplierTransactionEntity.TYPE_CREDIT_PURCHASE) "تم تسجيل فاتورة البضاعة الآجلة" else "تم تسجيل دفعة السداد للمورد"
            _uiMessage.emit(msg)
        }
    }

    fun deleteSupplierTransaction(tx: SupplierTransactionEntity) {
        viewModelScope.launch {
            repository.deleteSupplierTransaction(tx)
            _uiMessage.emit("تم حذف المعاملة وتحديث الرصيد")
        }
    }

    // ==================== تصدير PDF ومشاركة واتساب ====================
    fun exportAndShareCustomerPdf(context: Context, customerWithBalance: CustomerWithBalance) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val settings = settingsDataStore.settingsFlow.first()
                val transactions = repository.getTransactionsForCustomerSync(customerWithBalance.customer.id)
                val result = PdfExportHelper.generateCustomerStatementPdf(
                    context = context,
                    storeName = settings.storeName,
                    customerWithBalance = customerWithBalance,
                    transactions = transactions
                )
                result.onSuccess { pdfFile ->
                    PdfExportHelper.sharePdfViaWhatsApp(
                        context = context,
                        pdfFile = pdfFile,
                        partyName = customerWithBalance.customer.name,
                        remainingBalance = customerWithBalance.remainingBalance
                    )
                }.onFailure { err ->
                    _uiMessage.emit("فشل إنشاء ملف PDF: ${err.localizedMessage}")
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun exportAndShareSupplierPdf(context: Context, supplierWithBalance: SupplierWithBalance) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val settings = settingsDataStore.settingsFlow.first()
                val transactions = repository.getTransactionsForSupplierSync(supplierWithBalance.supplier.id)
                val result = PdfExportHelper.generateSupplierStatementPdf(
                    context = context,
                    storeName = settings.storeName,
                    supplierWithBalance = supplierWithBalance,
                    transactions = transactions
                )
                result.onSuccess { pdfFile ->
                    PdfExportHelper.sharePdfViaWhatsApp(
                        context = context,
                        pdfFile = pdfFile,
                        partyName = supplierWithBalance.supplier.companyName,
                        remainingBalance = supplierWithBalance.remainingBalance
                    )
                }.onFailure { err ->
                    _uiMessage.emit("فشل إنشاء ملف PDF: ${err.localizedMessage}")
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    // ==================== النسخ الاحتياطي المحلي والسحابي ====================
    fun exportLocalBackup(context: Context, destinationUri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = BackupManager.exportDatabaseToUri(context, destinationUri)
                res.onSuccess {
                    settingsDataStore.updateLastBackupTimestamp(System.currentTimeMillis())
                    _uiMessage.emit("تم حفظ النسخة الاحتياطية في ذاكرة الهاتف بنجاح")
                }.onFailure {
                    _uiMessage.emit("تعذر تصدير النسخة الاحتياطية: ${it.localizedMessage}")
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun restoreLocalBackup(context: Context, sourceUri: Uri, onRestored: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = BackupManager.restoreDatabaseFromUri(context, sourceUri)
                res.onSuccess {
                    _uiMessage.emit("تمت استعادة البيانات بنجاح! جاري تحديث الواجهة...")
                    onRestored()
                }.onFailure {
                    _uiMessage.emit("فشل استعادة قاعدة البيانات: تأكد من اختيار ملف صحيح")
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun shareBackupFileManually(context: Context) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                BackupManager.shareDatabaseManually(context).onFailure {
                    _uiMessage.emit("تعذر مشاركة ملف النسخة الاحتياطية: ${it.localizedMessage}")
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun saveEmailSettings(
        context: Context,
        storeName: String,
        email: String,
        appPassword: String,
        enableDailyBackup: Boolean
    ) {
        viewModelScope.launch {
            settingsDataStore.saveSettings(
                storeName = storeName,
                backupEmail = email,
                appPassword = appPassword,
                isDailyBackupEnabled = enableDailyBackup
            )
            if (enableDailyBackup && email.isNotBlank() && appPassword.isNotBlank()) {
                EmailBackupWorker.scheduleDailyBackup(context)
                _uiMessage.emit("تم حفظ الإعدادات وتفعيل النسخ الاحتياطي اليومي التلقائي للبريد")
            } else {
                EmailBackupWorker.cancelDailyBackup(context)
                _uiMessage.emit("تم حفظ الإعدادات بنجاح")
            }
        }
    }

    fun sendImmediateEmailBackup(
        context: Context,
        storeName: String,
        email: String,
        appPassword: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                settingsDataStore.saveSettings(
                    storeName = storeName,
                    backupEmail = email,
                    appPassword = appPassword,
                    isDailyBackupEnabled = backupSettings.value.isDailyBackupEnabled
                )
                val result = BackupManager.sendDatabaseByEmail(
                    context = context,
                    recipientEmail = email,
                    appPassword = appPassword,
                    storeName = storeName
                )
                result.onSuccess {
                    settingsDataStore.updateLastBackupTimestamp(System.currentTimeMillis())
                    _uiMessage.emit("تم إرسال النسخة الاحتياطية إلى بريدك الإلكتروني بنجاح!")
                }.onFailure { err ->
                    _uiMessage.emit("فشل الإرسال للبريد: تأكد من كلمة مرور التطبيقات (App Password) والاتصال بالإنترنت. (${err.localizedMessage})")
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    class Factory(
        private val repository: LedgerRepository,
        private val settingsDataStore: SettingsDataStore
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LedgerViewModel(repository, settingsDataStore) as T
        }
    }
}
```
