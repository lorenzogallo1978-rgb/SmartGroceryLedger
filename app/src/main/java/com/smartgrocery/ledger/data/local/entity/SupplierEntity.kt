package com.smartgrocery.ledger.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "suppliers")
data class SupplierEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val companyName: String,
    val agentName: String,
    val phone: String,
    val createdAt: Long = System.currentTimeMillis()
)
