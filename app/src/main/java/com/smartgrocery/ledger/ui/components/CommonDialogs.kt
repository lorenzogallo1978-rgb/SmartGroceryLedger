package com.smartgrocery.ledger.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.smartgrocery.ledger.data.local.entity.CustomerEntity
import com.smartgrocery.ledger.data.local.entity.CustomerTransactionEntity
import com.smartgrocery.ledger.data.local.entity.SupplierEntity
import com.smartgrocery.ledger.data.local.entity.SupplierTransactionEntity
import com.smartgrocery.ledger.data.local.model.CustomerWithBalance
import com.smartgrocery.ledger.data.local.model.SupplierWithBalance
import com.smartgrocery.ledger.ui.theme.DebtRed
import com.smartgrocery.ledger.ui.theme.PaymentGreen

/**
 * نافذة إضافة أو تعديل بيانات زبون
 */
@Composable
fun AddEditCustomerDialog(
    initialCustomer: CustomerEntity? = null,
    onDismiss: () -> Unit,
    onConfirm: (name: String, phone: String, notes: String) -> Unit
) {
    var name by remember { mutableStateOf(initialCustomer?.name ?: "") }
    var phone by remember { mutableStateOf(initialCustomer?.phone ?: "") }
    var notes by remember { mutableStateOf(initialCustomer?.notes ?: "") }
    var nameError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = if (initialCustomer == null) "إضافة زبون جديد" else "تعديل بيانات الزبون")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = false
                    },
                    label = { Text("اسم الزبون *") },
                    isError = nameError,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الهاتف") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظات (العنوان / حد الدين)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isEmpty()) {
                        nameError = true
                    } else {
                        onConfirm(name, phone, notes)
                        onDismiss()
                    }
                }
            ) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

/**
 * نافذة إضافة أو تعديل بيانات مورد
 */
@Composable
fun AddEditSupplierDialog(
    initialSupplier: SupplierEntity? = null,
    onDismiss: () -> Unit,
    onConfirm: (companyName: String, agentName: String, phone: String) -> Unit
) {
    var companyName by remember { mutableStateOf(initialSupplier?.companyName ?: "") }
    var agentName by remember { mutableStateOf(initialSupplier?.agentName ?: "") }
    var phone by remember { mutableStateOf(initialSupplier?.phone ?: "") }
    var companyError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = if (initialSupplier == null) "إضافة مورد جديد" else "تعديل بيانات المورد")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = companyName,
                    onValueChange = {
                        companyName = it
                        companyError = false
                    },
                    label = { Text("اسم الشركة / المورد *") },
                    isError = companyError,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = agentName,
                    onValueChange = { agentName = it },
                    label = { Text("اسم المندوب / الوكيل") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الهاتف") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (companyName.trim().isEmpty()) {
                        companyError = true
                    } else {
                        onConfirm(companyName, agentName, phone)
                        onDismiss()
                    }
                }
            ) {
                Text("حفظ")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

/**
 * نافذة تسجيل معاملة مالية (دين / سداد) لزبون أو مورد محدد
 */
@Composable
fun AddTransactionDialog(
    title: String,
    amountLabel: String = "المبلغ *",
    descriptionLabel: String,
    isPositiveDebt: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, description: String) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var amountError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        amountError = false
                    },
                    label = { Text(amountLabel) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = amountError,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(descriptionLabel) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isPositiveDebt) DebtRed else PaymentGreen
                ),
                onClick = {
                    val parsed = amountText.replace(",", ".").toDoubleOrNull()
                    if (parsed == null || parsed <= 0.0) {
                        amountError = true
                    } else {
                        onConfirm(parsed, description)
                        onDismiss()
                    }
                }
            ) {
                Text("تأكيد التسجيل")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

/**
 * نافذة المعاملة السريعة من الشاشة الرئيسية (لوحة التحكم)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickTransactionDialog(
    customers: List<CustomerWithBalance>,
    suppliers: List<SupplierWithBalance>,
    onDismiss: () -> Unit,
    onConfirmCustomerTx: (customerId: Long, type: String, amount: Double, desc: String) -> Unit,
    onConfirmSupplierTx: (supplierId: Long, type: String, amount: Double, desc: String) -> Unit
) {
    var isCustomerMode by remember { mutableStateOf(true) }
    var isDebtOrCreditMode by remember { mutableStateOf(true) }

    var selectedCustomerId by remember {
        mutableLongStateOf(customers.firstOrNull()?.customer?.id ?: 0L)
    }
    var selectedSupplierId by remember {
        mutableLongStateOf(suppliers.firstOrNull()?.supplier?.id ?: 0L)
    }

    var dropdownExpanded by remember { mutableStateOf(false) }
    var amountText by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }

    val selectedCustomerName = customers.find { it.customer.id == selectedCustomerId }?.customer?.name ?: "اختر زبوناً"
    val selectedSupplierName = suppliers.find { it.supplier.id == selectedSupplierId }?.supplier?.companyName ?: "اختر مورداً"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة معاملة سريعة") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // اختيار القسم: زبون أم مورد
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = isCustomerMode,
                        onClick = { isCustomerMode = true },
                        label = { Text("حساب زبون") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !isCustomerMode,
                        onClick = { isCustomerMode = false },
                        label = { Text("حساب مورد") },
                        modifier = Modifier.weight(1f)
                    )
                }

                // اختيار نوع العملية
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = isDebtOrCreditMode,
                        onClick = { isDebtOrCreditMode = true },
                        label = {
                            Text(if (isCustomerMode) "تسجيل دين (عليه)" else "بضاعة بالآجل")
                        },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !isDebtOrCreditMode,
                        onClick = { isDebtOrCreditMode = false },
                        label = {
                            Text(if (isCustomerMode) "دفعة (سداد منه)" else "سداد للمورد")
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                // قائمة منسدلة لاختيار الزبون أو المورد
                ExposedDropdownMenuBox(
                    expanded = dropdownExpanded,
                    onExpandedChange = { dropdownExpanded = !dropdownExpanded }
                ) {
                    OutlinedTextField(
                        value = if (isCustomerMode) selectedCustomerName else selectedSupplierName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(if (isCustomerMode) "الزبون" else "المورد") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false }
                    ) {
                        if (isCustomerMode) {
                            customers.forEach { item ->
                                DropdownMenuItem(
                                    text = { Text(item.customer.name) },
                                    onClick = {
                                        selectedCustomerId = item.customer.id
                                        dropdownExpanded = false
                                    }
                                )
                            }
                        } else {
                            suppliers.forEach { item ->
                                DropdownMenuItem(
                                    text = { Text(item.supplier.companyName) },
                                    onClick = {
                                        selectedSupplierId = item.supplier.id
                                        dropdownExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorMessage = ""
                    },
                    label = { Text("المبلغ *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = {
                        Text(if (isCustomerMode) "الوصف / الأصناف المشتراة" else "رقم الفاتورة / البيان")
                    },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMessage.isNotEmpty()) {
                    Text(
                        text = errorMessage,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountText.replace(",", ".").toDoubleOrNull()
                    if (amount == null || amount <= 0.0) {
                        errorMessage = "يرجى إدخال مبلغ صحيح أكبر من الصفر"
                        return@Button
                    }
                    if (isCustomerMode) {
                        if (selectedCustomerId == 0L || customers.isEmpty()) {
                            errorMessage = "يرجى إضافة زبون أولاً"
                            return@Button
                        }
                        val type = if (isDebtOrCreditMode) {
                            CustomerTransactionEntity.TYPE_DEBT
                        } else {
                            CustomerTransactionEntity.TYPE_PAYMENT
                        }
                        onConfirmCustomerTx(selectedCustomerId, type, amount, description)
                        onDismiss()
                    } else {
                        if (selectedSupplierId == 0L || suppliers.isEmpty()) {
                            errorMessage = "يرجى إضافة مورد أولاً"
                            return@Button
                        }
                        val type = if (isDebtOrCreditMode) {
                            SupplierTransactionEntity.TYPE_CREDIT_PURCHASE
                        } else {
                            SupplierTransactionEntity.TYPE_PAYMENT
                        }
                        onConfirmSupplierTx(selectedSupplierId, type, amount, description)
                        onDismiss()
                    }
                }
            ) {
                Text("حفظ المعاملة")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

/**
 * نافذة تأكيد الحذف العامة
 */
@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            Button(
                colors = ButtonDefaults.buttonColors(containerColor = DebtRed),
                onClick = {
                    onConfirm()
                    onDismiss()
                }
            ) {
                Text("حذف نهائي")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("تراجع")
            }
        }
    )
}
```
