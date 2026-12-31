package com.minifinance.tracker.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.minifinance.tracker.R
import com.minifinance.tracker.data.model.ExpenseCategory
import com.minifinance.tracker.data.model.LoanType
import com.minifinance.tracker.data.model.PaymentMode
import com.minifinance.tracker.data.model.QuickAddTab
import com.minifinance.tracker.ui.theme.MiniFinanceTheme
import com.minifinance.tracker.util.Formatters
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickAddBottomSheet(
    initialTab: QuickAddTab = QuickAddTab.EXPENSE,
    onDismiss: () -> Unit,
    onSaveExpense: (amount: Double, category: String, mode: PaymentMode, note: String) -> Unit,
    onSaveLoan: (
        type: LoanType,
        personName: String,
        amount: Double,
        mode: PaymentMode,
        dueDate: Long?,
        note: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        QuickAddForm(
            initialTab = initialTab,
            showHeader = true,
            onClose = null,
            onSaveExpense = { amount, category, mode, note ->
                onSaveExpense(amount, category, mode, note)
                onDismiss()
            },
            onSaveLoan = { type, personName, amount, mode, dueDate, note ->
                onSaveLoan(type, personName, amount, mode, dueDate, note)
                onDismiss()
            },
            modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun QuickAddForm(
    initialTab: QuickAddTab = QuickAddTab.EXPENSE,
    showHeader: Boolean = true,
    onClose: (() -> Unit)? = null,
    onSaveExpense: (amount: Double, category: String, mode: PaymentMode, note: String) -> Unit,
    onSaveLoan: (
        type: LoanType,
        personName: String,
        amount: Double,
        mode: PaymentMode,
        dueDate: Long?,
        note: String
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTabIndex by rememberSaveable { mutableStateOf(initialTab.ordinal) }
    val activeTab = QuickAddTab.entries[selectedTabIndex]

    var amountText by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf(ExpenseCategory.FOOD.label) }
    var selectedModeName by rememberSaveable { mutableStateOf(PaymentMode.UPI.name) }
    val selectedMode = PaymentMode.fromStored(selectedModeName)
    var personName by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var selectedDueDateMillis by rememberSaveable { mutableStateOf<Long?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.colorScheme.onSurface,
        unfocusedBorderColor = MiniFinanceTheme.colors.border,
        focusedContainerColor = MaterialTheme.colorScheme.background,
        unfocusedContainerColor = MaterialTheme.colorScheme.background
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (showHeader) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Quick Add",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (onClose != null) {
                    IconButton(onClick = onClose, modifier = Modifier.size(32.dp)) {
                        Icon(
                            painter = painterResource(R.drawable.ic_close),
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        SegmentedToggle(
            options = QuickAddTab.entries.map { it.label },
            selectedIndex = selectedTabIndex,
            onSelect = {
                selectedTabIndex = it
                errorMessage = null
            }
        )

        OutlinedTextField(
            value = amountText,
            onValueChange = { input ->
                val filtered = input.filter { it.isDigit() || it == '.' }
                if (filtered.count { it == '.' } <= 1) {
                    amountText = filtered
                    errorMessage = null
                }
            },
            label = { Text("Amount") },
            prefix = { Text("₹ ", fontWeight = FontWeight.SemiBold) },
            placeholder = { Text("0") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Decimal,
                imeAction = ImeAction.Next
            ),
            textStyle = MaterialTheme.typography.headlineMedium,
            shape = RoundedCornerShape(14.dp),
            colors = textFieldColors,
            modifier = Modifier.fillMaxWidth()
        )

        if (activeTab != QuickAddTab.EXPENSE) {
            OutlinedTextField(
                value = personName,
                onValueChange = {
                    personName = it
                    errorMessage = null
                },
                label = {
                    Text(if (activeTab == QuickAddTab.LENT) "Lent to (person)" else "Borrowed from (person)")
                },
                placeholder = { Text("Name") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                shape = RoundedCornerShape(14.dp),
                colors = textFieldColors,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (activeTab == QuickAddTab.EXPENSE) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExpenseCategory.allLabels.forEach { category ->
                        SelectablePill(
                            label = category,
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            leadingIconRes = ExpenseCategory.iconResForLabel(category)
                        )
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Payment mode",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaymentMode.entries.forEach { mode ->
                    SelectablePill(
                        label = mode.label,
                        selected = selectedMode == mode,
                        onClick = { selectedModeName = mode.name }
                    )
                }
            }
        }

        if (activeTab != QuickAddTab.EXPENSE) {
            val dueLabel = selectedDueDateMillis?.let {
                Formatters.formatFullDate(it)
            } ?: if (activeTab == QuickAddTab.LENT) {
                "Add promised return date"
            } else {
                "Add optional due date"
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDatePicker = true },
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, MiniFinanceTheme.colors.border)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_calendar),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = dueLabel,
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (selectedDueDateMillis != null) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    if (selectedDueDateMillis != null) {
                        Text(
                            text = "Clear",
                            style = MaterialTheme.typography.labelLarge,
                            color = MiniFinanceTheme.colors.coral,
                            modifier = Modifier.clickable { selectedDueDateMillis = null }
                        )
                    }
                }
            }
        }

        OutlinedTextField(
            value = note,
            onValueChange = { note = it },
            label = { Text("Note (optional)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
                imeAction = ImeAction.Done
            ),
            shape = RoundedCornerShape(14.dp),
            colors = textFieldColors,
            modifier = Modifier.fillMaxWidth()
        )

        if (errorMessage != null) {
            Text(
                text = errorMessage!!,
                style = MaterialTheme.typography.bodyMedium,
                color = MiniFinanceTheme.colors.coral
            )
        }

        val buttonColor = when (activeTab) {
            QuickAddTab.EXPENSE -> MaterialTheme.colorScheme.onBackground
            QuickAddTab.LENT -> MiniFinanceTheme.colors.emerald
            QuickAddTab.BORROWED -> MiniFinanceTheme.colors.coral
        }
        val buttonTextColor = when (activeTab) {
            QuickAddTab.EXPENSE -> MaterialTheme.colorScheme.background
            else -> MaterialTheme.colorScheme.onPrimary
        }

        Button(
            onClick = {
                val parsedAmount = amountText.toDoubleOrNull()
                if (parsedAmount == null || parsedAmount <= 0.0) {
                    errorMessage = "Enter a valid amount greater than zero."
                    return@Button
                }
                when (activeTab) {
                    QuickAddTab.EXPENSE -> {
                        onSaveExpense(parsedAmount, selectedCategory, selectedMode, note)
                    }
                    QuickAddTab.LENT -> {
                        if (personName.isBlank()) {
                            errorMessage = "Enter the person's name."
                            return@Button
                        }
                        onSaveLoan(
                            LoanType.LENT,
                            personName.trim(),
                            parsedAmount,
                            selectedMode,
                            selectedDueDateMillis,
                            note
                        )
                    }
                    QuickAddTab.BORROWED -> {
                        if (personName.isBlank()) {
                            errorMessage = "Enter the person's name."
                            return@Button
                        }
                        onSaveLoan(
                            LoanType.BORROWED,
                            personName.trim(),
                            parsedAmount,
                            selectedMode,
                            selectedDueDateMillis,
                            note
                        )
                    }
                }
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = buttonColor,
                contentColor = buttonTextColor
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text(
                text = when (activeTab) {
                    QuickAddTab.EXPENSE -> "Save Expense"
                    QuickAddTab.LENT -> "Save Lent"
                    QuickAddTab.BORROWED -> "Save Borrowed"
                },
                style = MaterialTheme.typography.titleMedium
            )
        }

        Spacer(modifier = Modifier.height(2.dp))
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDueDateMillis
                ?: LocalDate.now().plusDays(7).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val millis = datePickerState.selectedDateMillis
                    if (millis != null) {
                        val pickedDate = Instant.ofEpochMilli(millis)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()
                        selectedDueDateMillis = Formatters.endOfDayMillis(pickedDate)
                    }
                    showDatePicker = false
                }) {
                    Text("Done")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
fun SelectablePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIconRes: Int? = null
) {
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.background
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.onBackground
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        border = if (selected) null else BorderStroke(1.dp, MiniFinanceTheme.colors.border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (leadingIconRes != null) {
                Icon(
                    painter = painterResource(leadingIconRes),
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor
            )
        }
    }
}
