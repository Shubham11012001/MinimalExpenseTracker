package com.minifinance.tracker.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.minifinance.tracker.R
import com.minifinance.tracker.data.local.ExpenseEntity
import com.minifinance.tracker.data.model.ExpenseCategory
import com.minifinance.tracker.data.model.LoanType
import com.minifinance.tracker.ui.components.EmptyStateCard
import com.minifinance.tracker.ui.components.MinimalCard
import com.minifinance.tracker.ui.components.PaymentModeBadge
import com.minifinance.tracker.ui.components.ThinProgressBar
import com.minifinance.tracker.ui.theme.MiniFinanceTheme
import com.minifinance.tracker.util.Formatters

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    onOpenReminders: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenLent: () -> Unit,
    onOpenBorrowed: () -> Unit,
    onOpenSummary: () -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var expenseToDelete by remember { mutableStateOf<ExpenseEntity?>(null) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "MiniFinance",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${uiState.currentMonthLabel} · Offline ledger",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onOpenReminders) {
                        Icon(
                            painter = painterResource(R.drawable.ic_notification),
                            contentDescription = "Reminders",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    IconButton(onClick = onOpenBackup) {
                        Icon(
                            painter = painterResource(R.drawable.ic_settings),
                            contentDescription = "Backup & Settings",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        // Today's Spend + Monthly Budget card
        item {
            MinimalCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(18.dp),
                onClick = onOpenSummary
            ) {
                Text(
                    text = "TODAY'S SPEND",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                fontSize = MaterialTheme.typography.displaySmall.fontSize,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        ) {
                            append(Formatters.formatCurrency(uiState.todaySpend))
                        }
                        withStyle(
                            SpanStyle(
                                fontSize = MaterialTheme.typography.bodyLarge.fontSize,
                                fontWeight = FontWeight.Normal,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        ) {
                            append(" today")
                        }
                    },
                    style = MaterialTheme.typography.displaySmall
                )

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MiniFinanceTheme.colors.border, thickness = 1.dp)
                Spacer(modifier = Modifier.height(12.dp))

                val budget = uiState.monthBudget
                if (budget != null && budget > 0.0) {
                    val ratio = (uiState.monthSpend / budget).toFloat()
                    val remaining = budget - uiState.monthSpend
                    val barColor = when {
                        ratio > 1f -> MiniFinanceTheme.colors.coral
                        ratio >= 0.8f -> MiniFinanceTheme.colors.amber
                        else -> MiniFinanceTheme.colors.emerald
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${Formatters.formatCurrency(uiState.monthSpend)} / ${Formatters.formatCurrency(budget)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (remaining >= 0) {
                                "${Formatters.formatCurrency(remaining)} left"
                            } else {
                                "${Formatters.formatCurrency(-remaining)} over"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = barColor
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    ThinProgressBar(progress = ratio, color = barColor)
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "This month: ${Formatters.formatCurrency(uiState.monthSpend)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Set budget →",
                            style = MaterialTheme.typography.labelLarge,
                            color = MiniFinanceTheme.colors.emerald
                        )
                    }
                }
            }
        }

        // Lent / Borrowed compact summary cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MinimalCard(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(14.dp),
                    onClick = onOpenLent
                ) {
                    Text(
                        text = "You'll Get Back",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = Formatters.formatCurrency(uiState.totalLentOutstanding),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (uiState.totalLentOutstanding > 0.0) {
                            MiniFinanceTheme.colors.emerald
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (uiState.lentCount == 1) "1 person" else "${uiState.lentCount} people",
                        style = MaterialTheme.typography.labelMedium,
                        color = MiniFinanceTheme.colors.textTertiary
                    )
                }

                MinimalCard(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(14.dp),
                    onClick = onOpenBorrowed
                ) {
                    Text(
                        text = "You Owe",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = Formatters.formatCurrency(uiState.totalBorrowedOutstanding),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = if (uiState.totalBorrowedOutstanding > 0.0) {
                            MiniFinanceTheme.colors.coral
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (uiState.borrowedCount == 1) "1 person" else "${uiState.borrowedCount} people",
                        style = MaterialTheme.typography.labelMedium,
                        color = MiniFinanceTheme.colors.textTertiary
                    )
                }
            }
        }

        // Section label
        item {
            Text(
                text = "Recent Activity",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 6.dp, start = 2.dp)
            )
        }

        if (uiState.dayGroups.isEmpty() && !uiState.isLoading) {
            item {
                EmptyStateCard(
                    title = "No entries yet",
                    subtitle = "Tap + to log your first expense, lent amount, or borrowed amount."
                )
            }
        } else {
            uiState.dayGroups.forEach { group ->
                item(key = "header_${group.date}") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = group.headerLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (group.dailySpendSubtotal > 0.0) {
                            Text(
                                text = "Spent ${Formatters.formatCurrency(group.dailySpendSubtotal)}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MiniFinanceTheme.colors.textTertiary
                            )
                        }
                    }
                }

                item(key = "card_${group.date}") {
                    MinimalCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        group.items.forEachIndexed { index, item ->
                            ActivityRow(
                                item = item,
                                onDeleteExpense = { expenseToDelete = it }
                            )
                            if (index < group.items.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = MiniFinanceTheme.colors.border,
                                    thickness = 0.75.dp
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    expenseToDelete?.let { expense ->
        AlertDialog(
            onDismissRequest = { expenseToDelete = null },
            title = { Text("Delete expense?") },
            text = {
                Text(
                    "Remove ${Formatters.formatCurrency(expense.amount)} for ${expense.category}?"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteExpense(expense)
                    expenseToDelete = null
                }) {
                    Text("Delete", color = MiniFinanceTheme.colors.coral)
                }
            },
            dismissButton = {
                TextButton(onClick = { expenseToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ActivityRow(
    item: ActivityItem,
    onDeleteExpense: (ExpenseEntity) -> Unit
) {
    val title: String
    val subtitle: String
    val amountText: String
    val amountColor = when (item) {
        is ActivityItem.Expense -> MaterialTheme.colorScheme.onSurface
        is ActivityItem.Loan -> if (item.entity.type == LoanType.LENT) {
            MiniFinanceTheme.colors.emerald
        } else {
            MiniFinanceTheme.colors.coral
        }
        is ActivityItem.Repayment -> if (item.loanType == LoanType.LENT) {
            MiniFinanceTheme.colors.emerald
        } else {
            MaterialTheme.colorScheme.onSurface
        }
    }

    when (item) {
        is ActivityItem.Expense -> {
            title = item.entity.category
            val notePart = if (item.entity.note.isNotBlank()) " · ${item.entity.note}" else ""
            subtitle = "${Formatters.formatTime(item.timestamp)}$notePart"
            amountText = "-${Formatters.formatCurrency(item.entity.amount)}"
        }
        is ActivityItem.Loan -> {
            val prefix = if (item.entity.type == LoanType.LENT) "Lent to" else "Borrowed from"
            title = "$prefix ${item.entity.personName}"
            val notePart = if (item.entity.note.isNotBlank()) " · ${item.entity.note}" else ""
            subtitle = "${Formatters.formatTime(item.timestamp)}$notePart"
            amountText = if (item.entity.type == LoanType.LENT) {
                Formatters.formatCurrency(item.entity.amount)
            } else {
                "+${Formatters.formatCurrency(item.entity.amount)}"
            }
        }
        is ActivityItem.Repayment -> {
            title = if (item.loanType == LoanType.LENT) {
                "Received from ${item.personName}"
            } else {
                "Repaid to ${item.personName}"
            }
            subtitle = Formatters.formatTime(item.timestamp)
            amountText = if (item.loanType == LoanType.LENT) {
                "+${Formatters.formatCurrency(item.amountPaid)}"
            } else {
                "-${Formatters.formatCurrency(item.amountPaid)}"
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (item is ActivityItem.Expense) {
                    Modifier.clickable { onDeleteExpense(item.entity) }
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val categoryIconRes = if (item is ActivityItem.Expense) {
                ExpenseCategory.iconResForLabel(item.entity.category)
            } else {
                null
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (categoryIconRes != null) {
                    Icon(
                        painter = painterResource(categoryIconRes),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PaymentModeBadge(mode = item.paymentMode)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Text(
            text = amountText,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = amountColor,
            maxLines = 1
        )
    }
}
