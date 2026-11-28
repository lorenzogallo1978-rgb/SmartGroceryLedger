package com.smartgrocery.ledger.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smartgrocery.ledger.data.local.entity.SupplierTransactionEntity
import com.smartgrocery.ledger.ui.components.AddTransactionDialog
import com.smartgrocery.ledger.ui.components.ConfirmDeleteDialog
import com.smartgrocery.ledger.ui.theme.PaymentGreen
import com.smartgrocery.ledger.ui.theme.PaymentGreenLight
import com.smartgrocery.ledger.ui.theme.SupplierOrange
import com.smartgrocery.ledger.ui.theme.SupplierOrangeLight
import com.smartgrocery.ledger.ui.viewmodel.LedgerViewModel
import com.smartgrocery.ledger.util.PdfExportHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupplierDetailScreen(
    supplierId: Long,
    viewModel: LedgerViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val supplierWithBalance by remember(supplierId) {
        viewModel.getSupplierWithBalance(supplierId)
    }.collectAsState(initial = null)

    val transactions by remember(supplierId) {
        viewModel.getSupplierTransactions(supplierId)
    }.collectAsState(initial = emptyList())

    var showCreditPurchaseDialog by remember { mutableStateOf(false) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var txToDelete by remember { mutableStateOf<SupplierTransactionEntity?>(null) }

    val dateFormatter = remember { SimpleDateFormat("yyyy/MM/dd hh:mm a", Locale.ENGLISH) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(supplierWithBalance?.supplier?.companyName ?: "تفاصيل المورد") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { innerPadding ->
        val details = supplierWithBalance
        if (details == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("جاري تحميل بيانات المورد...")
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "إجمالي المستحق للمورد",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "${PdfExportHelper.formatAmount(details.remainingBalance)} ر.س",
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (details.remainingBalance > 0) SupplierOrange else PaymentGreen,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "إجمالي البضاعة الآجلة: ${PdfExportHelper.formatAmount(details.totalCredit)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "إجمالي المدفوع: ${PdfExportHelper.formatAmount(details.totalPaid)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "المندوب: ${details.supplier.agentName.ifEmpty { "-" }} | هاتف: ${details.supplier.phone.ifEmpty { "-" }}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { showCreditPurchaseDialog = true },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = SupplierOrange)
                ) {
                    Icon(Icons.Default.AddCircleOutline, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("بضاعة بالآجل")
                }

                Button(
                    onClick = { showPaymentDialog = true },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PaymentGreen)
                ) {
                    Icon(Icons.Default.RemoveCircleOutline, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("سداد للمورد")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = { viewModel.exportAndShareSupplierPdf(context, details) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("تصدير كشف حساب PDF ومشاركته عبر واتساب")
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "سجل الفواتير والدفعات (${transactions.size})",
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (transactions.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "لا توجد معاملات مسجلة لهذا المورد بعد.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(transactions, key = { it.id }) { tx ->
                        val isCredit = tx.type == SupplierTransactionEntity.TYPE_CREDIT_PURCHASE
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isCredit) SupplierOrangeLight else PaymentGreenLight
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isCredit) "فاتورة بضاعة بالآجل" else "دفعة سداد للمورد",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isCredit) SupplierOrange else PaymentGreen
                                    )
                                    Text(
                                        text = tx.invoiceDetails,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                    Text(
                                        text = dateFormatter.format(Date(tx.timestamp)),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = (if (isCredit) "+ " else "- ") + PdfExportHelper.formatAmount(tx.amount),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCredit) SupplierOrange else PaymentGreen
                                )
                                IconButton(onClick = { txToDelete = tx }) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "حذف المعاملة",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreditPurchaseDialog) {
        AddTransactionDialog(
            title = "تسجيل بضاعة بالآجل من المورد",
            descriptionLabel = "رقم الفاتورة / تفاصيل البضاعة",
            isPositiveDebt = true,
            onDismiss = { showCreditPurchaseDialog = false },
            onConfirm = { amount, details ->
                viewModel.addSupplierTransaction(
                    supplierId = supplierId,
                    type = SupplierTransactionEntity.TYPE_CREDIT_PURCHASE,
                    amount = amount,
                    invoiceDetails = details
                )
            }
        )
    }

    if (showPaymentDialog) {
        AddTransactionDialog(
            title = "تسجيل دفعة سداد للمورد",
            descriptionLabel = "رقم سند القبض / ملاحظات",
            isPositiveDebt = false,
            onDismiss = { showPaymentDialog = false },
            onConfirm = { amount, details ->
                viewModel.addSupplierTransaction(
                    supplierId = supplierId,
                    type = SupplierTransactionEntity.TYPE_PAYMENT,
                    amount = amount,
                    invoiceDetails = details
                )
            }
        )
    }

    txToDelete?.let { tx ->
        ConfirmDeleteDialog(
            title = "حذف المعاملة",
            message = "هل تريد حذف هذه المعاملة بقيمة (${PdfExportHelper.formatAmount(tx.amount)})؟",
            onDismiss = { txToDelete = null },
            onConfirm = { viewModel.deleteSupplierTransaction(tx) }
        )
    }
}
```
