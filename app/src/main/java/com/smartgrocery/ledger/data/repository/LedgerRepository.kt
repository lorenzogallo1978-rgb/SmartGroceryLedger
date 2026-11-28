package com.smartgrocery.ledger.data.repository

import android.content.Context
import com.smartgrocery.ledger.data.local.AppDatabase
import com.smartgrocery.ledger.data.local.entity.CustomerEntity
import com.smartgrocery.ledger.data.local.entity.CustomerTransactionEntity
import com.smartgrocery.ledger.data.local.entity.SupplierEntity
import com.smartgrocery.ledger.data.local.entity.SupplierTransactionEntity
import com.smartgrocery.ledger.data.local.model.CustomerWithBalance
import com.smartgrocery.ledger.data.local.model.RecentTransactionItem
import com.smartgrocery.ledger.data.local.model.SupplierWithBalance
import kotlinx.coroutines.flow.Flow

class LedgerRepository(private val context: Context) {

    private val db: AppDatabase
        get() = AppDatabase.getInstance(context)

    // ==================== قسم الزبائن ====================

    fun getAllCustomersWithBalance(): Flow<List<CustomerWithBalance>> =
        db.customerDao().getAllCustomersWithBalance()

    fun getCustomerWithBalanceById(customerId: Long): Flow<CustomerWithBalance?> =
        db.customerDao().getCustomerWithBalanceById(customerId)

    fun getTotalCustomersRemainingDebt(): Flow<Double> =
        db.customerDao().getTotalCustomersRemainingDebt()

    fun getTransactionsForCustomer(customerId: Long): Flow<List<CustomerTransactionEntity>> =
        db.customerDao().getTransactionsForCustomer(customerId)

    suspend fun getTransactionsForCustomerSync(customerId: Long): List<CustomerTransactionEntity> =
        db.customerDao().getTransactionsForCustomerSync(customerId)

    suspend fun insertCustomer(customer: CustomerEntity): Long =
        db.customerDao().insertCustomer(customer)

    suspend fun updateCustomer(customer: CustomerEntity) =
        db.customerDao().updateCustomer(customer)

    suspend fun deleteCustomer(customer: CustomerEntity) =
        db.customerDao().deleteCustomer(customer)

    suspend fun insertCustomerTransaction(transaction: CustomerTransactionEntity): Long =
        db.customerDao().insertTransaction(transaction)

    suspend fun deleteCustomerTransaction(transaction: CustomerTransactionEntity) =
        db.customerDao().deleteTransaction(transaction)

    // ==================== قسم الموردين ====================

    fun getAllSuppliersWithBalance(): Flow<List<SupplierWithBalance>> =
        db.supplierDao().getAllSuppliersWithBalance()

    fun getSupplierWithBalanceById(supplierId: Long): Flow<SupplierWithBalance?> =
        db.supplierDao().getSupplierWithBalanceById(supplierId)

    fun getTotalSuppliersRemainingDebt(): Flow<Double> =
        db.supplierDao().getTotalSuppliersRemainingDebt()

    fun getTransactionsForSupplier(supplierId: Long): Flow<List<SupplierTransactionEntity>> =
        db.supplierDao().getTransactionsForSupplier(supplierId)

    suspend fun getTransactionsForSupplierSync(supplierId: Long): List<SupplierTransactionEntity> =
        db.supplierDao().getTransactionsForSupplierSync(supplierId)

    suspend fun insertSupplier(supplier: SupplierEntity): Long =
        db.supplierDao().insertSupplier(supplier)

    suspend fun updateSupplier(supplier: SupplierEntity) =
        db.supplierDao().updateSupplier(supplier)

    suspend fun deleteSupplier(supplier: SupplierEntity) =
        db.supplierDao().deleteSupplier(supplier)

    suspend fun insertSupplierTransaction(transaction: SupplierTransactionEntity): Long =
        db.supplierDao().insertTransaction(transaction)

    suspend fun deleteSupplierTransaction(transaction: SupplierTransactionEntity) =
        db.supplierDao().deleteTransaction(transaction)

    // ==================== لوحة التحكم ====================

    fun getRecentCombinedTransactions(): Flow<List<RecentTransactionItem>> =
        db.supplierDao().getRecentCombinedTransactions()
}
