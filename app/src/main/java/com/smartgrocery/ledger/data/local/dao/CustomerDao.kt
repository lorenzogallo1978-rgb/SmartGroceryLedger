package com.smartgrocery.ledger.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.smartgrocery.ledger.data.local.entity.CustomerEntity
import com.smartgrocery.ledger.data.local.entity.CustomerTransactionEntity
import com.smartgrocery.ledger.data.local.model.CustomerWithBalance
import kotlinx.coroutines.flow.Flow

@Dao
interface CustomerDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    @Delete
    suspend fun deleteCustomer(customer: CustomerEntity)

    @Query("""
        SELECT c.*,
               COALESCE(SUM(CASE WHEN t.type = 'DEBT' THEN t.amount ELSE 0.0 END), 0.0) AS totalDebt,
               COALESCE(SUM(CASE WHEN t.type = 'PAYMENT' THEN t.amount ELSE 0.0 END), 0.0) AS totalPaid
        FROM customers c
        LEFT JOIN customer_transactions t ON c.id = t.customerId
        GROUP BY c.id
        ORDER BY c.name ASC
    """)
    fun getAllCustomersWithBalance(): Flow<List<CustomerWithBalance>>

    @Query("""
        SELECT c.*,
               COALESCE(SUM(CASE WHEN t.type = 'DEBT' THEN t.amount ELSE 0.0 END), 0.0) AS totalDebt,
               COALESCE(SUM(CASE WHEN t.type = 'PAYMENT' THEN t.amount ELSE 0.0 END), 0.0) AS totalPaid
        FROM customers c
        LEFT JOIN customer_transactions t ON c.id = t.customerId
        WHERE c.id = :customerId
        GROUP BY c.id
    """)
    fun getCustomerWithBalanceById(customerId: Long): Flow<CustomerWithBalance?>

    @Query("""
        SELECT COALESCE(SUM(CASE WHEN type = 'DEBT' THEN amount ELSE -amount END), 0.0)
        FROM customer_transactions
    """)
    fun getTotalCustomersRemainingDebt(): Flow<Double>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: CustomerTransactionEntity): Long

    @Delete
    suspend fun deleteTransaction(transaction: CustomerTransactionEntity)

    @Query("SELECT * FROM customer_transactions WHERE customerId = :customerId ORDER BY timestamp DESC")
    fun getTransactionsForCustomer(customerId: Long): Flow<List<CustomerTransactionEntity>>

    @Query("SELECT * FROM customer_transactions WHERE customerId = :customerId ORDER BY timestamp ASC")
    suspend fun getTransactionsForCustomerSync(customerId: Long): List<CustomerTransactionEntity>
}
