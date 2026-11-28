package com.smartgrocery.ledger.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.smartgrocery.ledger.data.local.entity.SupplierEntity
import com.smartgrocery.ledger.data.local.entity.SupplierTransactionEntity
import com.smartgrocery.ledger.data.local.model.RecentTransactionItem
import com.smartgrocery.ledger.data.local.model.SupplierWithBalance
import kotlinx.coroutines.flow.Flow

@Dao
interface SupplierDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSupplier(supplier: SupplierEntity): Long

    @Update
    suspend fun updateSupplier(supplier: SupplierEntity)

    @Delete
    suspend fun deleteSupplier(supplier: SupplierEntity)

    @Query("""
        SELECT s.*,
               COALESCE(SUM(CASE WHEN t.type = 'CREDIT_PURCHASE' THEN t.amount ELSE 0.0 END), 0.0) AS totalCredit,
               COALESCE(SUM(CASE WHEN t.type = 'PAYMENT' THEN t.amount ELSE 0.0 END), 0.0) AS totalPaid
        FROM suppliers s
        LEFT JOIN supplier_transactions t ON s.id = t.supplierId
        GROUP BY s.id
        ORDER BY s.companyName ASC
    """)
    fun getAllSuppliersWithBalance(): Flow<List<SupplierWithBalance>>

    @Query("""
        SELECT s.*,
               COALESCE(SUM(CASE WHEN t.type = 'CREDIT_PURCHASE' THEN t.amount ELSE 0.0 END), 0.0) AS totalCredit,
               COALESCE(SUM(CASE WHEN t.type = 'PAYMENT' THEN t.amount ELSE 0.0 END), 0.0) AS totalPaid
        FROM suppliers s
        LEFT JOIN supplier_transactions t ON s.id = t.supplierId
        WHERE s.id = :supplierId
        GROUP BY s.id
    """)
    fun getSupplierWithBalanceById(supplierId: Long): Flow<SupplierWithBalance?>

    @Query("""
        SELECT COALESCE(SUM(CASE WHEN type = 'CREDIT_PURCHASE' THEN amount ELSE -amount END), 0.0)
        FROM supplier_transactions
    """)
    fun getTotalSuppliersRemainingDebt(): Flow<Double>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: SupplierTransactionEntity): Long

    @Delete
    suspend fun deleteTransaction(transaction: SupplierTransactionEntity)

    @Query("SELECT * FROM supplier_transactions WHERE supplierId = :supplierId ORDER BY timestamp DESC")
    fun getTransactionsForSupplier(supplierId: Long): Flow<List<SupplierTransactionEntity>>

    @Query("SELECT * FROM supplier_transactions WHERE supplierId = :supplierId ORDER BY timestamp ASC")
    suspend fun getTransactionsForSupplierSync(supplierId: Long): List<SupplierTransactionEntity>

    /**
     * استعلام موحد (UNION ALL) يجلب أحدث 25 معاملة من الزبائن والموردين معاً لعرضها في لوحة التحكم
     */
    @Query("""
        SELECT ct.id AS id,
               c.id AS partyId,
               c.name AS partyName,
               1 AS isCustomer,
               ct.type AS transactionType,
               ct.amount AS amount,
               ct.description AS description,
               ct.timestamp AS timestamp
        FROM customer_transactions ct
        INNER JOIN customers c ON c.id = ct.customerId
        UNION ALL
        SELECT st.id AS id,
               s.id AS partyId,
               s.companyName AS partyName,
               0 AS isCustomer,
               st.type AS transactionType,
               st.amount AS amount,
               st.invoiceDetails AS description,
               st.timestamp AS timestamp
        FROM supplier_transactions st
        INNER JOIN suppliers s ON s.id = st.supplierId
        ORDER BY timestamp DESC
        LIMIT 25
    """)
    fun getRecentCombinedTransactions(): Flow<List<RecentTransactionItem>>
}
