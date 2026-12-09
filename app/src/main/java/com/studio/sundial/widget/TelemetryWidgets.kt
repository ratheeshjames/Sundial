package com.studio.sundial.widget

import android.content.Context
import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.studio.sundial.ui.components.formatDurationCompact

/**
 * Widget 4: DailyFocusSummaryWidget (2x2)
 * Illustrated focus badge, "Focus Time Today" label, and large tabular duration ("3h 17m").
 */
class DailyFocusSummaryWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = SundialWidgetDataLoader.load(context)
        val badgeBitmap = WidgetChartBitmaps.renderFocusBadgeBitmap()
        provideContent {
            SundialGlanceTheme {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(GlanceTheme.colors.surface)
                        .cornerRadius(24.dp)
                        .clickable(
                            SundialWidgetIntents.launchActivityAction(
                                context = context,
                                destination = SundialWidgetIntents.DEST_INSIGHTS
                            )
                        )
                        .padding(14.dp),
                    verticalAlignment = Alignment.Vertical.CenterVertically,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        provider = ImageProvider(badgeBitmap),
                        contentDescription = "Sundial focus emblem",
                        modifier = GlanceModifier.size(54.dp)
                    )
                    Spacer(modifier = GlanceModifier.height(8.dp))
                    Text(
                        text = "Focus Time Today",
                        style = TextStyle(
                            color = GlanceTheme.colors.onSurfaceVariant,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1
                    )
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    Text(
                        text = formatDurationCompact(snapshot.todayFocusMinutes),
                        style = TextStyle(
                            color = GlanceTheme.colors.primary,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private val ArrangementCenterVertical = Alignment.Vertical.CenterVertically

class DailyFocusSummaryWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DailyFocusSummaryWidget()
}

/**
 * Widget 5: MonthlyBarChartWidget (4x2)
 * Active month header, total monthly focus time ("66h 40m"), and 31-day vertical focus bar chart.
 */
class MonthlyBarChartWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = SundialWidgetDataLoader.load(context)
        val chartBitmap = WidgetChartBitmaps.renderMonthlyBarChartBitmap(snapshot.monthDailyMinutes)
        provideContent {
            SundialGlanceTheme {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(GlanceTheme.colors.surface)
                        .cornerRadius(24.dp)
                        .clickable(
                            SundialWidgetIntents.launchActivityAction(
                                context = context,
                                destination = SundialWidgetIntents.DEST_INSIGHTS
                            )
                        )
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = snapshot.monthTitle,
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurface,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(modifier = GlanceModifier.defaultWeight())
                        Text(
                            text = formatDurationCompact(snapshot.monthTotalMinutes),
                            style = TextStyle(
                                color = GlanceTheme.colors.primary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Spacer(modifier = GlanceModifier.height(8.dp))
                    Image(
                        provider = ImageProvider(chartBitmap),
                        contentDescription = "Monthly focus time bar chart",
                        contentScale = ContentScale.FillBounds,
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .defaultWeight()
                    )
                }
            }
        }
    }
}

class MonthlyBarChartWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MonthlyBarChartWidget()
}

/**
 * Widget 6: WeeklyStackedProjectWidget (2x2 / 3x2)
 * "This Week" header, cumulative duration ("15h 53m"), and 7-day (Mo–Su) project color-coded stacked bar chart.
 */
class WeeklyStackedProjectWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = SundialWidgetDataLoader.load(context)
        val chartBitmap = WidgetChartBitmaps.renderWeeklyStackedChartBitmap(snapshot.weekStackedDays)
        provideContent {
            SundialGlanceTheme {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(GlanceTheme.colors.surface)
                        .cornerRadius(24.dp)
                        .clickable(
                            SundialWidgetIntents.launchActivityAction(
                                context = context,
                                destination = SundialWidgetIntents.DEST_INSIGHTS
                            )
                        )
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "This Week",
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurface,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(modifier = GlanceModifier.defaultWeight())
                        Text(
                            text = formatDurationCompact(snapshot.weekTotalMinutes),
                            style = TextStyle(
                                color = GlanceTheme.colors.primary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Spacer(modifier = GlanceModifier.height(8.dp))
                    Image(
                        provider = ImageProvider(chartBitmap),
                        contentDescription = "Weekly project focus chart",
                        contentScale = ContentScale.FillBounds,
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .defaultWeight()
                    )
                }
            }
        }
    }
}

class WeeklyStackedProjectWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = WeeklyStackedProjectWidget()
}

/**
 * Widget 7: TodayCircadianBreakdownWidget (4x2 / 4x3)
 * "Today" total ("6h 10m"), 24-hour (00:00–24:00) sun-to-moon timeline strip,
 * and 2-column grid of top focused tasks with project color bars and elapsed minutes.
 */
class TodayCircadianBreakdownWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = SundialWidgetDataLoader.load(context)
        val stripBitmap = WidgetChartBitmaps.renderCircadianStripBitmap(snapshot.todayHourlyMinutes)
        provideContent {
            SundialGlanceTheme {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .background(GlanceTheme.colors.surface)
                        .cornerRadius(24.dp)
                        .clickable(
                            SundialWidgetIntents.launchActivityAction(
                                context = context,
                                destination = SundialWidgetIntents.DEST_INSIGHTS
                            )
                        )
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Today",
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurface,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(modifier = GlanceModifier.defaultWeight())
                        Text(
                            text = formatDurationCompact(snapshot.todayFocusMinutes),
                            style = TextStyle(
                                color = GlanceTheme.colors.primary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    Spacer(modifier = GlanceModifier.height(6.dp))

                    Image(
                        provider = ImageProvider(stripBitmap),
                        contentDescription = "24 hour sun to moon focus timeline",
                        contentScale = ContentScale.FillBounds,
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .height(54.dp)
                    )

                    Spacer(modifier = GlanceModifier.height(8.dp))

                    // 2-column grid of top focused tasks
                    val topItems = snapshot.todayTopTasks
                    if (topItems.isEmpty()) {
                        Text(
                            text = "Start a Pomodoro sprint to map your circadian peak.",
                            style = TextStyle(
                                color = GlanceTheme.colors.onSurfaceVariant,
                                fontSize = 11.sp
                            ),
                            maxLines = 1
                        )
                    } else {
                        val rows = topItems.chunked(2)
                        rows.forEach { pair ->
                            Row(
                                modifier = GlanceModifier
                                    .fillMaxWidth()
                                    .padding(bottom = 4.dp)
                            ) {
                                pair.forEachIndexed { idx, item ->
                                    val barColor = Color(
                                        runCatching { AndroidColor.parseColor(item.projectColorHex) }
                                            .getOrDefault(AndroidColor.parseColor("#B54924"))
                                    )
                                    Row(
                                        modifier = GlanceModifier
                                            .defaultWeight()
                                            .background(GlanceTheme.colors.surfaceVariant)
                                            .cornerRadius(10.dp)
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = GlanceModifier
                                                .width(4.dp)
                                                .height(18.dp)
                                                .background(ColorProvider(day = barColor, night = barColor))
                                                .cornerRadius(2.dp)
                                        ) {}
                                        Spacer(modifier = GlanceModifier.width(6.dp))
                                        Text(
                                            text = item.title,
                                            style = TextStyle(
                                                color = GlanceTheme.colors.onSurface,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium
                                            ),
                                            maxLines = 1,
                                            modifier = GlanceModifier.defaultWeight()
                                        )
                                        Spacer(modifier = GlanceModifier.width(4.dp))
                                        Text(
                                            text = "${item.minutes}m",
                                            style = TextStyle(
                                                color = GlanceTheme.colors.onSurfaceVariant,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                    if (idx == 0 && pair.size == 2) {
                                        Spacer(modifier = GlanceModifier.width(6.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

class TodayCircadianBreakdownWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TodayCircadianBreakdownWidget()
}
