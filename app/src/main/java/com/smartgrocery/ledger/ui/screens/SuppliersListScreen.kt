package com.smartgrocery.ledger.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smartgrocery.ledger.data.local.entity.SupplierEntity
import com.smartgrocery.ledger.data.local.model.SupplierWithBalance
import com.smartgrocery.ledger.ui.components.AddEditSupplierDialog
import com.smartgrocery.ledger.ui.components.ConfirmDeleteDialog
import com.smartgrocery.ledger.ui.theme.DebtRed
import com.smartgrocery.ledger.ui.theme.PaymentGreen
import com.smartgrocery.ledger.ui.theme.SupplierOrange
import com.smartgrocery.ledger.ui.viewmodel.LedgerViewModel
import com.smartgrocery.ledger.util.PdfExportHelper

@Composable
fun SuppliersListScreen(
    viewModel: LedgerViewModel,
    onSupplierClick: (Long) -> Unit
) {
    val suppliers by viewModel.filteredSuppliers.collectAsState()
    val searchQuery by viewModel.supplierSearchQuery.collectAsState()

    var showAddDialog by remember { mutableStateOf(false) }
    var supplierToEdit by remember { mutableStateOf<SupplierEntity?>(null) }
    var supplierToDelete by remember { mutableStateOf<SupplierEntity?>(null) }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddDialog = true },
                icon = { Icon(Icons.Default.LocalShipping, contentDescription = null) },
                text = { Text("إضافة مورد") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.updateSupplierSearchQuery(it) },
                label = { Text("ابحث عن مورد بالشركة أو اسم الوكيل أو الهاتف...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.updateSupplierSearchQuery("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "مسح")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (suppliers.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (searchQuery.isEmpty()) "لا يوجد موردون مسجلون حالياً. اضغط على (إضافة مورد) للبدء."
                        else "لا توجد نتائج مطابقة لبحثك.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 84.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(suppliers, key = { it.supplier.id }) { item ->
                        SupplierItemCard(
                            item = item,
                            onClick = { onSupplierClick(item.supplier.id) },
                            onEdit = { supplierToEdit = item.supplier },
                            onDelete = { supplierToDelete = item.supplier }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddEditSupplierDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { company, agent, phone ->
                viewModel.addOrUpdateSupplier(companyName = company, agentName = agent, phone = phone)
            }
        )
    }

    supplierToEdit?.let { sup ->
        AddEditSupplierDialog(
            initialSupplier = sup,
            onDismiss = { supplierToEdit = null },
            onConfirm = { company, agent, phone ->
                viewModel.addOrUpdateSupplier(id = sup.id, companyName = company, agentName = agent, phone = phone)
            }
        )
    }

    supplierToDelete?.let { sup ->
        ConfirmDeleteDialog(
            title = "حذف المورد",
            message = "هل أنت متأكد من حذف المورد (${sup.companyName}) وجميع فواتيره ودفعاته؟",
            onDismiss = { supplierToDelete = null },
            onConfirm = { viewModel.deleteSupplier(sup) }
        )
    }
}

@Composable
private fun SupplierItemCard(
    item: SupplierWithBalance,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val balance = item.remainingBalance
    val balanceColor = if (balance > 0.0) SupplierOrange else PaymentGreen

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.supplier.companyName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (item.supplier.agentName.isNotBlank()) {
                    Text(
                        text = "المندوب: ${item.supplier.agentName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (item.supplier.phone.isNotBlank()) {
                    Text(
                        text = "هاتف: ${item.supplier.phone}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "المستحق للمورد",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${PdfExportHelper.formatAmount(balance)} ر.س",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = balanceColor
                )
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "تعديل",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "حذف",
                            tint = DebtRed
                        )
                    }
                }
            }
        }
    }
}
```
