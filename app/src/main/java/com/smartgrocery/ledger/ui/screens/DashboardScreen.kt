package com.smartgrocery.ledger.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.smartgrocery.ledger.data.local.entity.CustomerTransactionEntity
import com.smartgrocery.ledger.data.local.entity.SupplierTransactionEntity
import com.smartgrocery.ledger.data.local.model.RecentTransactionItem
import com.smartgrocery.ledger.ui.components.AddEditCustomerDialog
import com.smartgrocery.ledger.ui.components.AddEditSupplierDialog
import com.smartgrocery.ledger.ui.components.QuickTransactionDialog
import com.smartgrocery.ledger.ui.theme.DebtRed
import com.smartgrocery.ledger.ui.theme.DebtRedLight
import com.smartgrocery.ledger.ui.theme.PaymentGreen
import com.smartgrocery.ledger.ui.theme.PaymentGreenLight
import com.smartgrocery.ledger.ui.theme.SupplierOrange
import com.smartgrocery.ledger.ui.theme.SupplierOrangeLight
import com.smartgrocery.ledger.ui.viewmodel.LedgerViewModel
import com.smartgrocery.ledger.util.PdfExportHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    viewModel: LedgerViewModel,
    onNavigateToCustomerDetail: (Long) -> Unit,
    onNavigateToSupplierDetail: (Long) -> Unit
) {
    val totalCustomerDebt by viewModel.totalCustomerDebt.collectAsState()
    val totalSupplierDebt by viewModel.totalSupplierDebt.collectAsState()
    val recentTransactions by viewModel.recentTransactions.collectAsState()
    val allCustomers by viewModel.allCustomers.collectAsState()
    val allSuppliers by viewModel.allSuppliers.collectAsState()
    val settings by viewModel.backupSettings.collectAsState()

    var showAddCustomerDialog by remember { mutableStateOf(false) }
    var showAddSupplierDialog by remember { mutableStateOf(false) }
    var showQuickTransactionDialog by remember { mutableStateOf(false) }

    val dateFormatter = remember { SimpleDateFormat("yyyy/MM/dd hh:mm a", Locale.ENGLISH) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ترويسة الترحيب واسم المتجر
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Store,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = settings.storeName,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "ملخص الديون وحسابات الموردين الفوري",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // البطاقات الملخصة لإجمالي ديون الزبائن وإجمالي مستحقات الموردين
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SummaryBalanceCard(
                    modifier = Modifier.weight(1f),
                    title = "إجمالي ديون الزبائن",
                    subtitle = "مبالغ لي عند الزبائن",
                    amount = totalCustomerDebt,
                    containerColor = DebtRedLight,
                    contentColor = DebtRed,
                    icon = Icons.Default.AccountBalanceWallet
                )

                SummaryBalanceCard(
                    modifier = Modifier.weight(1f),
                    title = "مستحقات الموردين",
                    subtitle = "مبالغ عليّ للموردين",
                    amount = totalSupplierDebt,
                    containerColor = SupplierOrangeLight,
                    contentColor = SupplierOrange,
                    icon = Icons.Default.LocalShipping
                )
            }
        }

        // قسم الإجراءات السريعة (Quick Actions)
        item {
            Text(
                text = "إجراءات سريعة",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 4.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ElevatedButton(
                    onClick = { showAddCustomerDialog = true },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 12.dp, horizontal = 6.dp)
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("إضافة زبون", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                ElevatedButton(
                    onClick = { showAddSupplierDialog = true },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 12.dp, horizontal = 6.dp)
                ) {
                    Icon(Icons.Default.LocalShipping, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("إضافة مورد", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                ElevatedButton(
                    onClick = { showQuickTransactionDialog = true },
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 12.dp, horizontal = 6.dp)
                ) {
                    Icon(Icons.Default.AddCard, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("معاملة سريعة", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        // عنوان قائمة أحدث المعاملات
        item {
            Text(
                text = "أحدث المعاملات المسجلة",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        if (recentTransactions.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "لا توجد معاملات مسجلة بعد",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "ابدأ بإضافة زبون أو مورد وتسجيل الديون والدفعات لتظهر هنا فوراً.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(recentTransactions, key = { "${it.isCustomer}_${it.id}" }) { item ->
                RecentTransactionCard(
                    item = item,
                    formattedDate = dateFormatter.format(Date(item.timestamp)),
                    onClick = {
                        if (item.isCustomer) {
                            onNavigateToCustomerDetail(item.partyId)
                        } else {
                            onNavigateToSupplierDetail(item.partyId)
                        }
                    }
                )
            }
        }
    }

    if (showAddCustomerDialog) {
        AddEditCustomerDialog(
            onDismiss = { showAddCustomerDialog = false },
            onConfirm = { name, phone, notes ->
                viewModel.addOrUpdateCustomer(name = name, phone = phone, notes = notes)
            }
        )
    }

    if (showAddSupplierDialog) {
        AddEditSupplierDialog(
            onDismiss = { showAddSupplierDialog = false },
            onConfirm = { company, agent, phone ->
                viewModel.addOrUpdateSupplier(companyName = company, agentName = agent, phone = phone)
            }
        )
    }

    if (showQuickTransactionDialog) {
        QuickTransactionDialog(
            customers = allCustomers,
            suppliers = allSuppliers,
            onDismiss = { showQuickTransactionDialog = false },
            onConfirmCustomerTx = { customerId, type, amount, desc ->
                viewModel.addCustomerTransaction(customerId, type, amount, desc)
            },
            onConfirmSupplierTx = { supplierId, type, amount, desc ->
                viewModel.addSupplierTransaction(supplierId, type, amount, desc)
            }
        )
    }
}

@Composable
private fun SummaryBalanceCard(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    amount: Double,
    containerColor: Color,
    contentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "${PdfExportHelper.formatAmount(amount)} ر.س",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = contentColor
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = contentColor.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
private fun RecentTransactionCard(
    item: RecentTransactionItem,
    formattedDate: String,
    onClick: () -> Unit
) {
    val isDebtOrCredit = item.transactionType == CustomerTransactionEntity.TYPE_DEBT ||
        item.transactionType == SupplierTransactionEntity.TYPE_CREDIT_PURCHASE

    val badgeColor = if (isDebtOrCredit) DebtRedLight else PaymentGreenLight
    val textColor = if (isDebtOrCredit) DebtRed else PaymentGreen

    val typeText = when {
        item.isCustomer && isDebtOrCredit -> "دين على زبون"
        item.isCustomer && !isDebtOrCredit -> "سداد من زبون"
        !item.isCustomer && isDebtOrCredit -> "بضاعة آجلة من مورد"
        else -> "دفعة سداد لمورد"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(badgeColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isDebtOrCredit) Icons.Default.ArrowUpward else Icons.Default.ArrowDownward,
                    contentDescription = null,
                    tint = textColor
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.partyName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "$typeText • ${item.description}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = (if (isDebtOrCredit) "+ " else "- ") + PdfExportHelper.formatAmount(item.amount),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = textColor
            )
        }
    }
}
```
