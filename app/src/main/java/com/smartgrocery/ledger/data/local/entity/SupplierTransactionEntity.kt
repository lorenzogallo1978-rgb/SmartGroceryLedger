package com.smartgrocery.ledger.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "supplier_transactions",
    foreignKeys = [
        ForeignKey(
            entity = SupplierEntity::class,
            parentColumns = ["id"],
            childColumns = ["supplierId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["supplierId"])]
)
data class SupplierTransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val supplierId: Long,
    /**
     * "CREDIT_PURCHASE" -> استلام بضاعة بالآجل (دين للمورد)
     * "PAYMENT" -> تسجيل دفعة سداد للمورد
     */
    val type: String,
    val amount: Double,
    val invoiceDetails: String,
    val timestamp: Long = System.currentTimeMillis()
) {
    companion object {
        const val TYPE_CREDIT_PURCHASE = "CREDIT_PURCHASE"
        const val TYPE_PAYMENT = "PAYMENT"
    }
}
