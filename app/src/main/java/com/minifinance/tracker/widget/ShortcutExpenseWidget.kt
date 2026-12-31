package com.minifinance.tracker.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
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
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import com.minifinance.tracker.QuickAddActivity
import com.minifinance.tracker.R
import com.minifinance.tracker.data.model.QuickAddTab

class ShortcutExpenseWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Single

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            GlanceTheme {
                ShortcutExpenseContent(context = context)
            }
        }
    }

    @Composable
    private fun ShortcutExpenseContent(context: Context) {
        val tileBg = DayNightColorProvider(
            day = Color(0xFF1A7F5A),
            night = Color(0xFF4AC296)
        )
        val iconTint = DayNightColorProvider(
            day = Color(0xFFFFFFFF),
            night = Color(0xFF0A241A)
        )

        val addExpenseIntent = QuickAddActivity.createIntent(context, QuickAddTab.EXPENSE)

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(2.dp)
                .clickable(actionStartActivity(addExpenseIntent)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(tileBg)
                    .cornerRadius(18.dp)
                    .clickable(actionStartActivity(addExpenseIntent)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(R.drawable.ic_add),
                    contentDescription = "Add expense",
                    colorFilter = ColorFilter.tint(iconTint),
                    modifier = GlanceModifier.size(28.dp)
                )
            }
        }
    }
}
