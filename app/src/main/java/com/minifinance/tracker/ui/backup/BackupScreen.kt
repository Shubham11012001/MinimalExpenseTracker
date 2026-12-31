package com.minifinance.tracker.ui.backup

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.minifinance.tracker.R
import com.minifinance.tracker.data.backup.RestoreMode
import com.minifinance.tracker.ui.components.MinimalCard
import com.minifinance.tracker.ui.theme.MiniFinanceTheme
import com.minifinance.tracker.util.Formatters

@Composable
fun BackupScreen(
    uiState: BackupUiState,
    onBack: () -> Unit,
    onExportUriSelected: (android.net.Uri) -> Unit,
    onImportUriSelected: (android.net.Uri) -> Unit,
    onConfirmRestore: (RestoreMode) -> Unit,
    onDismissPreview: () -> Unit,
    onClearStatus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) onExportUriSelected(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportUriSelected(uri)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                text = "Backup & Restore",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // Last backup reminder
        MinimalCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(16.dp)
        ) {
            Text(
                text = "LAST BACKUP",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (uiState.lastBackupTimestamp > 0L) {
                    Formatters.formatFullDateTime(uiState.lastBackupTimestamp)
                } else {
                    "No backup saved yet"
                },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (uiState.lastBackupTimestamp > 0L) {
                    MiniFinanceTheme.colors.emerald
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Exports all expenses, loans, repayments, and monthly budgets as a readable JSON file via Android's system file picker.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Export / Restore actions
        MinimalCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(16.dp)
        ) {
            Text(
                text = "Local Data Transfer",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = {
                    onClearStatus()
                    exportLauncher.launch(Formatters.backupFileName())
                },
                enabled = !uiState.isBusy,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.onBackground,
                    contentColor = MaterialTheme.colorScheme.background
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_download),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text("Export Backup (.json)", style = MaterialTheme.typography.titleMedium)
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = {
                    onClearStatus()
                    importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                },
                enabled = !uiState.isBusy,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_upload),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text("Restore from Backup", style = MaterialTheme.typography.titleMedium)
            }

            if (uiState.isBusy) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.size(10.dp))
                    Text(
                        text = "Processing backup…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Status banner
        uiState.statusMessage?.let { msg ->
            MinimalCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = if (uiState.isError) {
                    MiniFinanceTheme.colors.coralSoft
                } else {
                    MiniFinanceTheme.colors.emeraldSoft
                },
                borderColor = if (uiState.isError) {
                    MiniFinanceTheme.colors.coral.copy(alpha = 0.35f)
                } else {
                    MiniFinanceTheme.colors.emerald.copy(alpha = 0.35f)
                },
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        painter = painterResource(
                            if (uiState.isError) R.drawable.ic_close else R.drawable.ic_check
                        ),
                        contentDescription = null,
                        tint = if (uiState.isError) {
                            MiniFinanceTheme.colors.coral
                        } else {
                            MiniFinanceTheme.colors.emerald
                        },
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Privacy guarantee card
        MinimalCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_shield),
                    contentDescription = null,
                    tint = MiniFinanceTheme.colors.emerald,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "100% Offline & Private",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "MiniFinance does not request internet or storage permissions. All records live exclusively inside a local Room SQLite database on this device.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    // Confirmation preview dialog for Restore
    uiState.pendingPreview?.let { preview ->
        AlertDialog(
            onDismissRequest = onDismissPreview,
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Restore Backup?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val reminderPart = if (preview.reminderCount > 0) ", ${preview.reminderCount} reminders" else ""
                    Text(
                        text = "Found ${preview.expenseCount} expenses, ${preview.loanCount} loans, ${preview.repaymentCount} repayments, ${preview.budgetCount} budgets$reminderPart.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Exported ${Formatters.formatFullDateTime(preview.exportedAt)} · Schema v${preview.schemaVersion}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Merge keeps existing data and adds missing records. Replace wipes current data before importing inside a single atomic transaction.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { onConfirmRestore(RestoreMode.REPLACE) }) {
                        Text("Replace", color = MiniFinanceTheme.colors.coral)
                    }
                    Button(
                        onClick = { onConfirmRestore(RestoreMode.MERGE) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MiniFinanceTheme.colors.emerald,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Merge")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissPreview) {
                    Text("Cancel")
                }
            }
        )
    }
}
