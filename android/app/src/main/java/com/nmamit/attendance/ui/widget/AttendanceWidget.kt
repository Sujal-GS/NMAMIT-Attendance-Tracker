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
import androidx.glance.appwidget.lazy.LazyColumn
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

private data class WidgetSubjectItem(
    val code: String,
    val name: String,
    val attended: Int,
    val conducted: Int,
    val pct: Double,
    val bunkBudget: Int,
    val classesToRecover: Int
)

private data class WidgetSummary(
    val hasData: Boolean,
    val regno: String,
    val aggPct: Double,
    val totalAttended: Int,
    val totalConducted: Int,
    val safeBunk: Int,
    val mustAttend: Int,
    val todayAttended: Int,
    val todayConducted: Int,
    val syncedAgoText: String,
    val subjects: List<WidgetSubjectItem>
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
                totalAttended = 0,
                totalConducted = 0,
                safeBunk = 0,
                mustAttend = 0,
                todayAttended = 0,
                todayConducted = 0,
                syncedAgoText = "Open app to sync",
                subjects = emptyList()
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

        // Sort lowest attendance first so at-risk subjects appear immediately at the top
        val subjectItems = snap.subjects
            .sortedWith(
                compareBy<com.nmamit.attendance.data.model.SubjectAttendanceDto>(
                    { it.conductedInt == 0 },
                    { it.percentage },
                    { it.subCode }
                )
            )
            .map { sub ->
                WidgetSubjectItem(
                    code = sub.subCode.trim(),
                    name = sub.subName.trim().ifBlank { sub.subCode.trim() },
                    attended = sub.attendedInt,
                    conducted = sub.conductedInt,
                    pct = sub.percentage,
                    bunkBudget = sub.bunkBudget(85.0),
                    classesToRecover = sub.classesToRecover(85.0)
                )
            }

        val today = LocalDate.now()
        val todayStr = today.format(DateTimeFormatter.ISO_LOCAL_DATE)
        val ymKey = "%04d-%02d".format(today.year, today.monthValue)
        val todaySummary = snap.monthDataMap[ymKey]?.get(todayStr) ?: snap.semesterData[todayStr]

        val elapsedMin = ((System.currentTimeMillis() - snap.lastSyncedAtMs) / 60_000L).coerceAtLeast(0L)
        val syncedText = when {
            elapsedMin < 1L -> "Just now"
            elapsedMin < 60L -> "${elapsedMin}m ago"
            elapsedMin < 1440L -> "${elapsedMin / 60L}h ago"
            else -> "${elapsedMin / 1440L}d ago"
        }

        return WidgetSummary(
            hasData = true,
            regno = snap.regno,
            aggPct = aggPct,
            totalAttended = totalAtt,
            totalConducted = totalCond,
            safeBunk = safeBunk,
            mustAttend = mustAttend,
            todayAttended = todaySummary?.attended ?: 0,
            todayConducted = todaySummary?.conducted ?: 0,
            syncedAgoText = syncedText,
            subjects = subjectItems
        )
    }
}

@Composable
private fun AttendanceWidgetContent(summary: WidgetSummary) {
    val bgCard = fixedColorProvider(Color(0xFF0D0D11))
    val bgSub = fixedColorProvider(Color(0xFF17171D))
    val dividerColor = fixedColorProvider(Color(0xFF262630))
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
            .padding(12.dp)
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
                // Compact Header: Overall %, Total Ratio, Sync Age & Safe Bunk / Recovery Badge
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        val subLine = buildString {
                            if (summary.regno.isNotBlank()) {
                                append(summary.regno)
                                append(" • ")
                            }
                            append("${summary.totalAttended}/${summary.totalConducted}")
                            append(" • ")
                            append(summary.syncedAgoText)
                        }
                        Text(
                            text = subLine,
                            style = TextStyle(color = muted, fontSize = 9.5.sp, fontWeight = FontWeight.Medium),
                            maxLines = 1
                        )
                        Spacer(modifier = GlanceModifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = String.format(Locale.US, "%.1f%%", summary.aggPct),
                                style = TextStyle(color = pctColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            )
                            Spacer(modifier = GlanceModifier.width(6.dp))
                            Text(
                                text = "${summary.subjects.size} Subjects",
                                style = TextStyle(color = muted, fontSize = 10.sp, fontWeight = FontWeight.Medium),
                                maxLines = 1
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Box(
                            modifier = GlanceModifier
                                .cornerRadius(10.dp)
                                .background(bgSub)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            val badgeText = when {
                                summary.safeBunk > 0 -> "Bunk ${summary.safeBunk}h"
                                summary.mustAttend > 0 -> "Need +${summary.mustAttend}h"
                                else -> "At 85%"
                            }
                            val badgeColor = when {
                                summary.aggPct >= 85.0 -> emerald
                                summary.aggPct >= 75.0 -> amber
                                else -> rose
                            }
                            Text(
                                text = badgeText,
                                style = TextStyle(color = badgeColor, fontSize = 10.5.sp, fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                        }
                        if (summary.todayConducted > 0) {
                            Spacer(modifier = GlanceModifier.height(3.dp))
                            Text(
                                text = "Today ${summary.todayAttended}/${summary.todayConducted}",
                                style = TextStyle(color = cyan, fontSize = 9.5.sp, fontWeight = FontWeight.Medium),
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = GlanceModifier.height(8.dp))
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(dividerColor)
                ) {}
                Spacer(modifier = GlanceModifier.height(8.dp))

                // Scrollable Subject-Wise Attendance Summary
                LazyColumn(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight()
                ) {
                    items(count = summary.subjects.size) { index ->
                        val item = summary.subjects[index]
                        val itemColor = when {
                            item.conducted == 0 -> muted
                            item.pct >= 85.0 -> emerald
                            item.pct >= 75.0 -> amber
                            else -> rose
                        }
                        val statusText = when {
                            item.conducted == 0 -> "No classes"
                            item.pct >= 85.0 && item.bunkBudget > 0 -> "Bunk ${item.bunkBudget}h"
                            item.pct >= 85.0 -> "Safe 0h"
                            else -> "Need +${item.classesToRecover}h"
                        }
                        val pctText = if (item.conducted > 0) {
                            String.format(Locale.US, "%.1f%%", item.pct)
                        } else {
                            "--"
                        }

                        Column(modifier = GlanceModifier.fillMaxWidth()) {
                            Row(
                                modifier = GlanceModifier
                                    .fillMaxWidth()
                                    .cornerRadius(12.dp)
                                    .background(bgSub)
                                    .clickable(actionStartActivity<MainActivity>())
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = GlanceModifier.defaultWeight()) {
                                    Text(
                                        text = item.name,
                                        style = TextStyle(color = fg, fontSize = 11.5.sp, fontWeight = FontWeight.Bold),
                                        maxLines = 1
                                    )
                                    Spacer(modifier = GlanceModifier.height(1.dp))
                                    Text(
                                        text = "${item.code}  •  ${item.attended}/${item.conducted}",
                                        style = TextStyle(color = muted, fontSize = 9.5.sp, fontWeight = FontWeight.Medium),
                                        maxLines = 1
                                    )
                                }

                                Spacer(modifier = GlanceModifier.width(8.dp))

                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = pctText,
                                        style = TextStyle(color = itemColor, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                        maxLines = 1
                                    )
                                    Text(
                                        text = statusText,
                                        style = TextStyle(color = itemColor, fontSize = 9.sp, fontWeight = FontWeight.Medium),
                                        maxLines = 1
                                    )
                                }
                            }
                            Spacer(modifier = GlanceModifier.height(6.dp))
                        }
                    }
                }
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
