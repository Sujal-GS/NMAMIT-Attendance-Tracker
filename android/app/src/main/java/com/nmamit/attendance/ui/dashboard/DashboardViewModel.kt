package com.nmamit.attendance.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nmamit.attendance.data.model.*
import com.nmamit.attendance.data.repository.AttendanceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

enum class DashboardTab(val title: String, val badge: String) {
    CALENDAR("Calendar", "Day Log"),
    SUBJECT_PLANNER("Subject Planner", "85% Goal"),
    ACTIVITY_MATRIX("Activity Matrix", "Streaks"),
    IA_MARKS("IA Marks", "CIE")
}

enum class PlannerSortOption(val label: String) {
    DEFAULT("Default"),
    LOWEST_PCT("Lowest %"),
    LEAST_BUFFER("Least Buffer")
}

data class SimDelta(
    val extraAttended: Int = 0,
    val extraConducted: Int = 0
)

data class AbsentRecordItem(
    val key: String,
    val subCode: String,
    val dateStr: String,
    val period: String,
    val hours: Int,
    val teacher: String
)

data class DayBarStat(
    val label: String,
    val attended: Int,
    val conducted: Int,
    val percentage: Int? // null if 0 conducted
)

data class TimetableSlot(
    val period: String,
    val subCode: String,
    val subName: String,
    val hours: Int,
    val teacher: String
)

data class SemesterWindow(
    val startYear: Int,
    val startMonth: Int,
    val endYear: Int,
    val endMonth: Int,
    val startDate: LocalDate,
    val endDate: LocalDate
)

fun resolveSemesterWindow(today: LocalDate, term: SemesterTerm): SemesterWindow {
    val effectiveTerm = when (term) {
        SemesterTerm.AUTO -> if (today.monthValue in 1..6) SemesterTerm.EVEN else SemesterTerm.ODD
        else -> term
    }
    return when (effectiveTerm) {
        SemesterTerm.EVEN -> {
            val yr = today.year
            val start = LocalDate.of(yr, 1, 1)
            val end = if (today.monthValue <= 6) today else LocalDate.of(yr, 6, 30)
            SemesterWindow(
                startYear = yr,
                startMonth = 1,
                endYear = yr,
                endMonth = end.monthValue,
                startDate = start,
                endDate = end
            )
        }
        else -> {
            val yr = if (today.monthValue < 7) today.year - 1 else today.year
            val start = LocalDate.of(yr, 8, 1)
            val end = if (today.year == yr && today.monthValue >= 7) today else LocalDate.of(yr, 12, 31)
            SemesterWindow(
                startYear = yr,
                startMonth = 8,
                endYear = yr,
                endMonth = end.monthValue,
                startDate = start,
                endDate = end
            )
        }
    }
}

data class DashboardUiState(
    val activeTab: DashboardTab = DashboardTab.CALENDAR,
    val studentInfo: StudentInfo? = null,
    val isDemo: Boolean = false,
    val sessionExpired: Boolean = false,
    val lastSyncedAtMs: Long? = null,
    val isShowingCachedData: Boolean = false,
    val shortageAlertsEnabled: Boolean = false,

    // Summary & Subject Planner
    val subjects: List<SubjectAttendanceDto> = emptyList(),
    val targetPercent: Int = 85,
    val searchQuery: String = "",
    val plannerSort: PlannerSortOption = PlannerSortOption.DEFAULT,
    val plannerFilterBelowTarget: Boolean = false,
    val perSubjectSim: Map<String, SimDelta> = emptyMap(),
    val excusedTags: Map<String, ExcusedAbsenceTag> = emptyMap(),
    val excusedHoursBySubject: Map<String, Int> = emptyMap(),
    val isSummaryLoading: Boolean = false,
    val summaryError: String? = null,

    // What-If Sandbox Simulator
    val simScope: String = "AGGREGATE",
    val simExtraAttend: Int = 0,
    val simExtraBunk: Int = 0,

    // Calendar, Daily Timetable & Auto-Inferred Weekly Timetable
    val calYear: Int = LocalDate.now().year,
    val calMonth: Int = LocalDate.now().monthValue,
    val selectedDate: String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE),
    val monthDataMap: Map<String, Map<String, DayAttendanceSummary>> = emptyMap(),
    val selectedDayClasses: List<DailyClassRecord> = emptyList(),
    val weeklyTimetable: Map<DayOfWeek, List<TimetableSlot>> = emptyMap(),
    val isCalendarLoading: Boolean = false,
    val isDailyLoading: Boolean = false,

    // Activity Matrix (Heatmap & Smart Insights)
    val semesterData: Map<String, DayAttendanceSummary> = emptyMap(),
    val semesterTerm: SemesterTerm = SemesterTerm.AUTO,
    val heatmapSubjectFilter: String = "ALL",
    val isHeatmapLoading: Boolean = false,
    val streaks: Triple<Int, Int, Int> = Triple(0, 0, 0),
    val weeklyPattern: List<DayBarStat> = emptyList(),
    val monthlyTrend: List<DayBarStat> = emptyList(),

    // IA Marks (CIE) & SGPA Predictor
    val iaMarks: List<IAMarkItem> = emptyList(),
    val courseCredits: Map<String, Int> = emptyMap(),
    val isIaLoading: Boolean = false,
    val iaError: String? = null,

    // Modals
    val absentModalSubject: SubjectAttendanceDto? = null,
    val absentModalRecords: List<AbsentRecordItem> = emptyList()
)

class DashboardViewModel(
    private val repository: AttendanceRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()
    private var insightsJob: Job? = null
    private var snapshotSaveJob: Job? = null

    init {
        viewModelScope.launch {
            repository.studentInfoFlow.collect { info ->
                _uiState.value = _uiState.value.copy(studentInfo = info)
            }
        }
        viewModelScope.launch {
            repository.isDemoFlow.collect { demo ->
                _uiState.value = _uiState.value.copy(isDemo = demo)
            }
        }
        viewModelScope.launch {
            repository.excusedTagsFlow.collect { tags ->
                _uiState.value = _uiState.value.copy(excusedTags = tags)
                recomputeExcusedHours()
            }
        }
        viewModelScope.launch {
            repository.courseCreditsFlow.collect { credits ->
                _uiState.value = _uiState.value.copy(courseCredits = credits)
            }
        }
        viewModelScope.launch {
            repository.shortageAlertsEnabledFlow.collect { enabled ->
                _uiState.value = _uiState.value.copy(shortageAlertsEnabled = enabled)
            }
        }
    }

    fun selectTab(tab: DashboardTab) {
        _uiState.value = _uiState.value.copy(activeTab = tab)
    }

    fun loadAllInitialData() {
        val now = LocalDate.now()
        val todayStr = now.format(DateTimeFormatter.ISO_LOCAL_DATE)
        val ymKey = "%04d-%02d".format(now.year, now.monthValue)
        _uiState.value = _uiState.value.copy(
            sessionExpired = false,
            calYear = now.year,
            calMonth = now.monthValue,
            selectedDate = todayStr
        )

        viewModelScope.launch {
            val snap = repository.loadOfflineSnapshot()
            if (snap != null) {
                val cur = _uiState.value
                val mergedMonths = snap.monthDataMap.toMutableMap().apply { putAll(cur.monthDataMap) }
                val mergedSem = snap.semesterData.toMutableMap().apply { putAll(cur.semesterData) }
                val cachedDay = mergedMonths[ymKey]?.get(cur.selectedDate)?.classes
                    ?: mergedSem[cur.selectedDate]?.classes
                _uiState.value = cur.copy(
                    subjects = if (cur.subjects.isEmpty()) snap.subjects else cur.subjects,
                    iaMarks = if (cur.iaMarks.isEmpty()) snap.iaMarks else cur.iaMarks,
                    monthDataMap = mergedMonths,
                    semesterData = mergedSem,
                    selectedDayClasses = if (cur.selectedDayClasses.isEmpty() && cachedDay != null) cachedDay else cur.selectedDayClasses,
                    lastSyncedAtMs = cur.lastSyncedAtMs ?: snap.lastSyncedAtMs,
                    isShowingCachedData = cur.lastSyncedAtMs == null
                )
                scheduleInsightsRecompute()
                recomputeExcusedHours()
            }

            loadAttendance()
            loadCalendarMonth(now.year, now.monthValue, forceRefresh = true)
            loadDailyClasses(todayStr)
            loadIaMarks()
            loadSemesterHeatmap(forceRefresh = false)
        }
    }

    fun syncAllData() {
        val state = _uiState.value
        repository.clearCache()
        _uiState.value = state.copy(
            perSubjectSim = emptyMap(),
            sessionExpired = false
        )
        loadAttendance()
        loadCalendarMonth(state.calYear, state.calMonth, forceRefresh = true)
        loadDailyClasses(state.selectedDate)
        loadIaMarks()
        loadSemesterHeatmap(forceRefresh = true)
    }

    private fun scheduleSnapshotSave() {
        snapshotSaveJob?.cancel()
        snapshotSaveJob = viewModelScope.launch {
            delay(450)
            val s = _uiState.value
            val syncedAt = s.lastSyncedAtMs ?: System.currentTimeMillis()
            repository.saveOfflineSnapshot(
                subjects = s.subjects,
                iaMarks = s.iaMarks,
                monthDataMap = s.monthDataMap,
                semesterData = s.semesterData,
                syncedAtMs = syncedAt
            )
        }
    }

    fun loadAttendance() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isSummaryLoading = true,
                summaryError = null,
                sessionExpired = false
            )
            when (val result = repository.getAttendanceSummary()) {
                is Resource.Success -> {
                    _uiState.value = _uiState.value.copy(
                        subjects = result.data,
                        isSummaryLoading = false,
                        sessionExpired = false,
                        lastSyncedAtMs = System.currentTimeMillis(),
                        isShowingCachedData = false
                    )
                    scheduleSnapshotSave()
                }
                is Resource.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isSummaryLoading = false,
                        summaryError = result.message,
                        sessionExpired = result.sessionExpired
                    )
                }
                Resource.Loading -> {}
            }
        }
    }

    // -----------------------------------------------------------------------
    // Calendar & Daily Breakdown
    // -----------------------------------------------------------------------
    fun prevMonth() {
        val state = _uiState.value
        val (newY, newM) = if (state.calMonth == 1) state.calYear - 1 to 12 else state.calYear to state.calMonth - 1
        val newDate = LocalDate.of(newY, newM, 1).format(DateTimeFormatter.ISO_LOCAL_DATE)
        _uiState.value = state.copy(calYear = newY, calMonth = newM, selectedDate = newDate)
        loadCalendarMonth(newY, newM)
        loadDailyClasses(newDate)
    }

    fun nextMonth() {
        val state = _uiState.value
        val (newY, newM) = if (state.calMonth == 12) state.calYear + 1 to 1 else state.calYear to state.calMonth + 1
        val newDate = LocalDate.of(newY, newM, 1).format(DateTimeFormatter.ISO_LOCAL_DATE)
        _uiState.value = state.copy(calYear = newY, calMonth = newM, selectedDate = newDate)
        loadCalendarMonth(newY, newM)
        loadDailyClasses(newDate)
    }

    fun goToday() {
        val now = LocalDate.now()
        val dateStr = now.format(DateTimeFormatter.ISO_LOCAL_DATE)
        _uiState.value = _uiState.value.copy(calYear = now.year, calMonth = now.monthValue, selectedDate = dateStr)
        loadCalendarMonth(now.year, now.monthValue)
        loadDailyClasses(dateStr)
    }

    fun selectDate(dateStr: String) {
        _uiState.value = _uiState.value.copy(selectedDate = dateStr)
        loadDailyClasses(dateStr)
    }

    fun jumpToDateInCalendar(dateStr: String) {
        val parsed = runCatching { LocalDate.parse(dateStr) }.getOrNull() ?: return
        _uiState.value = _uiState.value.copy(
            activeTab = DashboardTab.CALENDAR,
            calYear = parsed.year,
            calMonth = parsed.monthValue,
            selectedDate = dateStr,
            absentModalSubject = null
        )
        loadCalendarMonth(parsed.year, parsed.monthValue)
        loadDailyClasses(dateStr)
    }

    fun loadCalendarMonth(year: Int, month: Int, forceRefresh: Boolean = false) {
        val cacheKey = "%04d-%02d".format(year, month)
        val existing = _uiState.value.monthDataMap[cacheKey]
        if (!forceRefresh && existing != null) {
            updateSelectedDayFromCache(existing, _uiState.value.selectedDate)
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isCalendarLoading = true)
            when (val res = repository.getMonthAttendance(year, month)) {
                is Resource.Success -> {
                    val updatedMonths = _uiState.value.monthDataMap.toMutableMap()
                    updatedMonths[cacheKey] = res.data
                    val updatedSemester = _uiState.value.semesterData.toMutableMap()
                    updatedSemester.putAll(res.data)
                    _uiState.value = _uiState.value.copy(
                        monthDataMap = updatedMonths,
                        semesterData = updatedSemester,
                        isCalendarLoading = false,
                        lastSyncedAtMs = System.currentTimeMillis(),
                        isShowingCachedData = false
                    )
                    updateSelectedDayFromCache(res.data, _uiState.value.selectedDate)
                    scheduleInsightsRecompute()
                    recomputeExcusedHours()
                    scheduleSnapshotSave()
                }
                is Resource.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isCalendarLoading = false,
                        sessionExpired = res.sessionExpired || _uiState.value.sessionExpired
                    )
                }
                Resource.Loading -> {}
            }
        }
    }

    private fun updateSelectedDayFromCache(monthMap: Map<String, DayAttendanceSummary>, dateStr: String) {
        val cachedClasses = monthMap[dateStr]?.classes
        if (cachedClasses != null) {
            _uiState.value = _uiState.value.copy(selectedDayClasses = cachedClasses, isDailyLoading = false)
        }
    }

    fun loadDailyClasses(dateStr: String) {
        val ym = dateStr.take(7)
        val cached = _uiState.value.monthDataMap[ym]?.get(dateStr)?.classes
            ?: _uiState.value.semesterData[dateStr]?.classes
        if (cached != null) {
            _uiState.value = _uiState.value.copy(selectedDayClasses = cached, isDailyLoading = false)
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isDailyLoading = true)
            when (val res = repository.getDailyAttendance(dateStr)) {
                is Resource.Success -> {
                    _uiState.value = _uiState.value.copy(
                        selectedDayClasses = res.data,
                        isDailyLoading = false
                    )
                }
                is Resource.Error -> {
                    _uiState.value = _uiState.value.copy(
                        selectedDayClasses = emptyList(),
                        isDailyLoading = false,
                        sessionExpired = res.sessionExpired || _uiState.value.sessionExpired
                    )
                }
                Resource.Loading -> {}
            }
        }
    }

    // -----------------------------------------------------------------------
    // Subject Planner, Target & What-If Simulator
    // -----------------------------------------------------------------------
    fun setTargetPercent(target: Int) {
        _uiState.value = _uiState.value.copy(targetPercent = target)
    }

    fun setSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
    }

    fun setPlannerSort(sort: PlannerSortOption) {
        _uiState.value = _uiState.value.copy(plannerSort = sort)
    }

    fun togglePlannerFilterBelowTarget() {
        _uiState.value = _uiState.value.copy(
            plannerFilterBelowTarget = !_uiState.value.plannerFilterBelowTarget
        )
    }

    fun toggleAbsenceTag(record: AbsentRecordItem, category: ExcuseCategory) {
        val current = _uiState.value.excusedTags[record.key]
        val next = if (current?.category == category) {
            null
        } else {
            ExcusedAbsenceTag(category = category, note = current?.note.orEmpty())
        }
        viewModelScope.launch {
            repository.setExcusedAbsenceTag(record.key, next)
        }
    }

    fun updateAbsenceNote(record: AbsentRecordItem, note: String) {
        val trimmed = note.trim().take(120)
        val current = _uiState.value.excusedTags[record.key] ?: return
        val next = current.copy(note = trimmed)
        viewModelScope.launch {
            repository.setExcusedAbsenceTag(record.key, next)
        }
    }

    private fun cleanSubCode(code: String): String =
        code.replace(Regex("[^a-zA-Z0-9]"), "").lowercase()

    private fun absenceTagKey(subCode: String, dateStr: String, period: String): String =
        "${cleanSubCode(subCode)}|$dateStr|${period.trim().ifBlank { "1" }}"

    private fun recomputeExcusedHours() {
        val state = _uiState.value
        val tags = state.excusedTags
        if (tags.isEmpty()) {
            if (state.excusedHoursBySubject.isNotEmpty()) {
                _uiState.value = state.copy(excusedHoursBySubject = emptyMap())
            }
            return
        }
        val allDays = mutableMapOf<String, DayAttendanceSummary>()
        state.monthDataMap.values.forEach { month ->
            allDays.putAll(month)
        }
        allDays.putAll(state.semesterData)

        val bySubject = mutableMapOf<String, Int>()
        for ((dateStr, dayInfo) in allDays) {
            dayInfo.classes?.forEach { cls ->
                if (!cls.isPresent) {
                    val rawCode = cls.subCode.orEmpty()
                    val clean = cleanSubCode(rawCode)
                    if (clean.isNotEmpty()) {
                        val key = absenceTagKey(rawCode, dateStr, cls.period ?: "1")
                        if (tags.containsKey(key)) {
                            bySubject[clean] = (bySubject[clean] ?: 0) + cls.hoursCount
                        }
                    }
                }
            }
        }
        _uiState.value = state.copy(excusedHoursBySubject = bySubject)
    }

    fun simulateSubject(subCode: String, addAttended: Int, addConducted: Int) {
        val currentMap = _uiState.value.perSubjectSim.toMutableMap()
        val prev = currentMap[subCode] ?: SimDelta()
        currentMap[subCode] = SimDelta(
            extraAttended = prev.extraAttended + addAttended,
            extraConducted = prev.extraConducted + addConducted
        )
        _uiState.value = _uiState.value.copy(perSubjectSim = currentMap)
    }

    fun resetSubjectSimulation(subCode: String) {
        val currentMap = _uiState.value.perSubjectSim.toMutableMap()
        currentMap.remove(subCode)
        _uiState.value = _uiState.value.copy(perSubjectSim = currentMap)
    }

    fun setSimScope(scope: String) {
        _uiState.value = _uiState.value.copy(simScope = scope)
    }

    fun adjustSimAttend(delta: Int) {
        val next = (_uiState.value.simExtraAttend + delta).coerceAtLeast(0)
        _uiState.value = _uiState.value.copy(simExtraAttend = next)
    }

    fun adjustSimBunk(delta: Int) {
        val next = (_uiState.value.simExtraBunk + delta).coerceAtLeast(0)
        _uiState.value = _uiState.value.copy(simExtraBunk = next)
    }

    fun applySimPreset(attend: Int, bunk: Int) {
        _uiState.value = _uiState.value.copy(simExtraAttend = attend, simExtraBunk = bunk)
    }

    fun resetSimulator() {
        _uiState.value = _uiState.value.copy(simExtraAttend = 0, simExtraBunk = 0)
    }

    fun setCourseCredit(subCode: String, credits: Int) {
        val clean = cleanSubCode(subCode)
        if (clean.isBlank()) return
        viewModelScope.launch {
            repository.setCourseCredit(clean, credits.coerceIn(1, 5))
        }
    }

    fun setShortageAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setShortageAlertsEnabled(enabled)
        }
    }

    // -----------------------------------------------------------------------
    // Activity Matrix (Heatmap & Smart Insights)
    // -----------------------------------------------------------------------
    fun setHeatmapSubjectFilter(subCode: String) {
        _uiState.value = _uiState.value.copy(heatmapSubjectFilter = subCode)
        scheduleInsightsRecompute()
    }

    fun setSemesterTerm(term: SemesterTerm) {
        if (_uiState.value.semesterTerm == term) return
        _uiState.value = _uiState.value.copy(semesterTerm = term)
        scheduleInsightsRecompute()
        loadSemesterHeatmap(forceRefresh = false)
    }

    fun loadSemesterHeatmap(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isHeatmapLoading = true)
            val today = LocalDate.now()
            val window = resolveSemesterWindow(today, _uiState.value.semesterTerm)

            val monthsToFetch = mutableListOf<Pair<Int, Int>>()
            var y = window.startYear
            var m = window.startMonth
            while (y < window.endYear || (y == window.endYear && m <= window.endMonth)) {
                val key = "%04d-%02d".format(y, m)
                if (forceRefresh || !_uiState.value.monthDataMap.containsKey(key)) {
                    monthsToFetch.add(y to m)
                }
                m++
                if (m > 12) {
                    m = 1
                    y++
                }
            }

            val accumulatedMonths = mutableMapOf<String, Map<String, DayAttendanceSummary>>()
            val accumulatedSemester = mutableMapOf<String, DayAttendanceSummary>()

            // Fetch in chunks of 2 to avoid overwhelming the portal, then publish in one atomic state update
            for (chunk in monthsToFetch.chunked(2)) {
                val results = chunk.map { (yr, mo) ->
                    async {
                        Triple(yr, mo, repository.getMonthAttendance(yr, mo))
                    }
                }.awaitAll()

                for ((yr, mo, res) in results) {
                    if (res is Resource.Success) {
                        val key = "%04d-%02d".format(yr, mo)
                        accumulatedMonths[key] = res.data
                        accumulatedSemester.putAll(res.data)
                    }
                }
            }

            if (accumulatedMonths.isNotEmpty()) {
                val updatedMonths = _uiState.value.monthDataMap.toMutableMap().apply { putAll(accumulatedMonths) }
                val updatedSemester = _uiState.value.semesterData.toMutableMap().apply { putAll(accumulatedSemester) }
                _uiState.value = _uiState.value.copy(
                    monthDataMap = updatedMonths,
                    semesterData = updatedSemester,
                    isHeatmapLoading = false,
                    lastSyncedAtMs = System.currentTimeMillis(),
                    isShowingCachedData = false
                )
                scheduleInsightsRecompute()
                recomputeExcusedHours()
                scheduleSnapshotSave()
            } else {
                _uiState.value = _uiState.value.copy(isHeatmapLoading = false)
            }
        }
    }

    private fun scheduleInsightsRecompute() {
        val state = _uiState.value
        val snapshotData = state.semesterData
        val snapshotMonths = state.monthDataMap
        val snapshotFilter = state.heatmapSubjectFilter
        val snapshotTerm = state.semesterTerm
        insightsJob?.cancel()
        insightsJob = viewModelScope.launch {
            val computed = withContext(Dispatchers.Default) {
                val today = LocalDate.now()
                val window = resolveSemesterWindow(today, snapshotTerm)
                val startStr = window.startDate.format(DateTimeFormatter.ISO_LOCAL_DATE)
                val endStr = window.endDate.format(DateTimeFormatter.ISO_LOCAL_DATE)
                val scopedData = snapshotData.filterKeys { it in startStr..endStr }

                val streaks = computeStreaksFromData(scopedData, snapshotFilter, endStr)
                val weekly = computeWeeklyPatternFromData(scopedData)
                val monthly = computeMonthlyTrendFromData(scopedData)
                val timetable = computeWeeklyTimetableFromData(snapshotMonths, snapshotData)
                QuadInsights(streaks, weekly, monthly, timetable)
            }
            _uiState.value = _uiState.value.copy(
                streaks = computed.streaks,
                weeklyPattern = computed.weeklyPattern,
                monthlyTrend = computed.monthlyTrend,
                weeklyTimetable = computed.weeklyTimetable
            )
        }
    }

    // -----------------------------------------------------------------------
    // IA Marks (CIE)
    // -----------------------------------------------------------------------
    fun loadIaMarks() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isIaLoading = true, iaError = null)
            when (val res = repository.getIaMarks()) {
                is Resource.Success -> {
                    _uiState.value = _uiState.value.copy(
                        iaMarks = res.data,
                        isIaLoading = false,
                        lastSyncedAtMs = System.currentTimeMillis(),
                        isShowingCachedData = false
                    )
                    scheduleSnapshotSave()
                }
                is Resource.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isIaLoading = false,
                        iaError = res.message,
                        sessionExpired = res.sessionExpired || _uiState.value.sessionExpired
                    )
                }
                Resource.Loading -> {}
            }
        }
    }

    // -----------------------------------------------------------------------
    // Modals: Absent Dates
    // -----------------------------------------------------------------------
    fun openAbsentModal(subject: SubjectAttendanceDto) {
        val cleanTarget = cleanSubCode(subject.subCode)
        val allDays = mutableMapOf<String, DayAttendanceSummary>()
        _uiState.value.monthDataMap.values.forEach { month ->
            allDays.putAll(month)
        }
        allDays.putAll(_uiState.value.semesterData)

        val records = mutableListOf<AbsentRecordItem>()
        for ((dateStr, dayInfo) in allDays) {
            dayInfo.classes?.forEach { cls ->
                val cCode = cleanSubCode(cls.subCode.orEmpty())
                val isMatch = cCode == cleanTarget || cls.subCode?.trim() == subject.subCode.trim()
                if (isMatch && !cls.isPresent) {
                    val periodStr = cls.period ?: "1"
                    val recordCode = cls.subCode ?: subject.subCode
                    records.add(
                        AbsentRecordItem(
                            key = absenceTagKey(recordCode, dateStr, periodStr),
                            subCode = recordCode,
                            dateStr = dateStr,
                            period = periodStr,
                            hours = cls.hoursCount,
                            teacher = cls.teacherName.orEmpty()
                        )
                    )
                }
            }
        }
        records.sortByDescending { it.dateStr }
        _uiState.value = _uiState.value.copy(
            absentModalSubject = subject,
            absentModalRecords = records
        )
    }

    fun closeAbsentModal() {
        _uiState.value = _uiState.value.copy(
            absentModalSubject = null,
            absentModalRecords = emptyList()
        )
    }

    // -----------------------------------------------------------------------
    // Computed Helpers for Heatmap / Insights
    // -----------------------------------------------------------------------
    fun getFilteredDayStats(dateStr: String, filterSubCode: String): Pair<Int, Int> {
        return getFilteredDayStatsFromData(_uiState.value.semesterData, dateStr, filterSubCode)
    }

    private fun getFilteredDayStatsFromData(
        semesterData: Map<String, DayAttendanceSummary>,
        dateStr: String,
        filterSubCode: String
    ): Pair<Int, Int> {
        val raw = semesterData[dateStr] ?: return 0 to 0
        if (filterSubCode == "ALL") {
            return raw.attended to raw.conducted
        }
        var att = 0
        var cond = 0
        raw.classes.orEmpty()
            .filter { (it.subCode ?: "") == filterSubCode }
            .forEach { cls ->
                val h = cls.hoursCount
                cond += h
                if (cls.isPresent) att += h
            }
        return att to cond
    }

    private fun computeStreaksFromData(
        semesterData: Map<String, DayAttendanceSummary>,
        filterSubCode: String = "ALL",
        endDateStr: String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
    ): Triple<Int, Int, Int> {
        val sortedDates = semesterData.keys.filter { it <= endDateStr }.sorted()

        var bestStreak = 0
        var tempStreak = 0
        var flawlessDays = 0

        for (dateStr in sortedDates) {
            val (att, cond) = getFilteredDayStatsFromData(semesterData, dateStr, filterSubCode)
            if (cond > 0) {
                if (att == cond) flawlessDays++
                if (att.toDouble() / cond >= 0.75) {
                    tempStreak++
                    if (tempStreak > bestStreak) bestStreak = tempStreak
                } else {
                    tempStreak = 0
                }
            }
        }

        var activeStreak = 0
        for (dateStr in sortedDates.reversed()) {
            val (att, cond) = getFilteredDayStatsFromData(semesterData, dateStr, filterSubCode)
            if (cond > 0) {
                if (att.toDouble() / cond >= 0.75) activeStreak++ else break
            }
        }
        return Triple(activeStreak, bestStreak, flawlessDays)
    }

    private fun computeWeeklyPatternFromData(
        semesterData: Map<String, DayAttendanceSummary>
    ): List<DayBarStat> {
        val days = listOf(
            DayOfWeek.MONDAY to "Mon",
            DayOfWeek.TUESDAY to "Tue",
            DayOfWeek.WEDNESDAY to "Wed",
            DayOfWeek.THURSDAY to "Thu",
            DayOfWeek.FRIDAY to "Fri",
            DayOfWeek.SATURDAY to "Sat"
        )
        val totals = days.associate { it.first to intArrayOf(0, 0) }
        for ((dateStr, info) in semesterData) {
            val date = runCatching { LocalDate.parse(dateStr) }.getOrNull() ?: continue
            val arr = totals[date.dayOfWeek] ?: continue
            if (info.conducted > 0) {
                arr[0] += info.attended
                arr[1] += info.conducted
            }
        }
        return days.map { (dow, label) ->
            val arr = totals[dow]!!
            val pct = if (arr[1] > 0) ((arr[0].toDouble() / arr[1]) * 100.0).roundToInt() else null
            DayBarStat(label = label, attended = arr[0], conducted = arr[1], percentage = pct)
        }
    }

    private fun computeMonthlyTrendFromData(
        semesterData: Map<String, DayAttendanceSummary>
    ): List<DayBarStat> {
        val monthMap = sortedMapOf<String, IntArray>()
        for ((dateStr, info) in semesterData) {
            val ym = dateStr.take(7)
            val arr = monthMap.getOrPut(ym) { intArrayOf(0, 0) }
            arr[0] += info.attended
            arr[1] += info.conducted
        }
        val active = monthMap.entries.filter { it.value[1] > 0 }
        val toShow = (if (active.isNotEmpty()) active else monthMap.entries.toList()).takeLast(6)
        val monthNames = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        return toShow.map { (ym, arr) ->
            val mIdx = ym.substring(5, 7).toIntOrNull()?.minus(1)?.coerceIn(0, 11) ?: 0
            val pct = if (arr[1] > 0) ((arr[0].toDouble() / arr[1]) * 100.0).roundToInt() else null
            DayBarStat(label = monthNames[mIdx], attended = arr[0], conducted = arr[1], percentage = pct)
        }
    }

    private fun computeWeeklyTimetableFromData(
        monthDataMap: Map<String, Map<String, DayAttendanceSummary>>,
        semesterData: Map<String, DayAttendanceSummary>
    ): Map<DayOfWeek, List<TimetableSlot>> {
        val allDays = sortedMapOf<String, DayAttendanceSummary>()
        monthDataMap.values.forEach { month -> allDays.putAll(month) }
        allDays.putAll(semesterData)

        // Most recent non-empty classes on a given weekday define the active slot per period
        val perDaySlots = mutableMapOf<DayOfWeek, MutableMap<String, TimetableSlot>>()
        for ((dateStr, summary) in allDays) {
            val classes = summary.classes
            if (classes.isNullOrEmpty()) continue
            val dow = runCatching { LocalDate.parse(dateStr).dayOfWeek }.getOrNull() ?: continue
            if (dow == DayOfWeek.SUNDAY) continue
            val dayMap = perDaySlots.getOrPut(dow) { mutableMapOf() }
            classes.forEachIndexed { idx, cls ->
                val period = cls.period?.trim()?.ifBlank { "${idx + 1}" } ?: "${idx + 1}"
                val code = cls.subCode?.trim().orEmpty()
                val name = cls.subName?.trim().orEmpty()
                if (code.isNotBlank() || name.isNotBlank()) {
                    dayMap[period] = TimetableSlot(
                        period = period,
                        subCode = code.ifBlank { "SUB" },
                        subName = name.ifBlank { code.ifBlank { "Course" } },
                        hours = cls.hoursCount,
                        teacher = cls.teacherName.orEmpty().trim()
                    )
                }
            }
        }

        val orderedDays = listOf(
            DayOfWeek.MONDAY,
            DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY,
            DayOfWeek.THURSDAY,
            DayOfWeek.FRIDAY,
            DayOfWeek.SATURDAY
        )
        val result = linkedMapOf<DayOfWeek, List<TimetableSlot>>()
        for (dow in orderedDays) {
            val map = perDaySlots[dow] ?: continue
            val sorted = map.values.sortedWith(
                compareBy<TimetableSlot> { it.period.toIntOrNull() ?: Int.MAX_VALUE }.thenBy { it.period }
            )
            if (sorted.isNotEmpty()) {
                result[dow] = sorted
            }
        }
        return result
    }

    private data class QuadInsights(
        val streaks: Triple<Int, Int, Int>,
        val weeklyPattern: List<DayBarStat>,
        val monthlyTrend: List<DayBarStat>,
        val weeklyTimetable: Map<DayOfWeek, List<TimetableSlot>>
    )

    fun resetState() {
        snapshotSaveJob?.cancel()
        insightsJob?.cancel()
        _uiState.value = DashboardUiState()
    }
}
