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
import com.smartgrocery.ledger.data.local.entity.CustomerTransactionEntity
import com.smartgrocery.ledger.ui.components.AddTransactionDialog
import com.smartgrocery.ledger.ui.components.ConfirmDeleteDialog
import com.smartgrocery.ledger.ui.theme.DebtRed
import com.smartgrocery.ledger.ui.theme.DebtRedLight
import com.smartgrocery.ledger.ui.theme.PaymentGreen
import com.smartgrocery.ledger.ui.theme.PaymentGreenLight
import com.smartgrocery.ledger.ui.viewmodel.LedgerViewModel
import com.smartgrocery.ledger.util.PdfExportHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDetailScreen(
    customerId: Long,
    viewModel: LedgerViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val customerWithBalance by remember(customerId) {
        viewModel.getCustomerWithBalance(customerId)
    }.collectAsState(initial = null)

    val transactions by remember(customerId) {
        viewModel.getCustomerTransactions(customerId)
    }.collectAsState(initial = emptyList())

    var showDebtDialog by remember { mutableStateOf(false) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var txToDelete by remember { mutableStateOf<CustomerTransactionEntity?>(null) }

    val dateFormatter = remember { SimpleDateFormat("yyyy/MM/dd hh:mm a", Locale.ENGLISH) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(customerWithBalance?.customer?.name ?: "تفاصيل الزبون") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع")
                    }
                }
            )
        }
    ) { innerPadding ->
        val details = customerWithBalance
        if (details == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text("جاري تحميل بيانات الزبون...")
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            // بطاقة ملخص الحساب والرصيد المتبقي
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "إجمالي الدين المتبقي على الزبون",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "${PdfExportHelper.formatAmount(details.remainingBalance)} ر.س",
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (details.remainingBalance > 0) DebtRed else PaymentGreen,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "إجمالي المشتريات الآجلة: ${PdfExportHelper.formatAmount(details.totalDebt)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "إجمالي المسدد: ${PdfExportHelper.formatAmount(details.totalPaid)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    if (details.customer.phone.isNotBlank() || details.customer.notes.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "هاتف: ${details.customer.phone.ifEmpty { "-" }} | ملاحظات: ${details.customer.notes.ifEmpty { "-" }}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // أزرار تسجيل دين أو دفعة سداد
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { showDebtDialog = true },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = DebtRed)
                ) {
                    Icon(Icons.Default.AddCircleOutline, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تسجيل دين (عليه)")
                }

                Button(
                    onClick = { showPaymentDialog = true },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = PaymentGreen)
                ) {
                    Icon(Icons.Default.RemoveCircleOutline, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تسجيل دفعة (سداد)")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // زر تصدير كشف الحساب PDF ومشاركته عبر واتساب
            OutlinedButton(
                onClick = { viewModel.exportAndShareCustomerPdf(context, details) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("تصدير كشف حساب PDF ومشاركته عبر واتساب")
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "سجل المعاملات (${transactions.size})",
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (transactions.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "لا توجد معاملات مسجلة لهذا الزبون بعد.",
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
                        val isDebt = tx.type == CustomerTransactionEntity.TYPE_DEBT
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isDebt) DebtRedLight else PaymentGreenLight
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
                                        text = if (isDebt) "تسجيل دين (أصناف بالآجل)" else "دفعة سداد مستلمة",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isDebt) DebtRed else PaymentGreen
                                    )
                                    Text(
                                        text = tx.description,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                    Text(
                                        text = dateFormatter.format(Date(tx.timestamp)),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = (if (isDebt) "+ " else "- ") + PdfExportHelper.formatAmount(tx.amount),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDebt) DebtRed else PaymentGreen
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

    if (showDebtDialog) {
        AddTransactionDialog(
            title = "تسجيل دين على الزبون",
            descriptionLabel = "الأصناف المشتراة / البيان",
            isPositiveDebt = true,
            onDismiss = { showDebtDialog = false },
            onConfirm = { amount, desc ->
                viewModel.addCustomerTransaction(
                    customerId = customerId,
                    type = CustomerTransactionEntity.TYPE_DEBT,
                    amount = amount,
                    description = desc
                )
            }
        )
    }

    if (showPaymentDialog) {
        AddTransactionDialog(
            title = "تسجيل دفعة سداد من الزبون",
            descriptionLabel = "ملاحظات الدفعة (اختياري)",
            isPositiveDebt = false,
            onDismiss = { showPaymentDialog = false },
            onConfirm = { amount, desc ->
                viewModel.addCustomerTransaction(
                    customerId = customerId,
                    type = CustomerTransactionEntity.TYPE_PAYMENT,
                    amount = amount,
                    description = desc
                )
            }
        )
    }

    txToDelete?.let { tx ->
        ConfirmDeleteDialog(
            title = "حذف المعاملة",
            message = "هل تريد حذف هذه المعاملة بقيمة (${PdfExportHelper.formatAmount(tx.amount)})؟ سيتم إعادة حساب الرصيد تلقائياً.",
            onDismiss = { txToDelete = null },
            onConfirm = { viewModel.deleteCustomerTransaction(tx) }
        )
    }
}
```
