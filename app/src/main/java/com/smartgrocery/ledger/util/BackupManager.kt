package com.smartgrocery.ledger.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.smartgrocery.ledger.data.local.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Properties
import javax.activation.DataHandler
import javax.activation.FileDataSource
import javax.mail.Authenticator
import javax.mail.Message
import javax.mail.PasswordAuthentication
import javax.mail.Session
import javax.mail.Transport
import javax.mail.internet.InternetAddress
import javax.mail.internet.MimeBodyPart
import javax.mail.internet.MimeMessage
import javax.mail.internet.MimeMultipart

object BackupManager {
    /**
     * تصدير قاعدة البيانات المحلية وحفظها في ذاكرة الهاتف عبر مستكشف الملفات (SAF)
     */
    suspend fun exportDatabaseToUri(context: Context, destinationUri: Uri): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                // التأكد من كتابة جميع التغييرات في ملف قاعدة البيانات الرئيسي
                AppDatabase.getInstance(context).openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").close()
                val dbFile = context.getDatabasePath(AppDatabase.DATABASE_NAME)
                if (!dbFile.exists()) {
                    throw IllegalStateException("ملف قاعدة البيانات غير موجود حالياً")
                }
                context.contentResolver.openOutputStream(destinationUri)?.use { outputStream ->
                    FileInputStream(dbFile).use { inputStream ->
                        inputStream.copyTo(outputStream)
                    }
                } ?: throw IllegalStateException("تعذر فتح مسار الحفظ المختار")
                Unit // <--- تم إضافة هذا السطر لحل المشكلة
            }
        }

    /**
     * استعادة قاعدة البيانات من ملف خارجي اختاره المستخدم من ذاكرة الهاتف
     */
    suspend fun restoreDatabaseFromUri(context: Context, sourceUri: Uri): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val dbFile = context.getDatabasePath(AppDatabase.DATABASE_NAME)
                // إغلاق قاعدة البيانات الحالية قبل استبدال الملف
                AppDatabase.closeAndReset()
                // حذف ملفات الـ journal أو الـ wal المؤقتة إن وجدت
                File(dbFile.path + "-wal").delete()
                File(dbFile.path + "-shm").delete()
                File(dbFile.path + "-journal").delete()
                context.contentResolver.openInputStream(sourceUri)?.use { inputStream ->
                    FileOutputStream(dbFile, false).use { outputStream ->
                        inputStream.copyTo(outputStream)
                    }
                } ?: throw IllegalStateException("تعذر قراءة ملف النسخة الاحتياطية")
                // إعادة تهيئة قاعدة البيانات للتحقق من سلامة الملف المستعاد
                AppDatabase.getInstance(context).openHelper.writableDatabase
                Unit
            }
        }

    /**
     * مشاركة ملف قاعدة البيانات يدوياً عبر تطبيقات المشاركة (درايف، تيليجرام، بريد، إلخ)
     */
    suspend fun shareDatabaseManually(context: Context): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                AppDatabase.getInstance(context).openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").close()
                val dbFile = context.getDatabasePath(AppDatabase.DATABASE_NAME)
                val backupDir = File(context.cacheDir, "backups").apply { mkdirs() }
                val dateStr = SimpleDateFormat("yyyyMMdd_HHmm", Locale.ENGLISH).format(Date())
                val sharedCopy = File(backupDir, "SmartGrocery_Backup_$dateStr.db")
                dbFile.copyTo(sharedCopy, overwrite = true)
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    sharedCopy
                )
                withContext(Dispatchers.Main) {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/octet-stream"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, "نسخة احتياطية - دفتر البقالة الذكي ($dateStr)")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "مشاركة ملف النسخة الاحتياطية"))
                }
            }
        }

    /**
     * إرسال نسخة من قاعدة البيانات تلقائياً في الخلفية إلى البريد الإلكتروني عبر SMTP (JavaMail)
     */
    suspend fun sendDatabaseByEmail(
        context: Context,
        recipientEmail: String,
        appPassword: String,
        storeName: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanEmail = recipientEmail.trim()
            val cleanPassword = appPassword.replace(" ", "").trim()
            require(cleanEmail.isNotEmpty() && cleanEmail.contains("@")) {
                "يرجى إدخال بريد إلكتروني صحيح"
            }
            require(cleanPassword.isNotEmpty()) {
                "يرجى إدخال كلمة مرور التطبيقات (App Password)"
            }
            // تفريغ أي بيانات معلقة إلى ملف قاعدة البيانات الأساسي
            AppDatabase.getInstance(context).openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").close()
            val dbFile = context.getDatabasePath(AppDatabase.DATABASE_NAME)
            if (!dbFile.exists()) {
                throw IllegalStateException("قاعدة البيانات فارغة أو غير موجودة بعد")
            }
            val backupDir = File(context.cacheDir, "backups").apply { mkdirs() }
            val dateStr = SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.ENGLISH).format(Date())
            val backupCopy = File(backupDir, "SmartGrocery_Backup_$dateStr.db")
            dbFile.copyTo(backupCopy, overwrite = true)
            val props = Properties().apply {
                put("mail.smtp.auth", "true")
                put("mail.smtp.starttls.enable", "true")
                put("mail.smtp.starttls.required", "true")
                put("mail.smtp.host", "smtp.gmail.com")
                put("mail.smtp.port", "587")
                put("mail.smtp.connectiontimeout", "20000")
                put("mail.smtp.timeout", "20000")
                put("mail.smtp.ssl.protocols", "TLSv1.2")
            }
            val session = Session.getInstance(props, object : Authenticator() {
                override fun getPasswordAuthentication(): PasswordAuthentication {
                    return PasswordAuthentication(cleanEmail, cleanPassword)
                }
            })
            val message = MimeMessage(session).apply {
                setFrom(InternetAddress(cleanEmail, storeName, "UTF-8"))
                setRecipients(Message.RecipientType.TO, InternetAddress.parse(cleanEmail))
                subject = "نسخة احتياطية يومية - $storeName ($dateStr)"
                val textBodyPart = MimeBodyPart().apply {
                    setText(
                        """
                        مرحباً بك،
                        
                        مرفق في هذه الرسالة ملف النسخة الاحتياطية لقاعدة بيانات تطبيق "دفتر البقالة الذكي" الخاص بـ ($storeName).
                        تاريخ النسخة: $dateStr
                        
                        لاستعادة بياناتك في أي وقت أو عند تغيير الهاتف:
                        1. قم بتحميل الملف المرفق (${backupCopy.name}) على هاتفك.
                        2. افتح تطبيق دفتر البقالة الذكي -> الإعدادات والنسخ الاحتياطي.
                        3. اضغط على "استعادة البيانات من ملف محفوظ" واختر هذا الملف.
                        """.trimIndent(),
                        "UTF-8"
                    )
                }
                val attachmentBodyPart = MimeBodyPart().apply {
                    val source = FileDataSource(backupCopy)
                    dataHandler = DataHandler(source)
                    fileName = backupCopy.name
                }
                val multipart = MimeMultipart().apply {
                    addBodyPart(textBodyPart)
                    addBodyPart(attachmentBodyPart)
                }
                setContent(multipart)
            }
            Transport.send(message)
        }
    }
}
