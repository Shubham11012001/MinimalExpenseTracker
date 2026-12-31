package com.minifinance.tracker.ui.summary

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.minifinance.tracker.R
import com.minifinance.tracker.data.export.MonthlyExcelExporter
import com.minifinance.tracker.data.model.ExpenseCategory
import com.minifinance.tracker.ui.components.MinimalCard
import com.minifinance.tracker.ui.components.StatusPill
import com.minifinance.tracker.ui.components.ThinProgressBar
import com.minifinance.tracker.ui.theme.MiniFinanceTheme
import com.minifinance.tracker.util.Formatters
import kotlin.math.roundToInt

@Composable
fun SummaryScreen(
    uiState: SummaryUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSaveBudget: (Double) -> Unit,
    onExportExcelUriSelected: (Uri) -> Unit,
    onClearExportMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showBudgetDialog by remember { mutableStateOf(false) }

    val excelExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(MonthlyExcelExporter.MIME_TYPE_XLSX)
    ) { uri ->
        if (uri != null) onExportExcelUriSelected(uri)
    }

    var hasNotifPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Summary",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onPreviousMonth, modifier = Modifier.size(36.dp)) {
                        Icon(
                            painter = painterResource(R.drawable.ic_chevron_left),
                            contentDescription = "Previous month",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = uiState.monthLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    IconButton(onClick = onNextMonth, modifier = Modifier.size(36.dp)) {
                        Icon(
                            painter = painterResource(R.drawable.ic_chevron_right),
                            contentDescription = "Next month",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Monthly Budget Card
        item {
            MinimalCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "MONTHLY BUDGET",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = uiState.budgetLimit?.let { Formatters.formatCurrency(it) } ?: "Not set",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    TextButton(onClick = { showBudgetDialog = true }) {
                        Text(
                            text = if (uiState.budgetLimit != null) "Edit" else "Set Budget",
                            color = MiniFinanceTheme.colors.emerald
                        )
                    }
                }

                uiState.budgetLimit?.let { limit ->
                    if (limit > 0.0) {
                        val ratio = (uiState.totalSpent / limit).toFloat()
                        val remaining = limit - uiState.totalSpent
                        val barColor = when {
                            ratio > 1f -> MiniFinanceTheme.colors.coral
                            ratio >= 0.8f -> MiniFinanceTheme.colors.amber
                            else -> MiniFinanceTheme.colors.emerald
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        ThinProgressBar(progress = ratio, color = barColor)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Spent ${Formatters.formatCurrency(uiState.totalSpent)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (remaining >= 0) {
                                    "${Formatters.formatCurrency(remaining)} remaining"
                                } else {
                                    "${Formatters.formatCurrency(-remaining)} over budget"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = barColor
                            )
                        }
                    }
                }
            }
        }

        // Core metrics 2x3 grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        label = "Total Spent",
                        value = Formatters.formatCurrency(uiState.totalSpent),
                        valueColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        label = "Avg Daily Spend",
                        value = Formatters.formatCurrency(uiState.avgDailySpend),
                        valueColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        label = "Total Lent",
                        value = Formatters.formatCurrency(uiState.totalLent),
                        valueColor = MiniFinanceTheme.colors.emerald,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        label = "Total Recovered",
                        value = Formatters.formatCurrency(uiState.totalRecovered),
                        valueColor = MiniFinanceTheme.colors.emerald,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        label = "Total Borrowed",
                        value = Formatters.formatCurrency(uiState.totalBorrowed),
                        valueColor = MiniFinanceTheme.colors.coral,
                        modifier = Modifier.weight(1f)
                    )
                    MetricCard(
                        label = "Total Repaid",
                        value = Formatters.formatCurrency(uiState.totalRepaid),
                        valueColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Breakdown by Category
        item {
            BreakdownCard(
                title = "By Category",
                items = uiState.categoryBreakdown,
                barColor = MaterialTheme.colorScheme.onBackground,
                emptyText = "No expenses recorded in ${uiState.monthLabel}."
            )
        }

        // Breakdown by Payment Mode
        item {
            BreakdownCard(
                title = "By Payment Mode",
                items = uiState.paymentModeBreakdown,
                barColor = MiniFinanceTheme.colors.emerald,
                emptyText = "No payment mode data for ${uiState.monthLabel}."
            )
        }

        // Export Monthly Excel (.xlsx)
        item {
            MinimalCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(16.dp)
            ) {
                Text(
                    text = "Monthly Excel Report",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Save ${uiState.monthLabel} as a 3-sheet .xlsx workbook (Expenses, Lent, Borrowed).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = {
                        onClearExportMessage()
                        excelExportLauncher.launch(
                            MonthlyExcelExporter.reportFileName(uiState.selectedMonth)
                        )
                    },
                    enabled = !uiState.isExportingExcel,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    if (uiState.isExportingExcel) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Generating Excel…", style = MaterialTheme.typography.titleMedium)
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.ic_download),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = "Export Monthly Excel (.xlsx)",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

                uiState.exportMessage?.let { message ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            painter = painterResource(
                                if (uiState.isExportError) R.drawable.ic_close else R.drawable.ic_check
                            ),
                            contentDescription = null,
                            tint = if (uiState.isExportError) {
                                MiniFinanceTheme.colors.coral
                            } else {
                                MiniFinanceTheme.colors.emerald
                            },
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (uiState.isExportError) {
                                MiniFinanceTheme.colors.coral
                            } else {
                                MiniFinanceTheme.colors.emerald
                            }
                        )
                    }
                }
            }
        }

        // Month-end Notification status
        item {
            MinimalCard(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_notification),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = "Month-end summary alert",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Local reminder on the last day of each month.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (hasNotifPermission) {
                        StatusPill(
                            text = "Active",
                            textColor = MiniFinanceTheme.colors.emerald,
                            backgroundColor = MiniFinanceTheme.colors.emeraldSoft
                        )
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        TextButton(
                            onClick = {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        ) {
                            Text("Enable", color = MiniFinanceTheme.colors.emerald)
                        }
                    }
                }
            }
        }
    }

    if (showBudgetDialog) {
        SetBudgetDialog(
            monthLabel = uiState.monthLabel,
            currentLimit = uiState.budgetLimit,
            onDismiss = { showBudgetDialog = false },
            onSave = { limit ->
                onSaveBudget(limit)
                showBudgetDialog = false
            }
        )
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    MinimalCard(
        modifier = modifier,
        contentPadding = PaddingValues(14.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFeatureSettings = "tnum"
            ),
            color = valueColor,
            maxLines = 1
        )
    }
}

@Composable
private fun BreakdownCard(
    title: String,
    items: List<BreakdownItem>,
    barColor: Color,
    emptyText: String
) {
    MinimalCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(16.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(12.dp))
        if (items.isEmpty()) {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items.forEach { entry ->
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val iconRes = ExpenseCategory.iconResForLabel(entry.label)
                                if (iconRes != null) {
                                    Icon(
                                        painter = painterResource(iconRes),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Text(
                                    text = entry.label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "${Formatters.formatCurrency(entry.amount)} · ${(entry.percentage * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        ThinProgressBar(
                            progress = entry.percentage,
                            color = barColor,
                            height = 6.dp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SetBudgetDialog(
    monthLabel: String,
    currentLimit: Double?,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    var text by remember {
        mutableStateOf(
            currentLimit?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            }.orEmpty()
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text("Budget for $monthLabel") },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { input ->
                    val filtered = input.filter { it.isDigit() || it == '.' }
                    if (filtered.count { it == '.' } <= 1) {
                        text = filtered
                    }
                },
                label = { Text("Monthly limit") },
                prefix = { Text("₹ ") },
                placeholder = { Text("e.g. 25000") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val value = text.toDoubleOrNull() ?: 0.0
                    onSave(value)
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
            Row {
                if (currentLimit != null) {
                    TextButton(onClick = { onSave(0.0) }) {
                        Text("Clear", color = MiniFinanceTheme.colors.coral)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}
