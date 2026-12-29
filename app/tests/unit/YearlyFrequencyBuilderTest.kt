package com.josegarcia.appgym

import com.josegarcia.appgym.data.tables.WorkoutSession
import com.josegarcia.appgym.ui.home.buildYearlyHeatmaps
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class YearlyFrequencyBuilderTest {

    private fun dateMillis(year: Int, monthZeroBased: Int, day: Int, hour: Int = 12): Long =
        Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, day, hour, 0, 0)
        }.timeInMillis

    private fun cal(year: Int, monthZeroBased: Int, day: Int): Calendar =
        Calendar.getInstance().apply {
            clear()
            set(year, monthZeroBased, day, 12, 0, 0)
        }

    @Test
    fun emptySessions_returnsEmptyList() {
        val result = buildYearlyHeatmaps(emptyList(), cal(2026, Calendar.DECEMBER, 28))
        assertTrue(result.isEmpty())
    }

    @Test
    fun onlyYearsWithSessions_areIncluded_andSortedDescending() {
        val sessions = listOf(
            WorkoutSession(date = dateMillis(2024, Calendar.MARCH, 10), routineName = "Upper A"),
            WorkoutSession(date = dateMillis(2026, Calendar.JANUARY, 5), routineName = "Lower A")
        )

        val result = buildYearlyHeatmaps(sessions, cal(2026, Calendar.DECEMBER, 28))

        assertEquals(listOf(2026, 2024), result.map { it.year })
    }

    @Test
    fun multipleSessionsSameDay_countAsOneActiveDay_andJoinUniqueRoutineNames() {
        val sessions = listOf(
            WorkoutSession(date = dateMillis(2025, Calendar.MAY, 15, 8), routineName = "Upper A"),
            WorkoutSession(date = dateMillis(2025, Calendar.MAY, 15, 19), routineName = "Cardio"),
            WorkoutSession(date = dateMillis(2025, Calendar.MAY, 15, 20), routineName = "Upper A")
        )

        val yearData = buildYearlyHeatmaps(sessions, cal(2026, Calendar.JANUARY, 1)).single()

        assertEquals(1, yearData.totalActiveDays)
        val activeCell = yearData.weeks.flatten().filterNotNull().single { it.active }
        assertEquals("Upper A, Cardio", activeCell.routineNames)
    }

    @Test
    fun leapYear_has366Cells_andNonLeapYear_has365Cells() {
        val sessions = listOf(
            WorkoutSession(date = dateMillis(2024, Calendar.FEBRUARY, 29), routineName = "Lower B"),
            WorkoutSession(date = dateMillis(2025, Calendar.JUNE, 1), routineName = "Upper B")
        )

        val result = buildYearlyHeatmaps(sessions, cal(2026, Calendar.JANUARY, 1))
        val y2025 = result.first { it.year == 2025 }
        val y2024 = result.first { it.year == 2024 }

        assertEquals(366, y2024.weeks.flatten().count { it != null })
        assertEquals(365, y2025.weeks.flatten().count { it != null })
    }

    @Test
    fun quartersAndMonths_sumToTotalActiveDays() {
        val sessions = listOf(
            WorkoutSession(date = dateMillis(2025, Calendar.JANUARY, 10), routineName = "A"),
            WorkoutSession(date = dateMillis(2025, Calendar.APRIL, 2), routineName = "B"),
            WorkoutSession(date = dateMillis(2025, Calendar.JULY, 20), routineName = "C"),
            WorkoutSession(date = dateMillis(2025, Calendar.OCTOBER, 31), routineName = "D"),
            WorkoutSession(date = dateMillis(2025, Calendar.DECEMBER, 24), routineName = "E")
        )

        val y2025 = buildYearlyHeatmaps(sessions, cal(2026, Calendar.JANUARY, 1)).single()

        assertEquals(5, y2025.totalActiveDays)
        assertEquals(4, y2025.quarters.size)
        assertEquals(12, y2025.months.size)
        assertEquals(y2025.totalActiveDays, y2025.quarters.sumOf { it.activeDaysCount })
        assertEquals(y2025.totalActiveDays, y2025.months.sumOf { it.activeDaysCount })
    }

    @Test
    fun weeklyAverage_respectsTodayForCurrentYear_andFullYearForPastYears() {
        val currentYearSessions = listOf(
            WorkoutSession(date = dateMillis(2026, Calendar.JANUARY, 1), routineName = "A"),
            WorkoutSession(date = dateMillis(2026, Calendar.JANUARY, 8), routineName = "B")
        )
        // Span Jan 1..Jan 14 = 14 days = 2 weeks -> 2 active days / 2 = 1.0f
        val currentYear = buildYearlyHeatmaps(
            currentYearSessions,
            cal(2026, Calendar.JANUARY, 14)
        ).single()
        assertEquals(1.0f, currentYear.weeklyAverage, 0.001f)

        val pastYearSessions = listOf(
            WorkoutSession(date = dateMillis(2025, Calendar.DECEMBER, 18), routineName = "A"),
            WorkoutSession(date = dateMillis(2025, Calendar.DECEMBER, 25), routineName = "B")
        )
        // Past year ends Dec 31 (day 365); firstDay is Dec 18 (day 352) -> span = 14 days = 2 weeks -> 1.0f
        val pastYear = buildYearlyHeatmaps(
            pastYearSessions,
            cal(2026, Calendar.MARCH, 1)
        ).single()
        assertEquals(1.0f, pastYear.weeklyAverage, 0.001f)
    }
}
