package com.minifinance.tracker.ui.people

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.minifinance.tracker.R
import com.minifinance.tracker.data.local.LoanEntity
import com.minifinance.tracker.data.local.LoanWithRepayments
import com.minifinance.tracker.data.model.LoanType
import com.minifinance.tracker.data.model.PaymentMode
import com.minifinance.tracker.ui.components.EmptyStateCard
import com.minifinance.tracker.ui.components.MinimalCard
import com.minifinance.tracker.ui.components.PaymentModeBadge
import com.minifinance.tracker.ui.components.SegmentedToggle
import com.minifinance.tracker.ui.components.SelectablePill
import com.minifinance.tracker.ui.components.StatusPill
import com.minifinance.tracker.ui.components.ThinProgressBar
import com.minifinance.tracker.ui.theme.MiniFinanceTheme
import com.minifinance.tracker.util.Formatters

@Composable
fun PeopleScreen(
    uiState: PeopleUiState,
    onSelectFilter: (PeopleFilter) -> Unit,
    onRecordRepayment: (loanId: Long, amountPaid: Double, paymentMode: PaymentMode) -> Unit,
    onDeleteLoan: (LoanEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var repaymentTarget by remember { mutableStateOf<LoanEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<LoanEntity?>(null) }
    var expandedLoanIds by rememberSaveable { mutableStateOf(setOf<Long>()) }

    val totalLabel = when (uiState.selectedFilter) {
        PeopleFilter.LENT -> "Total to receive: ${Formatters.formatCurrency(uiState.lentOutstanding)}"
        PeopleFilter.BORROWED -> "Total to repay: ${Formatters.formatCurrency(uiState.borrowedOutstanding)}"
        PeopleFilter.SETTLED -> "${uiState.settledCount} settled records"
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = 104.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "People & IOUs",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = totalLabel,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = when (uiState.selectedFilter) {
                        PeopleFilter.LENT -> MiniFinanceTheme.colors.emerald
                        PeopleFilter.BORROWED -> MiniFinanceTheme.colors.coral
                        PeopleFilter.SETTLED -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }

        item {
            SegmentedToggle(
                options = listOf(
                    "Owe Me (${uiState.lentCount})",
                    "I Owe (${uiState.borrowedCount})",
                    "Settled (${uiState.settledCount})"
                ),
                selectedIndex = uiState.selectedFilter.ordinal,
                onSelect = { onSelectFilter(PeopleFilter.entries[it]) }
            )
        }

        if (uiState.items.isEmpty() && !uiState.isLoading) {
            item {
                val (title, subtitle) = when (uiState.selectedFilter) {
                    PeopleFilter.LENT -> "Nothing lent out" to "When you lend money to someone, tap + and choose Lent."
                    PeopleFilter.BORROWED -> "You're debt free" to "Borrowed amounts will appear here until settled."
                    PeopleFilter.SETTLED -> "No settled IOUs yet" to "Fully repaid loans move here automatically."
                }
                EmptyStateCard(title = title, subtitle = subtitle)
            }
        } else {
            items(uiState.items, key = { it.loan.id }) { entry ->
                val isExpanded = entry.loan.id in expandedLoanIds
                LoanCard(
                    entry = entry,
                    isExpanded = isExpanded,
                    onToggleExpand = {
                        expandedLoanIds = if (isExpanded) {
                            expandedLoanIds - entry.loan.id
                        } else {
                            expandedLoanIds + entry.loan.id
                        }
                    },
                    onRecordRepayment = { repaymentTarget = entry.loan },
                    onDelete = { deleteTarget = entry.loan }
                )
            }
        }
    }

    repaymentTarget?.let { loan ->
        RecordRepaymentDialog(
            loan = loan,
            onDismiss = { repaymentTarget = null },
            onSave = { amount, mode ->
                onRecordRepayment(loan.id, amount, mode)
                repaymentTarget = null
            }
        )
    }

    deleteTarget?.let { loan ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete record?") },
            text = {
                Text(
                    "Remove ${loan.personName}'s ${Formatters.formatCurrency(loan.amount)} ${loan.type.label.lowercase()} entry and its repayment history?"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteLoan(loan)
                    deleteTarget = null
                }) {
                    Text("Delete", color = MiniFinanceTheme.colors.coral)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun LoanCard(
    entry: LoanWithRepayments,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onRecordRepayment: () -> Unit,
    onDelete: () -> Unit
) {
    val loan = entry.loan
    val isOverdue = Formatters.isOverdue(loan.promisedReturnDate, loan.isSettled)
    val accentColor = when {
        loan.isSettled -> MiniFinanceTheme.colors.emerald
        isOverdue -> MiniFinanceTheme.colors.coral
        loan.type == LoanType.LENT -> MiniFinanceTheme.colors.emerald
        else -> MiniFinanceTheme.colors.coral
    }

    MinimalCard(
        modifier = Modifier.fillMaxWidth(),
        borderColor = if (isOverdue) {
            MiniFinanceTheme.colors.coral.copy(alpha = 0.45f)
        } else {
            MiniFinanceTheme.colors.border
        },
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = loan.personName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isOverdue) {
                        StatusPill(
                            text = "Overdue",
                            textColor = MiniFinanceTheme.colors.coral,
                            backgroundColor = MiniFinanceTheme.colors.coralSoft
                        )
                    } else if (loan.isSettled) {
                        StatusPill(
                            text = "Settled",
                            textColor = MiniFinanceTheme.colors.emerald,
                            backgroundColor = MiniFinanceTheme.colors.emeraldSoft
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PaymentModeBadge(mode = loan.paymentMode)
                    if (loan.isSettled) {
                        StatusPill(
                            text = loan.type.label,
                            textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            backgroundColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = if (loan.isSettled) {
                        Formatters.formatCurrency(loan.amount)
                    } else {
                        Formatters.formatCurrency(loan.remainingAmount)
                    },
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = accentColor
                )
                Text(
                    text = if (loan.isSettled) {
                        "paid in full"
                    } else {
                        "of ${Formatters.formatCurrency(loan.amount)}"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = MiniFinanceTheme.colors.textTertiary
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Date metadata
        Text(
            text = "Recorded ${Formatters.formatFullDateTime(loan.createdTimestamp)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        loan.promisedReturnDate?.let { due ->
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (loan.isSettled && loan.settledDate != null) {
                    "Settled ${Formatters.formatFullDate(loan.settledDate)}"
                } else {
                    "Due ${Formatters.formatFullDate(due)}"
                },
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (isOverdue) FontWeight.Medium else FontWeight.Normal
                ),
                color = if (isOverdue) MiniFinanceTheme.colors.coral else MaterialTheme.colorScheme.onSurfaceVariant
            )
        } ?: run {
            if (loan.isSettled && loan.settledDate != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Settled ${Formatters.formatFullDate(loan.settledDate)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (loan.note.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = loan.note,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        if (!loan.isSettled && loan.paidBackAmount > 0.0) {
            Spacer(modifier = Modifier.height(10.dp))
            ThinProgressBar(
                progress = (loan.paidBackAmount / loan.amount).toFloat(),
                color = accentColor,
                height = 5.dp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${Formatters.formatCurrency(loan.paidBackAmount)} repaid so far",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!loan.isSettled) {
                    OutlinedButton(
                        onClick = onRecordRepayment,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(
                            text = "Record Repayment",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                if (entry.repayments.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .clickable(onClick = onToggleExpand)
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "History (${entry.repayments.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Icon(
                            painter = painterResource(
                                if (isExpanded) R.drawable.ic_expand_less else R.drawable.ic_expand_more
                            ),
                            contentDescription = "Toggle history",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_delete),
                    contentDescription = "Delete loan",
                    tint = MiniFinanceTheme.colors.textTertiary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        AnimatedVisibility(visible = isExpanded && entry.repayments.isNotEmpty()) {
            Column(modifier = Modifier.padding(top = 10.dp)) {
                HorizontalDivider(color = MiniFinanceTheme.colors.border, thickness = 1.dp)
                entry.repayments.forEachIndexed { index, repayment ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = Formatters.formatCurrency(repayment.amountPaid),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                PaymentModeBadge(mode = repayment.paymentMode)
                            }
                            Text(
                                text = Formatters.formatFullDateTime(repayment.timestamp),
                                style = MaterialTheme.typography.labelMedium,
                                color = MiniFinanceTheme.colors.textTertiary
                            )
                        }
                    }
                    if (index < entry.repayments.lastIndex) {
                        HorizontalDivider(
                            color = MiniFinanceTheme.colors.border.copy(alpha = 0.6f),
                            thickness = 0.5.dp
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecordRepaymentDialog(
    loan: LoanEntity,
    onDismiss: () -> Unit,
    onSave: (amountPaid: Double, paymentMode: PaymentMode) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf(loan.paymentMode) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Record Repayment", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "${loan.personName} · ${Formatters.formatCurrency(loan.remainingAmount)} remaining",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        val filtered = input.filter { it.isDigit() || it == '.' }
                        if (filtered.count { it == '.' } <= 1) {
                            amountText = filtered
                            error = null
                        }
                    },
                    label = { Text("Amount paid") },
                    prefix = { Text("₹ ") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                SelectablePill(
                    label = "Full amount (${Formatters.formatCurrency(loan.remainingAmount)})",
                    selected = amountText.toDoubleOrNull()?.let {
                        kotlin.math.abs(it - loan.remainingAmount) < 0.01
                    } == true,
                    onClick = {
                        val rem = loan.remainingAmount
                        amountText = if (rem % 1.0 == 0.0) rem.toLong().toString() else String.format(java.util.Locale.US, "%.2f", rem)
                        error = null
                    }
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Payment mode",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PaymentMode.entries.forEach { mode ->
                            SelectablePill(
                                label = mode.shortLabel,
                                selected = selectedMode == mode,
                                onClick = { selectedMode = mode }
                            )
                        }
                    }
                }

                if (error != null) {
                    Text(
                        text = error!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MiniFinanceTheme.colors.coral
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = amountText.toDoubleOrNull()
                    if (value == null || value <= 0.0) {
                        error = "Enter a valid amount."
                    } else {
                        onSave(value, selectedMode)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MiniFinanceTheme.colors.emerald,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
