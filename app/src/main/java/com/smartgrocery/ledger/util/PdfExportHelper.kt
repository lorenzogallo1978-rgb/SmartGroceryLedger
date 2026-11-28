package com.smartgrocery.ledger.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.widget.Toast
import androidx.core.content.FileProvider
import com.smartgrocery.ledger.data.local.entity.CustomerTransactionEntity
import com.smartgrocery.ledger.data.local.entity.SupplierTransactionEntity
import com.smartgrocery.ledger.data.local.model.CustomerWithBalance
import com.smartgrocery.ledger.data.local.model.SupplierWithBalance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfExportHelper {

    private const val PAGE_WIDTH = 595 // A4 width in points
    private const val PAGE_HEIGHT = 842 // A4 height in points
    private const val MARGIN = 36f

    /**
     * توليد كشف حساب PDF مفصل للزبون باللغة العربية
     */
    suspend fun generateCustomerStatementPdf(
        context: Context,
        storeName: String,
        customerWithBalance: CustomerWithBalance,
        transactions: List<CustomerTransactionEntity>
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val pdfDocument = PdfDocument()
            val dateFormat = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.ENGLISH)

            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0D6E4F")
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }

            val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.DKGRAY
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                textAlign = Paint.Align.RIGHT
            }

            val boldRightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }

            val tableHeaderBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0D6E4F")
                style = Paint.Style.FILL
            }

            val tableHeaderTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 12f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }

            val rowTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 11f
                textAlign = Paint.Align.RIGHT
            }

            val debtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#C62828")
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }

            val paymentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#2E7D32")
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }

            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.LTGRAY
                strokeWidth = 1f
            }

            val boxBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F1F8F5")
                style = Paint.Style.FILL
            }

            var pageNumber = 1
            var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            var page = pdfDocument.startPage(pageInfo)
            var canvas: Canvas = page.canvas
            var currentY = MARGIN + 24f

            // ترويسة الصفحة الأولى
            canvas.drawText("$storeName - كشف حساب زبون", PAGE_WIDTH / 2f, currentY, headerPaint)
            currentY += 28f

            // صندوق معلومات الزبون والملخص المالي
            val summaryBox = RectF(MARGIN, currentY, PAGE_WIDTH - MARGIN, currentY + 95f)
            canvas.drawRoundRect(summaryBox, 8f, 8f, boxBgPaint)

            val rightEdge = PAGE_WIDTH - MARGIN - 14f
            val leftColEdge = (PAGE_WIDTH / 2f) - 10f

            currentY += 22f
            canvas.drawText("اسم الزبون: ${customerWithBalance.customer.name}", rightEdge, currentY, boldRightPaint)
            canvas.drawText("تاريخ الكشف: ${dateFormat.format(Date())}", leftColEdge, currentY, subHeaderPaint)

            currentY += 22f
            canvas.drawText("رقم الهاتف: ${customerWithBalance.customer.phone.ifEmpty { "غير مسجل" }}", rightEdge, currentY, subHeaderPaint)
            canvas.drawText("إجمالي الديون المسجلة: ${formatAmount(customerWithBalance.totalDebt)}", leftColEdge, currentY, subHeaderPaint)

            currentY += 22f
            canvas.drawText("إجمالي المسدد: ${formatAmount(customerWithBalance.totalPaid)}", rightEdge, currentY, subHeaderPaint)
            canvas.drawText("الرصيد المتبقي المطلوب: ${formatAmount(customerWithBalance.remainingBalance)}", leftColEdge, currentY, boldRightPaint)

            currentY += 42f

            // دالة رسم رأس الجدول (من اليمين لليسار)
            fun drawTableHeader(c: Canvas, y: Float): Float {
                c.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 28f, tableHeaderBgPaint)
                val textY = y + 18f
                c.drawText("التاريخ", PAGE_WIDTH - MARGIN - 10f, textY, tableHeaderTextPaint)
                c.drawText("نوع العملية", PAGE_WIDTH - MARGIN - 125f, textY, tableHeaderTextPaint)
                c.drawText("البيان / الأصناف", PAGE_WIDTH - MARGIN - 220f, textY, tableHeaderTextPaint)
                c.drawText("المبلغ", MARGIN + 80f, textY, tableHeaderTextPaint)
                return y + 28f
            }

            currentY = drawTableHeader(canvas, currentY)

            if (transactions.isEmpty()) {
                currentY += 30f
                canvas.drawText("لا توجد معاملات مسجلة لهذا الزبون حتى الآن.", rightEdge, currentY, subHeaderPaint)
            } else {
                transactions.forEach { tx ->
                    if (currentY > PAGE_HEIGHT - 70f) {
                        pdfDocument.finishPage(page)
                        pageNumber++
                        pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                        page = pdfDocument.startPage(pageInfo)
                        canvas = page.canvas
                        currentY = MARGIN + 20f
                        currentY = drawTableHeader(canvas, currentY)
                    }

                    currentY += 22f
                    val dateStr = dateFormat.format(Date(tx.timestamp))
                    val isDebt = tx.type == CustomerTransactionEntity.TYPE_DEBT
                    val typeLabel = if (isDebt) "دين (عليه)" else "دفعة (سداد)"
                    val desc = if (tx.description.length > 35) tx.description.take(35) + "..." else tx.description.ifEmpty { "-" }
                    val amountStr = (if (isDebt) "+ " else "- ") + formatAmount(tx.amount)

                    canvas.drawText(dateStr, PAGE_WIDTH - MARGIN - 10f, currentY, rowTextPaint)
                    canvas.drawText(typeLabel, PAGE_WIDTH - MARGIN - 125f, currentY, if (isDebt) debtPaint else paymentPaint)
                    canvas.drawText(desc, PAGE_WIDTH - MARGIN - 220f, currentY, rowTextPaint)
                    canvas.drawText(amountStr, MARGIN + 80f, currentY, if (isDebt) debtPaint else paymentPaint)

                    currentY += 8f
                    canvas.drawLine(MARGIN, currentY, PAGE_WIDTH - MARGIN, currentY, linePaint)
                }
            }

            // تذييل الصفحة النهائية
            currentY = (PAGE_HEIGHT - 30f).coerceAtLeast(currentY + 30f)
            canvas.drawText(
                "تم الإنشاء بواسطة تطبيق دفتر البقالة الذكي - صفحة $pageNumber",
                PAGE_WIDTH / 2f,
                PAGE_HEIGHT - 20f,
                Paint(subHeaderPaint).apply { textAlign = Paint.Align.CENTER; textSize = 10f }
            )

            pdfDocument.finishPage(page)

            val pdfDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
            val safeName = customerWithBalance.customer.name.replace(Regex("[^\\p{L}\\p{N}_-]"), "_")
            val pdfFile = File(pdfDir, "كشف_حساب_زبون_${safeName}.pdf")
            FileOutputStream(pdfFile).use { out ->
                pdfDocument.writeTo(out)
            }
            pdfDocument.close()
            pdfFile
        }
    }

    /**
     * توليد كشف حساب PDF مفصل للمورد باللغة العربية
     */
    suspend fun generateSupplierStatementPdf(
        context: Context,
        storeName: String,
        supplierWithBalance: SupplierWithBalance,
        transactions: List<SupplierTransactionEntity>
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val pdfDocument = PdfDocument()
            val dateFormat = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.ENGLISH)

            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1565C0")
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }

            val subHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.DKGRAY
                textSize = 13f
                textAlign = Paint.Align.RIGHT
            }

            val boldRightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }

            val tableHeaderBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1565C0")
                style = Paint.Style.FILL
            }

            val tableHeaderTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 12f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }

            val rowTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 11f
                textAlign = Paint.Align.RIGHT
            }

            val creditPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E65100")
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }

            val paymentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#2E7D32")
                textSize = 11f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.RIGHT
            }

            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.LTGRAY
                strokeWidth = 1f
            }

            val boxBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E3F2FD")
                style = Paint.Style.FILL
            }

            var pageNumber = 1
            var pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            var page = pdfDocument.startPage(pageInfo)
            var canvas: Canvas = page.canvas
            var currentY = MARGIN + 24f

            canvas.drawText("$storeName - كشف حساب مورد", PAGE_WIDTH / 2f, currentY, headerPaint)
            currentY += 28f

            val summaryBox = RectF(MARGIN, currentY, PAGE_WIDTH - MARGIN, currentY + 95f)
            canvas.drawRoundRect(summaryBox, 8f, 8f, boxBgPaint)

            val rightEdge = PAGE_WIDTH - MARGIN - 14f
            val leftColEdge = (PAGE_WIDTH / 2f) - 10f

            currentY += 22f
            canvas.drawText("الشركة / المورد: ${supplierWithBalance.supplier.companyName}", rightEdge, currentY, boldRightPaint)
            canvas.drawText("تاريخ الكشف: ${dateFormat.format(Date())}", leftColEdge, currentY, subHeaderPaint)

            currentY += 22f
            canvas.drawText("اسم المندوب: ${supplierWithBalance.supplier.agentName.ifEmpty { "-" }} | هاتف: ${supplierWithBalance.supplier.phone}", rightEdge, currentY, subHeaderPaint)
            canvas.drawText("إجمالي الفواتير الآجلة: ${formatAmount(supplierWithBalance.totalCredit)}", leftColEdge, currentY, subHeaderPaint)

            currentY += 22f
            canvas.drawText("إجمالي المدفوع للمورد: ${formatAmount(supplierWithBalance.totalPaid)}", rightEdge, currentY, subHeaderPaint)
            canvas.drawText("الرصيد المستحق للمورد: ${formatAmount(supplierWithBalance.remainingBalance)}", leftColEdge, currentY, boldRightPaint)

            currentY += 42f

            fun drawTableHeader(c: Canvas, y: Float): Float {
                c.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 28f, tableHeaderBgPaint)
                val textY = y + 18f
                c.drawText("التاريخ", PAGE_WIDTH - MARGIN - 10f, textY, tableHeaderTextPaint)
                c.drawText("نوع العملية", PAGE_WIDTH - MARGIN - 125f, textY, tableHeaderTextPaint)
                c.drawText("رقم الفاتورة / البيان", PAGE_WIDTH - MARGIN - 220f, textY, tableHeaderTextPaint)
                c.drawText("المبلغ", MARGIN + 80f, textY, tableHeaderTextPaint)
                return y + 28f
            }

            currentY = drawTableHeader(canvas, currentY)

            if (transactions.isEmpty()) {
                currentY += 30f
                canvas.drawText("لا توجد معاملات مسجلة لهذا المورد حتى الآن.", rightEdge, currentY, subHeaderPaint)
            } else {
                transactions.forEach { tx ->
                    if (currentY > PAGE_HEIGHT - 70f) {
                        pdfDocument.finishPage(page)
                        pageNumber++
                        pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                        page = pdfDocument.startPage(pageInfo)
                        canvas = page.canvas
                        currentY = MARGIN + 20f
                        currentY = drawTableHeader(canvas, currentY)
                    }

                    currentY += 22f
                    val dateStr = dateFormat.format(Date(tx.timestamp))
                    val isCredit = tx.type == SupplierTransactionEntity.TYPE_CREDIT_PURCHASE
                    val typeLabel = if (isCredit) "بضاعة بالآجل" else "سداد للمورد"
                    val desc = if (tx.invoiceDetails.length > 35) tx.invoiceDetails.take(35) + "..." else tx.invoiceDetails.ifEmpty { "-" }
                    val amountStr = (if (isCredit) "+ " else "- ") + formatAmount(tx.amount)

                    canvas.drawText(dateStr, PAGE_WIDTH - MARGIN - 10f, currentY, rowTextPaint)
                    canvas.drawText(typeLabel, PAGE_WIDTH - MARGIN - 125f, currentY, if (isCredit) creditPaint else paymentPaint)
                    canvas.drawText(desc, PAGE_WIDTH - MARGIN - 220f, currentY, rowTextPaint)
                    canvas.drawText(amountStr, MARGIN + 80f, currentY, if (isCredit) creditPaint else paymentPaint)

                    currentY += 8f
                    canvas.drawLine(MARGIN, currentY, PAGE_WIDTH - MARGIN, currentY, linePaint)
                }
            }

            canvas.drawText(
                "تم الإنشاء بواسطة تطبيق دفتر البقالة الذكي - صفحة $pageNumber",
                PAGE_WIDTH / 2f,
                PAGE_HEIGHT - 20f,
                Paint(subHeaderPaint).apply { textAlign = Paint.Align.CENTER; textSize = 10f }
            )

            pdfDocument.finishPage(page)

            val pdfDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
            val safeName = supplierWithBalance.supplier.companyName.replace(Regex("[^\\p{L}\\p{N}_-]"), "_")
            val pdfFile = File(pdfDir, "كشف_حساب_مورد_${safeName}.pdf")
            FileOutputStream(pdfFile).use { out ->
                pdfDocument.writeTo(out)
            }
            pdfDocument.close()
            pdfFile
        }
    }

    /**
     * مشاركة ملف الـ PDF مباشرة عبر تطبيق واتساب (أو نافذة المشاركة القياسية في حال عدم تثبيته)
     */
    fun sharePdfViaWhatsApp(
        context: Context,
        pdfFile: File,
        partyName: String,
        remainingBalance: Double
    ) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )

        val message = "السلام عليكم ورحمة الله،\nمرفق لكم كشف الحساب الخاص بـ ($partyName).\nالرصيد المتبقي الحالي: ${formatAmount(remainingBalance)}"

        val whatsappIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, message)
            setPackage("com.whatsapp")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        try {
            context.startActivity(whatsappIntent)
        } catch (e: ActivityNotFoundException) {
            // تجربة واتساب للأعمال، وإذا لم يوجد نفتح نافذة المشاركة العامة للنظام
            val whatsappBusinessIntent = Intent(whatsappIntent).apply {
                setPackage("com.whatsapp.w4b")
            }
            try {
                context.startActivity(whatsappBusinessIntent)
            } catch (ex: ActivityNotFoundException) {
                val chooserIntent = Intent.createChooser(
                    Intent(Intent.ACTION_SEND).apply {
                        type = "application/pdf"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_TEXT, message)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    },
                    "مشاركة كشف الحساب عبر"
                )
                try {
                    context.startActivity(chooserIntent)
                } catch (err: Exception) {
                    Toast.makeText(context, "تعذر فتح نافذة المشاركة", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun formatAmount(amount: Double): String {
        return String.format(Locale.ENGLISH, "%.2f", amount)
    }
}
