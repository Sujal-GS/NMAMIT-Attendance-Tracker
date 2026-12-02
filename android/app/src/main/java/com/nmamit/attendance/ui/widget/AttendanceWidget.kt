package com.nmamit.attendance.ui.widget

import android.content.Context
import androidx.compose.runtime.Composable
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
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider as DayNightColorProvider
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
import androidx.glance.unit.ColorProvider
import com.nmamit.attendance.MainActivity
import com.nmamit.attendance.data.local.OfflineCacheManager
import com.nmamit.attendance.data.local.SessionManager
import com.nmamit.attendance.data.model.OfflineSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor

private fun fixedColorProvider(color: Color): ColorProvider =
    DayNightColorProvider(day = color, night = color)

private data class WidgetSummary(
    val hasData: Boolean,
    val regno: String,
    val aggPct: Double,
    val safeBunk: Int,
    val mustAttend: Int,
    val lowestSubCode: String,
    val lowestSubPct: Double,
    val todayAttended: Int,
    val todayConducted: Int,
    val syncedAgoText: String
)

class AttendanceWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val summary = withContext(Dispatchers.IO) {
            buildWidgetSummary(context)
        }
        provideContent {
            AttendanceWidgetContent(summary = summary)
        }
    }

    private suspend fun buildWidgetSummary(context: Context): WidgetSummary {
        val sessionManager = SessionManager(context.applicationContext)
        val regno = sessionManager.getRegno()
        val snap: OfflineSnapshot? = if (regno.isNotBlank()) {
            OfflineCacheManager(context.applicationContext).loadSnapshot(regno)
        } else null

        if (snap == null || snap.subjects.isEmpty()) {
            return WidgetSummary(
                hasData = false,
                regno = regno,
                aggPct = 0.0,
                safeBunk = 0,
                mustAttend = 0,
                lowestSubCode = "",
                lowestSubPct = 100.0,
                todayAttended = 0,
                todayConducted = 0,
                syncedAgoText = "Open app to sync"
            )
        }

        val totalAtt = snap.subjects.sumOf { it.attendedInt }
        val totalCond = snap.subjects.sumOf { it.conductedInt }
        val aggPct = if (totalCond > 0) (totalAtt.toDouble() / totalCond) * 100.0 else 100.0
        val tRatio = 0.85
        val safeBunk = if (totalCond > 0 && aggPct >= 85.0) {
            maxOf(0, floor((totalAtt / tRatio) - totalCond).toInt())
        } else 0
        val mustAttend = if (totalCond > 0 && aggPct < 85.0) {
            maxOf(1, ceil(((tRatio * totalCond) - totalAtt) / (1.0 - tRatio)).toInt())
        } else 0

        val lowest = snap.subjects
            .filter { it.conductedInt > 0 }
            .minByOrNull { it.percentage }

        val today = LocalDate.now()
        val todayStr = today.format(DateTimeFormatter.ISO_LOCAL_DATE)
        val ymKey = "%04d-%02d".format(today.year, today.monthValue)
        val todaySummary = snap.monthDataMap[ymKey]?.get(todayStr) ?: snap.semesterData[todayStr]

        val elapsedMin = ((System.currentTimeMillis() - snap.lastSyncedAtMs) / 60_000L).coerceAtLeast(0L)
        val syncedText = when {
            elapsedMin < 1L -> "Synced just now"
            elapsedMin < 60L -> "Synced ${elapsedMin}m ago"
            elapsedMin < 1440L -> "Synced ${elapsedMin / 60L}h ago"
            else -> "Synced ${elapsedMin / 1440L}d ago"
        }

        return WidgetSummary(
            hasData = true,
            regno = snap.regno,
            aggPct = aggPct,
            safeBunk = safeBunk,
            mustAttend = mustAttend,
            lowestSubCode = lowest?.subCode.orEmpty(),
            lowestSubPct = lowest?.percentage ?: 100.0,
            todayAttended = todaySummary?.attended ?: 0,
            todayConducted = todaySummary?.conducted ?: 0,
            syncedAgoText = syncedText
        )
    }
}

@Composable
private fun AttendanceWidgetContent(summary: WidgetSummary) {
    val bgCard = fixedColorProvider(Color(0xFF0D0D11))
    val bgSub = fixedColorProvider(Color(0xFF17171D))
    val fg = fixedColorProvider(Color(0xFFFAFAFA))
    val muted = fixedColorProvider(Color(0xFFA1A1AA))
    val emerald = fixedColorProvider(Color(0xFF30D158))
    val amber = fixedColorProvider(Color(0xFFFFD60A))
    val rose = fixedColorProvider(Color(0xFFFF453A))
    val cyan = fixedColorProvider(Color(0xFF64D2FF))

    val pctColor = when {
        !summary.hasData -> muted
        summary.aggPct >= 85.0 -> emerald
        summary.aggPct >= 75.0 -> amber
        else -> rose
    }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(20.dp)
            .background(bgCard)
            .clickable(actionStartActivity<MainActivity>())
            .padding(14.dp)
    ) {
        if (!summary.hasData) {
            Column(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "NMAMIT ATTENDANCE",
                    style = TextStyle(color = muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = GlanceModifier.height(6.dp))
                Text(
                    text = "Tap to open & sync portal data",
                    style = TextStyle(color = fg, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                )
            }
        } else {
            Column(modifier = GlanceModifier.fillMaxSize()) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = summary.regno.ifBlank { "ATTENDANCE" },
                            style = TextStyle(color = muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = String.format(Locale.US, "%.1f%%", summary.aggPct),
                            style = TextStyle(color = pctColor, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        )
                    }

                    Box(
                        modifier = GlanceModifier
                            .cornerRadius(12.dp)
                            .background(bgSub)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        val badgeText = when {
                            summary.safeBunk > 0 -> "Bunk ${summary.safeBunk}h"
                            summary.mustAttend > 0 -> "Need +${summary.mustAttend}h"
                            else -> "At 85%"
                        }
                        val badgeColor = if (summary.safeBunk > 0) emerald else rose
                        Text(
                            text = badgeText,
                            style = TextStyle(color = badgeColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                }

                Spacer(modifier = GlanceModifier.defaultWeight())

                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .cornerRadius(10.dp)
                            .background(bgSub)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        val todayLabel = if (summary.todayConducted > 0) {
                            "Today: ${summary.todayAttended}/${summary.todayConducted}"
                        } else {
                            "Today: No classes"
                        }
                        Text(
                            text = todayLabel,
                            style = TextStyle(color = cyan, fontSize = 10.5.sp, fontWeight = FontWeight.Medium),
                            maxLines = 1
                        )
                    }

                    if (summary.lowestSubCode.isNotBlank()) {
                        Spacer(modifier = GlanceModifier.width(6.dp))
                        val lowColor = when {
                            summary.lowestSubPct >= 85.0 -> emerald
                            summary.lowestSubPct >= 75.0 -> amber
                            else -> rose
                        }
                        Box(
                            modifier = GlanceModifier
                                .cornerRadius(10.dp)
                                .background(bgSub)
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = String.format(Locale.US, "Min %s %.0f%%", summary.lowestSubCode, summary.lowestSubPct),
                                style = TextStyle(color = lowColor, fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = GlanceModifier.height(6.dp))

                Text(
                    text = summary.syncedAgoText,
                    style = TextStyle(color = muted, fontSize = 9.5.sp)
                )
            }
        }
    }
}

object AttendanceWidgetUpdater {
    suspend fun refreshAll(context: Context) {
        runCatching {
            AttendanceWidget().updateAll(context.applicationContext)
        }
    }
}
