package com.minifinance.tracker.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider as DayNightColorProvider
import androidx.glance.unit.ColorProvider as GlanceColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.minifinance.tracker.MainActivity
import com.minifinance.tracker.QuickAddActivity
import com.minifinance.tracker.data.local.AppDatabase
import com.minifinance.tracker.data.model.QuickAddTab
import com.minifinance.tracker.data.repository.FinanceRepository
import com.minifinance.tracker.data.repository.WidgetSnapshot
import com.minifinance.tracker.util.Formatters

class FinanceWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repository = FinanceRepository(context, AppDatabase.getInstance(context))
        val snapshot = repository.getWidgetSnapshot()

        provideContent {
            GlanceTheme {
                WidgetContent(context = context, snapshot = snapshot)
            }
        }
    }

    @Composable
    private fun WidgetContent(
        context: Context,
        snapshot: WidgetSnapshot
    ) {
        val cardBg = DayNightColorProvider(
            day = Color(0xFFFFFFFF),
            night = Color(0xFF181B19)
        )
        val textPrimary = DayNightColorProvider(
            day = Color(0xFF141514),
            night = Color(0xFFF2F3F0)
        )
        val textSecondary = DayNightColorProvider(
            day = Color(0xFF666965),
            night = Color(0xFF989D97)
        )
        val emerald = DayNightColorProvider(
            day = Color(0xFF1A7F5A),
            night = Color(0xFF4AC296)
        )
        val emeraldBg = DayNightColorProvider(
            day = Color(0xFFE5F3EC),
            night = Color(0xFF172F26)
        )
        val coral = DayNightColorProvider(
            day = Color(0xFFC44545),
            night = Color(0xFFEF7E7E)
        )
        val coralBg = DayNightColorProvider(
            day = Color(0xFFFAEAEA),
            night = Color(0xFF331D1D)
        )
        val neutralBtnBg = DayNightColorProvider(
            day = Color(0xFF141514),
            night = Color(0xFFF2F3F0)
        )
        val neutralBtnText = DayNightColorProvider(
            day = Color(0xFFFFFFFF),
            night = Color(0xFF111211)
        )

        val openHomeIntent = Intent(context, MainActivity::class.java).apply {
            action = "com.minifinance.tracker.ACTION_OPEN_HOME"
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        val remaining = snapshot.budgetRemaining
        val budgetLabel = when {
            remaining == null -> "No budget set"
            remaining >= 0.0 -> "${Formatters.formatCurrency(remaining)} left"
            else -> "${Formatters.formatCurrency(-remaining)} over"
        }
        val budgetColor = when {
            remaining == null -> textSecondary
            remaining >= 0.0 -> emerald
            else -> coral
        }

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(cardBg)
                .cornerRadius(20.dp)
                .clickable(actionStartActivity(openHomeIntent))
                .padding(14.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .clickable(actionStartActivity(openHomeIntent)),
                horizontalAlignment = Alignment.Horizontal.Start,
                verticalAlignment = Alignment.Vertical.Top
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = "TODAY",
                        style = TextStyle(
                            color = textSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                    Text(
                        text = Formatters.formatCurrency(snapshot.todaySpend),
                        style = TextStyle(
                            color = textPrimary,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }

                Column(horizontalAlignment = Alignment.Horizontal.End) {
                    Text(
                        text = "BUDGET",
                        style = TextStyle(
                            color = textSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                    Text(
                        text = budgetLabel,
                        style = TextStyle(
                            color = budgetColor,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = GlanceModifier.height(12.dp))

            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                WidgetActionButton(
                    label = "+ Expense",
                    backgroundColor = neutralBtnBg,
                    contentColor = neutralBtnText,
                    intent = QuickAddActivity.createIntent(context, QuickAddTab.EXPENSE),
                    modifier = GlanceModifier.defaultWeight()
                )
                Spacer(modifier = GlanceModifier.width(6.dp))
                WidgetActionButton(
                    label = "+ Lent",
                    backgroundColor = emeraldBg,
                    contentColor = emerald,
                    intent = QuickAddActivity.createIntent(context, QuickAddTab.LENT),
                    modifier = GlanceModifier.defaultWeight()
                )
                Spacer(modifier = GlanceModifier.width(6.dp))
                WidgetActionButton(
                    label = "+ Borrowed",
                    backgroundColor = coralBg,
                    contentColor = coral,
                    intent = QuickAddActivity.createIntent(context, QuickAddTab.BORROWED),
                    modifier = GlanceModifier.defaultWeight()
                )
            }
        }
    }

    @Composable
    private fun WidgetActionButton(
        label: String,
        backgroundColor: GlanceColorProvider,
        contentColor: GlanceColorProvider,
        intent: Intent,
        modifier: GlanceModifier = GlanceModifier
    ) {
        Box(
            modifier = modifier
                .background(backgroundColor)
                .cornerRadius(12.dp)
                .clickable(actionStartActivity(intent))
                .padding(vertical = 9.dp, horizontal = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = TextStyle(
                    color = contentColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
    }
}
