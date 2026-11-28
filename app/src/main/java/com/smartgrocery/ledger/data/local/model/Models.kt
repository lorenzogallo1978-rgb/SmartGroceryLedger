package com.smartgrocery.ledger.data.local.model

import androidx.room.Embedded
import com.smartgrocery.ledger.data.local.entity.CustomerEntity
import com.smartgrocery.ledger.data.local.entity.SupplierEntity

/**
 * نموذج يدمج بيانات الزبون مع إجمالي الديون والمدفوعات والرصيد المتبقي المحسوب تلقائياً
 */
data class CustomerWithBalance(
    @Embedded
    val customer: CustomerEntity,
    val totalDebt: Double,
    val totalPaid: Double
) {
    val remainingBalance: Double
        get() = totalDebt - totalPaid
}

/**
 * نموذج يدمج بيانات المورد مع إجمالي البضاعة الآجلة والمدفوعات والرصيد المستحق للمورد
 */
data class SupplierWithBalance(
    @Embedded
    val supplier: SupplierEntity,
    val totalCredit: Double,
    val totalPaid: Double
) {
    val remainingBalance: Double
        get() = totalCredit - totalPaid
}

/**
 * نموذج موحد لعرض أحدث المعاملات (سواء لزبون أو لمورد) في الشاشة الرئيسية (لوحة التحكم)
 */
data class RecentTransactionItem(
    val id: Long,
    val partyId: Long,
    val partyName: String,
    val isCustomer: Boolean,
    val transactionType: String,
    val amount: Double,
    val description: String,
    val timestamp: Long
)
