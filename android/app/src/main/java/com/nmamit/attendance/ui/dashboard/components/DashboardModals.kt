package com.nmamit.attendance.ui.dashboard.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nmamit.attendance.data.model.ExcuseCategory
import com.nmamit.attendance.data.model.ExcusedAbsenceTag
import com.nmamit.attendance.data.model.SubjectAttendanceDto
import com.nmamit.attendance.ui.components.GlassInputField
import com.nmamit.attendance.ui.components.GlassSubCard
import com.nmamit.attendance.ui.components.LiquidGlassCard
import com.nmamit.attendance.ui.components.SectionTag
import com.nmamit.attendance.ui.components.bouncyClickable
import com.nmamit.attendance.ui.dashboard.AbsentRecordItem
import com.nmamit.attendance.ui.theme.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val AbsentDateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.US)
private val PillShape = RoundedCornerShape(50)

@Composable
fun AbsentDatesModal(
    subject: SubjectAttendanceDto,
    records: List<AbsentRecordItem>,
    excusedTags: Map<String, ExcusedAbsenceTag>,
    onToggleTag: (AbsentRecordItem, ExcuseCategory) -> Unit,
    onUpdateNote: (AbsentRecordItem, String) -> Unit,
    onJumpToDate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val taggedRecords = remember(records, excusedTags) {
        records.filter { excusedTags.containsKey(it.key) }
    }
    val rawTaggedHours = remember(taggedRecords) {
        taggedRecords.sumOf { it.hours }
    }
    val taggedHours = minOf(rawTaggedHours, subject.missedInt)
    val officialCond = subject.conductedInt
    val officialAtt = subject.attendedInt
    val officialPct = subject.percentage
    val correctedPct = if (officialCond > 0) {
        ((officialAtt + taggedHours).toDouble() / officialCond) * 100.0
    } else 100.0

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(horizontal = 14.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 480.dp)
                .heightIn(max = 640.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { /* consume backdrop clicks inside modal */ },
            cornerRadius = 24.dp,
            tintColor = AuthCardTint,
            glassAlpha = 0.76f,
            blurRadius = 28.dp,
            enableBlur = true,
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    SectionTag(text = "// ${subject.subCode}")
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Absent Classes Log",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Foreground
                    )
                    Text(
                        text = "${subject.subName} • ${subject.missedInt} missed class${if (subject.missedInt != 1) "es" else ""}",
                        fontSize = 12.sp,
                        color = ForegroundMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .bouncyClickable(onClick = onDismiss)
                        .clip(CircleShape)
                        .background(GlassSubCardBg)
                        .border(1.dp, GlassBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = ForegroundMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            when {
                subject.missedInt == 0 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("🏆", fontSize = 40.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Zero Absences!",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Emerald
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "100% perfect attendance record for this course.",
                            fontSize = 12.5.sp,
                            color = ForegroundMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                records.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "${subject.missedInt} class${if (subject.missedInt != 1) "es" else ""} missed overall",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Foreground
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Detailed date logs are still syncing from monthly records.",
                            fontSize = 12.sp,
                            color = ForegroundMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                else -> {
                    if (taggedHours > 0) {
                        GlassSubCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 14.dp,
                            backgroundColor = CyanAccent.copy(alpha = 0.08f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = String.format(
                                            Locale.US,
                                            "Portal %.1f%%  →  Corrected %.1f%%",
                                            officialPct,
                                            correctedPct
                                        ),
                                        fontSize = 12.5.sp,
                                        fontFamily = AppMonoFont,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = CyanAccent
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "+$taggedHours hr${if (taggedHours > 1) "s" else ""} tagged locally (${taggedRecords.size} session${if (taggedRecords.size > 1) "s" else ""})",
                                        fontSize = 11.sp,
                                        color = ForegroundMuted
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Row(
                                    modifier = Modifier
                                        .bouncyClickable {
                                            val copyText = buildString {
                                                appendLine("${subject.subCode} - ${subject.subName}")
                                                appendLine(
                                                    String.format(
                                                        Locale.US,
                                                        "Official: %.1f%% (%d/%d) -> Corrected: %.1f%% (+%dh)",
                                                        officialPct,
                                                        officialAtt,
                                                        officialCond,
                                                        correctedPct,
                                                        taggedHours
                                                    )
                                                )
                                                appendLine()
                                                appendLine("Tagged Absences:")
                                                taggedRecords.forEach { r ->
                                                    val t = excusedTags[r.key] ?: return@forEach
                                                    val notePart = if (t.note.isNotBlank()) " — ${t.note}" else ""
                                                    appendLine("• ${r.dateStr} | Period ${r.period} (${r.hours}h) | ${t.category.label}$notePart")
                                                }
                                            }.trimEnd()
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            clipboard?.setPrimaryClip(
                                                ClipData.newPlainText("NMAMIT Tagged Absences", copyText)
                                            )
                                            Toast.makeText(
                                                context,
                                                "Copied ${taggedRecords.size} tagged session(s)",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                        .clip(PillShape)
                                        .background(Foreground.copy(alpha = 0.12f))
                                        .border(1.dp, GlassBorder, PillShape)
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Copy Log",
                                        tint = Foreground,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Copy",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Foreground
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    } else {
                        Text(
                            text = "Tag missed classes locally (Medical / Duty / Wrong Mark) to preview corrected % without altering portal data.",
                            fontSize = 11.sp,
                            color = ForegroundMuted,
                            lineHeight = 15.sp,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${records.size} absent session${if (records.size != 1) "s" else ""} found",
                            fontSize = 11.5.sp,
                            color = ForegroundMuted
                        )
                        Text(
                            text = "Tap View Day to inspect",
                            fontSize = 11.sp,
                            color = ForegroundMuted
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(
                            items = records,
                            key = { idx, rec -> "${rec.key}_$idx" },
                            contentType = { _, _ -> "absent_record" }
                        ) { _, rec ->
                            AbsentRecordRow(
                                rec = rec,
                                tag = excusedTags[rec.key],
                                onToggleTag = { category -> onToggleTag(rec, category) },
                                onUpdateNote = { note -> onUpdateNote(rec, note) },
                                onJumpToDate = { onJumpToDate(rec.dateStr) }
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun categoryAccentColor(category: ExcuseCategory): Color = when (category) {
    ExcuseCategory.MEDICAL -> CyanAccent
    ExcuseCategory.DUTY_EVENT -> Amber
    ExcuseCategory.WRONG_MARK -> Emerald
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AbsentRecordRow(
    rec: AbsentRecordItem,
    tag: ExcusedAbsenceTag?,
    onToggleTag: (ExcuseCategory) -> Unit,
    onUpdateNote: (String) -> Unit,
    onJumpToDate: () -> Unit
) {
    val dateDisplay = remember(rec.dateStr) {
        val parsed = runCatching { LocalDate.parse(rec.dateStr) }.getOrNull()
        parsed?.format(AbsentDateFormatter) ?: rec.dateStr
    }
    var isEditingNote by remember(rec.key) { mutableStateOf(false) }
    var noteDraft by remember(rec.key, tag?.note) { mutableStateOf(tag?.note.orEmpty()) }

    LaunchedEffect(tag == null) {
        if (tag == null) isEditingNote = false
    }

    val statusColor = tag?.let { categoryAccentColor(it.category) } ?: Rose
    val statusLabel = tag?.category?.label?.uppercase() ?: "ABSENT"

    GlassSubCard(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(statusColor.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = dateDisplay,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Foreground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = buildString {
                                append("Period ${rec.period} • ${rec.hours} hr${if (rec.hours > 1) "s" else ""}")
                                if (rec.teacher.isNotBlank()) append(" • ${rec.teacher}")
                            },
                            fontSize = 11.sp,
                            color = ForegroundMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(PillShape)
                            .background(statusColor.copy(alpha = 0.14f))
                            .border(1.dp, statusColor.copy(alpha = 0.28f), PillShape)
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = statusLabel,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                    }

                    Box(
                        modifier = Modifier
                            .bouncyClickable(onClick = onJumpToDate)
                            .clip(RoundedCornerShape(8.dp))
                            .background(CyanAccent.copy(alpha = 0.06f))
                            .border(1.dp, CyanAccent.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "View Day >",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = CyanAccent
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ExcuseCategory.entries.forEach { category ->
                    val isSelected = tag?.category == category
                    val accent = categoryAccentColor(category)
                    val chipBg by animateColorAsState(
                        targetValue = if (isSelected) accent.copy(alpha = 0.16f) else GlassSubCardBg,
                        animationSpec = tween(160),
                        label = "tagBg"
                    )
                    val chipBorder by animateColorAsState(
                        targetValue = if (isSelected) accent.copy(alpha = 0.45f) else GlassBorder,
                        animationSpec = tween(160),
                        label = "tagBorder"
                    )
                    val chipText by animateColorAsState(
                        targetValue = if (isSelected) accent else ForegroundMuted,
                        animationSpec = tween(160),
                        label = "tagText"
                    )

                    Box(
                        modifier = Modifier
                            .bouncyClickable { onToggleTag(category) }
                            .clip(PillShape)
                            .background(chipBg)
                            .border(1.dp, chipBorder, PillShape)
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = category.label,
                            fontSize = 10.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = chipText
                        )
                    }
                }

                if (tag != null && !isEditingNote) {
                    Row(
                        modifier = Modifier
                            .bouncyClickable {
                                noteDraft = tag.note
                                isEditingNote = true
                            }
                            .clip(PillShape)
                            .background(GlassSubCardBg)
                            .border(1.dp, GlassBorder, PillShape)
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            tint = ForegroundMuted,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = if (tag.note.isBlank()) "Add note" else "Edit note",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = ForegroundMuted
                        )
                    }
                }
            }

            if (tag != null && !isEditingNote && tag.note.isNotBlank()) {
                Text(
                    text = "Note: ${tag.note}",
                    fontSize = 11.sp,
                    color = Foreground.copy(alpha = 0.88f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.04f))
                        .bouncyClickable {
                            noteDraft = tag.note
                            isEditingNote = true
                        }
                        .padding(horizontal = 9.dp, vertical = 6.dp)
                )
            }

            if (tag != null && isEditingNote) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GlassInputField(
                        value = noteDraft,
                        onValueChange = { if (it.length <= 120) noteDraft = it },
                        placeholder = "Optional note (e.g. clinic slip, event)...",
                        height = 36.dp,
                        cornerRadius = 10.dp,
                        textStyle = TextStyle(color = Foreground, fontSize = 12.sp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                onUpdateNote(noteDraft)
                                isEditingNote = false
                            }
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .bouncyClickable {
                                onUpdateNote(noteDraft)
                                isEditingNote = false
                            }
                            .clip(CircleShape)
                            .background(EmeraldBg)
                            .border(1.dp, EmeraldBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Save Note",
                            tint = Emerald,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .bouncyClickable {
                                noteDraft = tag.note
                                isEditingNote = false
                            }
                            .clip(CircleShape)
                            .background(GlassSubCardBg)
                            .border(1.dp, GlassBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Cancel",
                            tint = ForegroundMuted,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}
