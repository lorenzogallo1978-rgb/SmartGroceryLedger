package com.smartgrocery.ledger.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.smartgrocery.ledger.data.local.dao.CustomerDao
import com.smartgrocery.ledger.data.local.dao.SupplierDao
import com.smartgrocery.ledger.data.local.entity.CustomerEntity
import com.smartgrocery.ledger.data.local.entity.CustomerTransactionEntity
import com.smartgrocery.ledger.data.local.entity.SupplierEntity
import com.smartgrocery.ledger.data.local.entity.SupplierTransactionEntity

@Database(
    entities = [
        CustomerEntity::class,
        CustomerTransactionEntity::class,
        SupplierEntity::class,
        SupplierTransactionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun customerDao(): CustomerDao
    abstract fun supplierDao(): SupplierDao

    companion object {
        const val DATABASE_NAME = "smart_grocery_ledger.db"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                    // نستخدم وضع TRUNCATE لضمان دمج جميع البيانات مباشرة في ملف .db واحد
                    // مما يسهل عملية النسخ الاحتياطي والاستعادة وإرسال الملف عبر البريد الإلكتروني
                    .setJournalMode(JournalMode.TRUNCATE)
                    .build()
                INSTANCE = instance
                instance
            }
        }

        /**
         * إغلاق قاعدة البيانات وتصفير المرجع قبل استبدال ملف قاعدة البيانات أثناء الاستعادة
         */
        fun closeAndReset() {
            synchronized(this) {
                INSTANCE?.close()
                INSTANCE = null
            }
        }
    }
}
