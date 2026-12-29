package com.josegarcia.appgym.ui.home

import android.app.Application
import androidx.annotation.NonNull
import androidx.compose.runtime.Immutable
import androidx.lifecycle.*
import com.josegarcia.appgym.data.database.AppDatabase
import com.josegarcia.appgym.data.models.RoutineVolumeEntry
import com.josegarcia.appgym.data.queries.*
import com.josegarcia.appgym.data.tables.*
import java.text.SimpleDateFormat
import java.util.*

class HomeViewModel(@NonNull application: Application) : AndroidViewModel(application) {

    private val routineDao: RoutineDao
    private val workoutDao: WorkoutDao
    private val activeRoutines: LiveData<List<Routine>>
    private val activeSplit: LiveData<Split?>
    private val lastWeight: LiveData<BodyWeightLog?>
    private val weeklyVolume = MutableLiveData<List<RoutineVolumeEntry>>()
    private val heatmapData = MutableLiveData<HeatmapResult>()
    private val isHomeReady = MediatorLiveData<Boolean>().apply { value = false }
    private val yearlyFrequency = MutableLiveData<List<YearlyHeatmap>>()
    private val sessions = MutableLiveData<List<WorkoutSession>>()
    private val historyUiItems = MutableLiveData<List<HistorySessionUi>>()
    private val routineNames = MutableLiveData<List<String>>()
    private val sessionSummaries = MutableLiveData<Map<Long, SessionSummary>>()
    private val sessionSets = MutableLiveData<List<ExerciseSet>>()
    private val sessionDetailState = MutableLiveData(SessionDetailState())

    @Volatile
    private var activeDetailSessionId: Long = -1L

    @Immutable
    data class SessionDetailState(
        val sessionId: Long = -1L,
        val isLoading: Boolean = false,
        val sets: List<ExerciseSet> = emptyList()
    )

    @Immutable
    data class HistorySessionUi(
        val session: WorkoutSession,
        val day: String,
        val month: String,
        val fullDate: String,
        val isCurrentWeek: Boolean
    )

    class SessionSummary(
        @JvmField var setsCount: Int,
        @JvmField var exercisesCount: Int,
        @JvmField var totalVolume: Double
    )

    class HeatmapResult(@JvmField var weeks: List<WeekData>) {
        // List of Weeks. Each Week is a List<Boolean> of 7 days (Mon-Sun).
        // Actually, logic is List of Boolean status for sequential days.
        // Or we structure it as List<List<DayStatus>>?
        // Let's stick to flat list or structure it for the adapter.
        // Prompt asks for 7 days vertical (rows) x N weeks horizontal (cols).
        // So we should return data organized by weeks?
        // Or flat list and let adapter handle grid?
        // A Horizontal RecyclerView with a Vertical LinearLayout per item (Week) is best for infinite scroll.
        // So we need List<WeekData>.
    }

    class WeekData {
        @JvmField
        var days: MutableList<DayStatus> = ArrayList()
    }

    @Immutable
    data class YearDayCell(
        val dateMillis: Long,
        val active: Boolean,
        val routineNames: String = ""
    )

    @Immutable
    data class QuarterHeatmapData(
        val quarterIndex: Int,
        val label: String,
        val activeDaysCount: Int,
        val monthStartColumns: List<Pair<Int, String>>,
        val weeks: List<List<YearDayCell?>>
    )

    @Immutable
    data class MonthCalendarData(
        val monthIndex: Int,
        val monthName: String,
        val shortName: String,
        val activeDaysCount: Int,
        val weeks: List<List<YearDayCell?>>
    )

    @Immutable
    data class YearlyHeatmap(
        val year: Int,
        val totalActiveDays: Int,
        val weeklyAverage: Float,
        val monthStartColumns: List<Pair<Int, String>>,
        val weeks: List<List<YearDayCell?>>,
        val quarters: List<QuarterHeatmapData>,
        val months: List<MonthCalendarData>
    )

    class DayStatus(@JvmField var date: Long, @JvmField var active: Boolean)

    init {
        val db = AppDatabase.getDatabase(application)
        routineDao = db.routineDao()
        workoutDao = db.workoutDao()
        val splitDao = db.splitDao()

        lastWeight = db.bodyWeightDao().getLastLog()

        activeSplit = splitDao.getActiveSplit()

        // Use switchMap to dynamically load routines based on Active Split
        activeRoutines = activeSplit.switchMap { split ->
            if (split == null) {
                getDefaultRoutines() // Or empty
            } else {
                routineDao.getRoutinesForSplit(split.id)
            }
        }

        var volumeReady = false
        var heatmapReady = false
        var weightReady = false
        fun updateReady() {
            if (volumeReady && heatmapReady && weightReady && isHomeReady.value != true) {
                isHomeReady.value = true
            }
        }
        isHomeReady.addSource(weeklyVolume) { volumeReady = true; updateReady() }
        isHomeReady.addSource(heatmapData) { heatmapReady = true; updateReady() }
        isHomeReady.addSource(lastWeight) { weightReady = true; updateReady() }

        // Precargar datos en segundo plano al iniciar la app para que
        // cambiar entre Inicio, Entrenar e Historial sea instantáneo.
        loadWeeklyVolume()
        loadHeatmap(13)
        loadHistory()
    }

    fun isHomeReady(): LiveData<Boolean> = isHomeReady

    fun getActiveRoutines(): LiveData<List<Routine>> = activeRoutines

    fun getActiveSplit(): LiveData<Split?> = activeSplit

    fun getLastWeight(): LiveData<BodyWeightLog?> = lastWeight

    fun getWeeklyVolume(): LiveData<List<RoutineVolumeEntry>> = weeklyVolume

    fun getHeatmapData(): LiveData<HeatmapResult> = heatmapData

    fun getYearlyFrequency(): LiveData<List<YearlyHeatmap>> = yearlyFrequency

    fun getSessions(): LiveData<List<WorkoutSession>> = sessions

    fun getHistoryUiItems(): LiveData<List<HistorySessionUi>> = historyUiItems

    fun getRoutineNames(): LiveData<List<String>> = routineNames

    fun getSessionSummaries(): LiveData<Map<Long, SessionSummary>> = sessionSummaries

    fun getSessionSets(): LiveData<List<ExerciseSet>> = sessionSets

    fun getSessionDetailState(): LiveData<SessionDetailState> = sessionDetailState

    fun loadHistory() {
        AppDatabase.databaseWriteExecutor.execute {
            queryAndPostHistory()
        }
    }

    fun deleteSession(session: WorkoutSession) {
        AppDatabase.databaseWriteExecutor.execute {
            workoutDao.deleteSession(session)
            queryAndPostHistory()
            if (yearlyFrequency.value != null) {
                queryAndPostYearlyFrequency()
            }
        }
    }

    fun loadSessionSets(sessionId: Long) {
        activeDetailSessionId = sessionId
        sessionSets.value = emptyList()
        sessionDetailState.value = SessionDetailState(
            sessionId = sessionId,
            isLoading = true,
            sets = emptyList()
        )
        AppDatabase.databaseWriteExecutor.execute {
            val sets = workoutDao.getSetsForSession(sessionId)
            if (activeDetailSessionId == sessionId) {
                sessionSets.postValue(sets)
                sessionDetailState.postValue(
                    SessionDetailState(
                        sessionId = sessionId,
                        isLoading = false,
                        sets = sets
                    )
                )
            }
        }
    }

    fun clearSessionDetail() {
        activeDetailSessionId = -1L
        sessionDetailState.value = SessionDetailState()
    }

    private fun queryAndPostHistory() {
        val allSessions = workoutDao.getAllSessions()
        if (sessions.value != allSessions) {
            sessions.postValue(allSessions)
        }

        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            val currentDoW = get(Calendar.DAY_OF_WEEK)
            val daysFromMonday = (currentDoW - Calendar.MONDAY + 7) % 7
            add(Calendar.DAY_OF_YEAR, -daysFromMonday)
        }
        val startOfWeek = cal.timeInMillis
        cal.add(Calendar.DAY_OF_YEAR, 7)
        val endOfWeek = cal.timeInMillis

        val locale = Locale.getDefault()
        val dayFmt = SimpleDateFormat("dd", locale)
        val monthFmt = SimpleDateFormat("MMM", locale)
        val fullFmt = SimpleDateFormat("EEEE, d MMMM yyyy", locale)

        val uiItems = allSessions.map { session ->
            val date = Date(session.date)
            HistorySessionUi(
                session = session,
                day = dayFmt.format(date),
                month = monthFmt.format(date).uppercase(locale),
                fullDate = fullFmt.format(date),
                isCurrentWeek = session.date in startOfWeek until endOfWeek
            )
        }
        if (historyUiItems.value != uiItems) {
            historyUiItems.postValue(uiItems)
        }
    }

    fun loadWeeklyVolume() {
        AppDatabase.databaseWriteExecutor.execute {
            val cal = Calendar.getInstance()
            // Start of week (Monday)
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val currentDoW = cal.get(Calendar.DAY_OF_WEEK)
            val daysFromMonday = (currentDoW - Calendar.MONDAY + 7) % 7
            cal.add(Calendar.DAY_OF_YEAR, -daysFromMonday)
            val start = cal.timeInMillis

            // End of week
            cal.add(Calendar.DAY_OF_YEAR, 7)
            val end = cal.timeInMillis

            val data = workoutDao.getVolumeByRoutine(start, end)
            if (weeklyVolume.value != data) {
                weeklyVolume.postValue(data)
            }
        }
    }

    fun loadHeatmap(weeksCount: Int) { // Now accepts weeks count
        AppDatabase.databaseWriteExecutor.execute {
            val cal = Calendar.getInstance()

            // Align to current week end or start?
            // "al acabar una semana, automaticamente aparezca una nueva columna"
            // Usually we show current week as the last column.

            // Find start of current week (Monday)
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)

            // Go to Monday of current week
            while (cal.get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) {
                cal.add(Calendar.DAY_OF_YEAR, -1)
            }

            // Now cal is this Monday.
            // We want to show N previous weeks? Or just current?
            // "aparezca una nueva columna correspondiente a la nueva semana" implies history.
            // Let's load 12 weeks (~3 months) history + current week if needed.

            val currentMonday = cal.timeInMillis

            // Go back N weeks
            cal.add(Calendar.WEEK_OF_YEAR, -(weeksCount - 1))
            val startDate = cal.timeInMillis

            // End date is changing (today or end of this week?)
            // We query ranges.

            val weeks = ArrayList<WeekData>()
            val iterator = Calendar.getInstance()
            iterator.timeInMillis = startDate

            // Fetch all sessions in range efficiently?
            // Or just query days? Querying range is better.
            val endCal = Calendar.getInstance()
            endCal.timeInMillis = currentMonday
            endCal.add(Calendar.DAY_OF_YEAR, 7) // End of this week
            val endDate = endCal.timeInMillis

            // Optimized Query: Only fetch dates (Long), not full objects
            val activeDates = workoutDao.getSessionDatesInRange(startDate, endDate)

            val activeDays = HashSet<Long>()
            for (dateTimestamp in activeDates) {
                val c = Calendar.getInstance()
                c.timeInMillis = dateTimestamp
                c.set(Calendar.HOUR_OF_DAY, 0)
                c.set(Calendar.MINUTE, 0)
                c.set(Calendar.SECOND, 0)
                c.set(Calendar.MILLISECOND, 0)
                activeDays.add(c.timeInMillis)
            }

            for (w in 0 until weeksCount) {
                val week = WeekData()
                for (d in 0 until 7) {
                    val t = iterator.timeInMillis
                    val active = activeDays.contains(t)
                    week.days.add(DayStatus(t, active))
                    iterator.add(Calendar.DAY_OF_YEAR, 1)
                }
                weeks.add(week)
            }

            heatmapData.postValue(HeatmapResult(weeks))
        }
    }

    fun loadYearlyFrequency() {
        AppDatabase.databaseWriteExecutor.execute {
            queryAndPostYearlyFrequency()
        }
    }

    private fun queryAndPostYearlyFrequency() {
        val result = buildYearlyHeatmaps(workoutDao.getAllSessions())
        if (yearlyFrequency.value != result) {
            yearlyFrequency.postValue(result)
        }
    }

    private fun getDefaultRoutines(): LiveData<List<Routine>> {
        return routineDao.getAllRoutines() // Fallback if no split logic active yet
    }
}

internal fun buildYearlyHeatmaps(
    allSessions: List<WorkoutSession>,
    todayCal: Calendar = Calendar.getInstance()
): List<HomeViewModel.YearlyHeatmap> {
    val sessionsByYear = HashMap<Int, HashMap<Int, LinkedHashSet<String>>>()
    val cal = Calendar.getInstance()
    for (session in allSessions) {
        cal.timeInMillis = session.date
        val year = cal.get(Calendar.YEAR)
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        val routineSet = sessionsByYear
            .getOrPut(year) { HashMap() }
            .getOrPut(dayOfYear) { LinkedHashSet() }
        val name = session.routineName?.trim().orEmpty()
        if (name.isNotEmpty()) {
            routineSet.add(name)
        }
    }

    val currentYear = todayCal.get(Calendar.YEAR)
    val todayDayOfYear = todayCal.get(Calendar.DAY_OF_YEAR)

    val monthShortLabels = listOf(
        "Ene", "Feb", "Mar", "Abr", "May", "Jun",
        "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"
    )
    val monthFullLabels = listOf(
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    )
    val quarterLabels = listOf("Ene – Mar", "Abr – Jun", "Jul – Sep", "Oct – Dic")

    return sessionsByYear.keys.sortedDescending().map { year ->
        val activeDaysMap = sessionsByYear[year].orEmpty()
        val jan1 = Calendar.getInstance().apply {
            clear()
            set(year, Calendar.JANUARY, 1, 0, 0, 0)
        }
        val startRow = (jan1.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7
        val daysInYear = jan1.getActualMaximum(Calendar.DAY_OF_YEAR)
        val totalCols = (startRow + daysInYear + 6) / 7

        val endDay = if (year == currentYear) todayDayOfYear else daysInYear
        val firstDay = activeDaysMap.keys.minOrNull() ?: 1
        val spanDays = (endDay - minOf(firstDay, endDay) + 1).coerceAtLeast(7)
        val weeklyAverage = activeDaysMap.size / (spanDays / 7f)

        val columns = MutableList(totalCols) { MutableList<HomeViewModel.YearDayCell?>(7) { null } }
        val monthStarts = ArrayList<Pair<Int, String>>(12)

        val cursor = jan1.clone() as Calendar
        for (d in 1..daysInYear) {
            val offset = startRow + (d - 1)
            val col = offset / 7
            val row = offset % 7
            if (cursor.get(Calendar.DAY_OF_MONTH) == 1) {
                val monthIdx = cursor.get(Calendar.MONTH)
                monthStarts.add(col to monthShortLabels[monthIdx])
            }
            val routines = activeDaysMap[d]
            columns[col][row] = HomeViewModel.YearDayCell(
                dateMillis = cursor.timeInMillis,
                active = routines != null,
                routineNames = routines?.joinToString(", ").orEmpty()
            )
            cursor.add(Calendar.DAY_OF_YEAR, 1)
        }

        val quarters = (0 until 4).map { qIdx ->
            val startMonth = qIdx * 3
            val qStart = Calendar.getInstance().apply {
                clear()
                set(year, startMonth, 1, 0, 0, 0)
            }
            val qEnd = Calendar.getInstance().apply {
                clear()
                set(year, startMonth + 3, 1, 0, 0, 0)
            }
            val qStartRow = (qStart.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7
            val qDays = ((qEnd.timeInMillis - qStart.timeInMillis) / (24L * 60 * 60 * 1000)).toInt()
                .coerceAtLeast(1)
            val qCols = (qStartRow + qDays + 6) / 7
            val qColumns = MutableList(qCols) { MutableList<HomeViewModel.YearDayCell?>(7) { null } }
            val qMonthStarts = ArrayList<Pair<Int, String>>(3)
            var qActive = 0

            val qCursor = qStart.clone() as Calendar
            for (i in 0 until qDays) {
                val offset = qStartRow + i
                val col = offset / 7
                val row = offset % 7
                if (qCursor.get(Calendar.DAY_OF_MONTH) == 1) {
                    qMonthStarts.add(col to monthShortLabels[qCursor.get(Calendar.MONTH)])
                }
                val doy = qCursor.get(Calendar.DAY_OF_YEAR)
                val routines = activeDaysMap[doy]
                if (routines != null) qActive++
                qColumns[col][row] = HomeViewModel.YearDayCell(
                    dateMillis = qCursor.timeInMillis,
                    active = routines != null,
                    routineNames = routines?.joinToString(", ").orEmpty()
                )
                qCursor.add(Calendar.DAY_OF_YEAR, 1)
            }

            HomeViewModel.QuarterHeatmapData(
                quarterIndex = qIdx,
                label = quarterLabels[qIdx],
                activeDaysCount = qActive,
                monthStartColumns = qMonthStarts,
                weeks = qColumns
            )
        }

        val months = (0 until 12).map { mIdx ->
            val mStart = Calendar.getInstance().apply {
                clear()
                set(year, mIdx, 1, 0, 0, 0)
            }
            val mStartCol = (mStart.get(Calendar.DAY_OF_WEEK) - Calendar.MONDAY + 7) % 7
            val mDays = mStart.getActualMaximum(Calendar.DAY_OF_MONTH)
            val mRows = (mStartCol + mDays + 6) / 7
            val mWeeks = MutableList(mRows) { MutableList<HomeViewModel.YearDayCell?>(7) { null } }
            var mActive = 0

            val mCursor = mStart.clone() as Calendar
            for (i in 0 until mDays) {
                val offset = mStartCol + i
                val row = offset / 7
                val col = offset % 7
                val doy = mCursor.get(Calendar.DAY_OF_YEAR)
                val routines = activeDaysMap[doy]
                if (routines != null) mActive++
                mWeeks[row][col] = HomeViewModel.YearDayCell(
                    dateMillis = mCursor.timeInMillis,
                    active = routines != null,
                    routineNames = routines?.joinToString(", ").orEmpty()
                )
                mCursor.add(Calendar.DAY_OF_YEAR, 1)
            }

            HomeViewModel.MonthCalendarData(
                monthIndex = mIdx,
                monthName = monthFullLabels[mIdx],
                shortName = monthShortLabels[mIdx],
                activeDaysCount = mActive,
                weeks = mWeeks
            )
        }

        HomeViewModel.YearlyHeatmap(
            year = year,
            totalActiveDays = activeDaysMap.size,
            weeklyAverage = weeklyAverage,
            monthStartColumns = monthStarts,
            weeks = columns,
            quarters = quarters,
            months = months
        )
    }
}
