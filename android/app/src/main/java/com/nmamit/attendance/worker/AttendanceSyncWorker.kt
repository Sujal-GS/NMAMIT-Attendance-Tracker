package com.nmamit.attendance.worker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.nmamit.attendance.MainActivity
import com.nmamit.attendance.R
import com.nmamit.attendance.data.local.SessionManager
import com.nmamit.attendance.data.model.DayAttendanceSummary
import com.nmamit.attendance.data.model.Resource
import com.nmamit.attendance.data.model.SubjectAttendanceDto
import com.nmamit.attendance.data.remote.NetworkClient
import com.nmamit.attendance.data.repository.AttendanceRepository
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

class AttendanceSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        val sessionManager = SessionManager(context)
        if (!sessionManager.hasSavedSession()) {
            return Result.success()
        }

        val portalClient = NetworkClient.createPortalClient()
        val repository = AttendanceRepository(
            apiService = portalClient.apiService,
            cookieJar = portalClient.cookieJar,
            sessionManager = sessionManager
        )

        val summaryRes = repository.getAttendanceSummary()
        if (summaryRes !is Resource.Success) {
            return if (summaryRes is Resource.Error && summaryRes.sessionExpired) {
                Result.success()
            } else {
                Result.retry()
            }
        }

        val subjects = summaryRes.data
        val today = LocalDate.now()
        val todayStr = today.format(DateTimeFormatter.ISO_LOCAL_DATE)
        val ymKey = "%04d-%02d".format(today.year, today.monthValue)
        val dailyRes = repository.getDailyAttendance(todayStr)

        val existingSnap = repository.loadOfflineSnapshot()
        val updatedMonths = (existingSnap?.monthDataMap ?: emptyMap()).toMutableMap()
        val updatedSem = (existingSnap?.semesterData ?: emptyMap()).toMutableMap()
        if (dailyRes is Resource.Success) {
            val conducted = dailyRes.data.sumOf { it.hoursCount }
            val attended = dailyRes.data.sumOf { if (it.isPresent) it.hoursCount else 0 }
            val daySummary = DayAttendanceSummary(
                conducted = conducted,
                attended = attended,
                classes = dailyRes.data
            )
            val monthMap = (updatedMonths[ymKey] ?: emptyMap()).toMutableMap()
            monthMap[todayStr] = daySummary
            updatedMonths[ymKey] = monthMap
            updatedSem[todayStr] = daySummary
        }

        repository.saveOfflineSnapshot(
            subjects = subjects,
            iaMarks = existingSnap?.iaMarks ?: emptyList(),
            monthDataMap = updatedMonths,
            semesterData = updatedSem,
            syncedAtMs = System.currentTimeMillis()
        )

        if (sessionManager.isShortageAlertsEnabled()) {
            evaluateAndNotify(context, sessionManager, subjects)
        }

        return Result.success()
    }

    private suspend fun evaluateAndNotify(
        context: Context,
        sessionManager: SessionManager,
        subjects: List<SubjectAttendanceDto>
    ) {
        if (subjects.isEmpty()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return

        val totalAtt = subjects.sumOf { it.attendedInt }
        val totalCond = subjects.sumOf { it.conductedInt }
        val aggPct = if (totalCond > 0) (totalAtt.toDouble() / totalCond) * 100.0 else 100.0

        val criticalSubs = subjects.filter { it.conductedInt > 0 && it.percentage < 75.0 }
        val warningSubs = subjects.filter { it.conductedInt > 0 && it.percentage < 85.0 }

        if (aggPct >= 85.0 && warningSubs.isEmpty()) return

        val lowest = subjects.filter { it.conductedInt > 0 }.minByOrNull { it.percentage }
        val signature = "${aggPct.roundToInt()}|${criticalSubs.size}|${warningSubs.size}|${lowest?.subCode}:${lowest?.percentage?.roundToInt()}"
        if (signature == sessionManager.getLastAlertSignature()) return
        sessionManager.setLastAlertSignature(signature)

        val channelId = "attendance_shortage_alerts"
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            channelId,
            "Attendance Shortage Alerts",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Notifies when aggregate or course attendance drops below 85% or 75%."
        }
        nm.createNotificationChannel(channel)

        val title = when {
            criticalSubs.isNotEmpty() -> "Critical Attendance Alert (<75%)"
            aggPct < 75.0 -> "Aggregate Below 75% Exam Minimum"
            else -> "Attendance Below 85% Target"
        }

        val body = buildString {
            append(String.format(Locale.US, "Aggregate: %.1f%%. ", aggPct))
            if (criticalSubs.isNotEmpty()) {
                val names = criticalSubs.take(2).joinToString(", ") {
                    "${it.subCode} (${String.format(Locale.US, "%.0f%%", it.percentage)})"
                }
                append("Critical: $names")
                if (criticalSubs.size > 2) append(" +${criticalSubs.size - 2} more")
            } else if (lowest != null) {
                val need = lowest.classesToRecover(85.0)
                append("${lowest.subCode} is at ${String.format(Locale.US, "%.1f%%", lowest.percentage)} (attend $need to hit 85%).")
            }
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            1001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(2049, notification)
    }
}
