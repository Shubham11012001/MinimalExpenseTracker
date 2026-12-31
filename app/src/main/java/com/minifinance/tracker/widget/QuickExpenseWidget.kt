package com.minifinance.tracker.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider as DayNightColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.minifinance.tracker.QuickAddActivity
import com.minifinance.tracker.R
import com.minifinance.tracker.data.model.QuickAddTab

class QuickExpenseWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Single

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            GlanceTheme {
                QuickExpenseContent(context = context)
            }
        }
    }

    @Composable
    private fun QuickExpenseContent(context: Context) {
        val cardBg = DayNightColorProvider(
            day = Color(0xFFFFFFFF),
            night = Color(0xFF181B19)
        )
        val iconCircleBg = DayNightColorProvider(
            day = Color(0xFF141514),
            night = Color(0xFFF2F3F0)
        )
        val iconTint = DayNightColorProvider(
            day = Color(0xFFFFFFFF),
            night = Color(0xFF111211)
        )
        val labelColor = DayNightColorProvider(
            day = Color(0xFF141514),
            night = Color(0xFFF2F3F0)
        )

        val addExpenseIntent = QuickAddActivity.createIntent(context, QuickAddTab.EXPENSE)

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(cardBg)
                .cornerRadius(20.dp)
                .clickable(actionStartActivity(addExpenseIntent))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = GlanceModifier
                        .size(28.dp)
                        .background(iconCircleBg)
                        .cornerRadius(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(R.drawable.ic_add),
                        contentDescription = "Add expense",
                        colorFilter = ColorFilter.tint(iconTint),
                        modifier = GlanceModifier.size(18.dp)
                    )
                }
                Spacer(modifier = GlanceModifier.width(8.dp))
                Text(
                    text = "Expense",
                    style = TextStyle(
                        color = labelColor,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }
        }
    }
}
