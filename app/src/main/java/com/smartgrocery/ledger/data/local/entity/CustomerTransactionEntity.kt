package com.smartgrocery.ledger.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "customer_transactions",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["customerId"])]
)
data class CustomerTransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val customerId: Long,
    /**
     * "DEBT" -> تسجيل دين على الزبون (أصناف مشتراة بالآجل)
     * "PAYMENT" -> تسجيل دفعة سداد من الزبون
     */
    val type: String,
    val amount: Double,
    val description: String,
    val timestamp: Long = System.currentTimeMillis()
) {
    companion object {
        const val TYPE_DEBT = "DEBT"
        const val TYPE_PAYMENT = "PAYMENT"
    }
}
