package com.minifinance.tracker

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.minifinance.tracker.data.model.QuickAddTab
import com.minifinance.tracker.ui.components.QuickAddForm
import com.minifinance.tracker.ui.theme.MiniFinanceTheme
import kotlinx.coroutines.launch

class QuickAddActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as MiniFinanceApp
        val initialTab = QuickAddTab.fromName(intent?.getStringExtra(EXTRA_TAB))

        setContent {
            MiniFinanceTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.01f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { finish() }
                        )
                        .imePadding()
                        .padding(horizontal = 16.dp, vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 460.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            ),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MiniFinanceTheme.colors.border),
                        tonalElevation = 0.dp,
                        shadowElevation = 6.dp
                    ) {
                        QuickAddForm(
                            initialTab = initialTab,
                            showHeader = true,
                            onClose = { finish() },
                            onSaveExpense = { amount, category, mode, note ->
                                lifecycleScope.launch {
                                    app.repository.addExpense(amount, category, mode, note)
                                    Toast.makeText(
                                        this@QuickAddActivity,
                                        "Expense saved",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    finish()
                                }
                            },
                            onSaveLoan = { type, personName, amount, mode, dueDate, note ->
                                lifecycleScope.launch {
                                    app.repository.addLoan(
                                        type = type,
                                        personName = personName,
                                        amount = amount,
                                        paymentMode = mode,
                                        promisedReturnDate = dueDate,
                                        note = note
                                    )
                                    Toast.makeText(
                                        this@QuickAddActivity,
                                        "${type.label} saved",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    finish()
                                }
                            },
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            }
        }
    }

    companion object {
        const val EXTRA_TAB = "extra_quick_add_tab"

        fun createIntent(context: Context, tab: QuickAddTab): Intent =
            Intent(context, QuickAddActivity::class.java).apply {
                action = "com.minifinance.tracker.ACTION_QUICK_ADD_${tab.name}"
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_TAB, tab.name)
            }
    }
}
