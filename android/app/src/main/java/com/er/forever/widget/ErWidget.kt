package com.er.forever.widget

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.er.forever.MainActivity
import com.er.forever.core.util.DateCalculator
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class ErWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = WidgetSnapshotStore.read(context)
        val today = LocalDate.now()
        val startDate = DateCalculator.parseLocalDateOrNull(snapshot.startDate)
        val daysTogether = startDate?.let { DateCalculator.daysTogether(it, today) }
        val nextDate = DateCalculator.parseLocalDateOrNull(snapshot.nextEventDate)
        val nextDaysRemaining = nextDate?.let { ChronoUnit.DAYS.between(today, it) }

        provideContent {
            val bgColor = ColorProvider(Color(0xFFFFF8F6))
            val accentColor = ColorProvider(Color(0xFFB5666E))
            val textColor = ColorProvider(Color(0xFF3D2C2E))
            val mutedColor = ColorProvider(Color(0xFF7A6366))
            val pillBg = ColorProvider(Color(0xFFF9E4E6))

            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(bgColor)
                    .cornerRadius(24.dp)
                    .padding(16.dp)
                    .clickable(actionStartActivity<MainActivity>()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "我们俩",
                        style = TextStyle(
                            color = accentColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    val names = listOf(snapshot.selfNickname, snapshot.partnerNickname)
                        .filter { it.isNotBlank() }
                        .joinToString(" & ")
                    if (names.isNotBlank()) {
                        Text(
                            text = " · $names",
                            style = TextStyle(
                                color = mutedColor,
                                fontSize = 13.sp
                            )
                        )
                    }
                }

                Spacer(modifier = GlanceModifier.height(8.dp))

                Text(
                    text = if (daysTogether != null) "在一起第 $daysTogether 天" else "打开「我们俩」完成配对",
                    style = TextStyle(
                        color = textColor,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold
                    )
                )

                if (snapshot.nextEventTitle.isNotBlank() && nextDaysRemaining != null) {
                    Spacer(modifier = GlanceModifier.height(10.dp))
                    val countdownText = when {
                        nextDaysRemaining == 0L -> "${snapshot.nextEventTitle} · 就是今天"
                        nextDaysRemaining > 0L -> "距离 ${snapshot.nextEventTitle} 还有 $nextDaysRemaining 天"
                        else -> "${snapshot.nextEventTitle} 已过去 ${-nextDaysRemaining} 天"
                    }
                    Row(
                        modifier = GlanceModifier
                            .background(pillBg)
                            .cornerRadius(12.dp)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = countdownText,
                            style = TextStyle(
                                color = accentColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                }
            }
        }
    }
}
