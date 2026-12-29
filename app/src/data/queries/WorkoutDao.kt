package com.josegarcia.appgym.data.queries

import androidx.room.*
import com.josegarcia.appgym.data.models.*
import com.josegarcia.appgym.data.tables.*

@Dao
interface WorkoutDao {
    @Insert
    fun insertSession(session: WorkoutSession): Long

    @Update
    fun updateSession(session: WorkoutSession)

    @Insert
    fun insertSets(sets: List<ExerciseSet>)

    @Query("DELETE FROM exercise_sets WHERE sessionId = :sessionId")
    fun deleteSetsForSession(sessionId: Long)

    @Query("SELECT COUNT(*) FROM workout_sessions")
    fun getSessionCount(): Int

    @Query("SELECT * FROM workout_sessions ORDER BY date DESC")
    fun getAllSessions(): List<WorkoutSession>

    // Evitar duplicados al importar
    @Query("SELECT * FROM workout_sessions WHERE date = :date AND routineName = :routineName LIMIT 1")
    fun getSessionByDateAndRoutine(date: Long, routineName: String): WorkoutSession?

    @Delete
    fun deleteSession(session: WorkoutSession) // New delete method

    @Query("SELECT * FROM exercise_sets WHERE sessionId = :sessionId ORDER BY id ASC")
    fun getSetsForSession(sessionId: Long): List<ExerciseSet>

    // Obtener las series de la última sesión de cada ejercicio en una sola consulta
    @Query(
        "SELECT sets.* FROM exercise_sets sets " +
        "INNER JOIN workout_sessions session ON sets.sessionId = session.id " +
        "INNER JOIN (" +
        "    SELECT TRIM(UPPER(es.exerciseName)) AS normName, MAX(ws.date) AS maxDate " +
        "    FROM exercise_sets es " +
        "    INNER JOIN workout_sessions ws ON es.sessionId = ws.id " +
        "    WHERE TRIM(UPPER(es.exerciseName)) IN (:normalizedNames) " +
        "    GROUP BY TRIM(UPPER(es.exerciseName))" +
        ") latest ON TRIM(UPPER(sets.exerciseName)) = latest.normName AND session.date = latest.maxDate " +
        "ORDER BY session.date DESC, sets.setOrder ASC"
    )
    fun getLastSetsForExercises(normalizedNames: List<String>): List<ExerciseSet>

    // Obtener ultimo log
    @Query("SELECT sets.* FROM exercise_sets sets INNER JOIN workout_sessions session ON sets.sessionId = session.id WHERE TRIM(UPPER(sets.exerciseName)) = TRIM(UPPER(:exerciseName)) ORDER BY session.date DESC LIMIT 1")
    fun getLastLogForExercise(exerciseName: String): ExerciseSet?

    @Query("SELECT * FROM workout_sessions WHERE date BETWEEN :startDate AND :endDate ORDER BY date DESC")
    fun getSessionsBetweenDates(startDate: Long, endDate: Long): List<WorkoutSession>

    // Método de utilidad para correcciones manuales
    @Query("DELETE FROM workout_sessions WHERE date = :dateStamp")
    fun deleteSessionByDate(dateStamp: Long)

    // Consultas estadísticas
    @Query("SELECT DISTINCT exerciseName FROM exercise_sets ORDER BY exerciseName ASC")
    fun getExercisesWithHistory(): List<String>

    @Query("SELECT DISTINCT exerciseName FROM exercise_sets WHERE exerciseName LIKE '%' || :query || '%' ORDER BY exerciseName ASC")
    fun searchExercisesWithHistory(query: String): List<String>

    @Query("SELECT DISTINCT exerciseName FROM exercise_sets UNION SELECT DISTINCT exerciseName FROM routine_exercises ORDER BY exerciseName ASC")
    fun getAllExerciseNames(): List<String>

    // Métodos de sanitización de nombres antiguos
    @Query("UPDATE exercise_sets SET exerciseName = :newName WHERE exerciseName = :oldName")
    fun renameExercise(oldName: String, newName: String)

    // Consulta de progreso detallado
    @Query("SELECT session.date, sets.setOrder, sets.weight, sets.reps, sets.unit FROM exercise_sets sets " +
            "INNER JOIN workout_sessions session ON sets.sessionId = session.id " +
            "WHERE sets.exerciseName = :exerciseName " +
            "ORDER BY session.date ASC, sets.setOrder ASC")
    fun getDetailedProgressForExercise(exerciseName: String): List<ExerciseProgressEntry>

    // Consulta de Volumen de Carga Global
    @Query("SELECT session.date, SUM(sets.weight * sets.reps) as totalVolume FROM exercise_sets sets " +
            "INNER JOIN workout_sessions session ON sets.sessionId = session.id " +
            "GROUP BY session.id " +
            "ORDER BY session.date ASC")
    fun getGlobalVolumeHistory(): List<SessionVolumeEntry>

    // Consulta Volumen por Rutina en rango de fechas
    @Query("SELECT session.routineName, SUM(sets.weight * sets.reps) as volume FROM exercise_sets sets " +
            "INNER JOIN workout_sessions session ON sets.sessionId = session.id " +
            "WHERE session.date BETWEEN :startDate AND :endDate " +
            "GROUP BY session.routineName")
    fun getVolumeByRoutine(startDate: Long, endDate: Long): List<RoutineVolumeEntry>

    // Consulta para el Heatmap (Optimizado)
    // Retorna solo las fechas únicas de sesiones en el rango, mucho más ligero que traer objetos completos.
    @Query("SELECT DISTINCT date FROM workout_sessions WHERE date BETWEEN :startDate AND :endDate ORDER BY date ASC")
    fun getSessionDatesInRange(startDate: Long, endDate: Long): List<Long>

    @Query("SELECT DISTINCT date FROM workout_sessions ORDER BY date DESC")
    fun getAllSessionDates(): List<Long>

    // Consulta de Volumen Semanal Total
    // Retorna un solo valor (suma total) para un rango dado (ej. la semana actual).
    @Query("SELECT SUM(sets.weight * sets.reps) FROM exercise_sets sets " +
           "INNER JOIN workout_sessions session ON sets.sessionId = session.id " +
           "WHERE session.date BETWEEN :startDate AND :endDate")
    fun getTotalVolumeInRange(startDate: Long, endDate: Long): Long?

    // Consulta de Constancia (Contador de dias activos vs total dias)
    // til para estadsticas rpidas "X entrenamientos este mes"
    @Query("SELECT COUNT(DISTINCT date) FROM workout_sessions WHERE date BETWEEN :startDate AND :endDate")
    fun getActiveDaysCount(startDate: Long, endDate: Long): Int

    @Query("SELECT * FROM workout_sessions WHERE routineName = :routineName ORDER BY date DESC LIMIT 1")
    fun getLastWorkoutForRoutine(routineName: String): WorkoutSession?

    @Query("SELECT * FROM workout_sessions WHERE routineName = :routineName ORDER BY date DESC LIMIT :limit")
    fun getSessionsForRoutine(routineName: String, limit: Int): List<WorkoutSession>

    @Query("SELECT * FROM workout_sessions WHERE id IN (SELECT DISTINCT sessionId FROM exercise_sets WHERE exerciseName = :exerciseName) ORDER BY date DESC LIMIT :limit")
    fun getSessionsForExercise(exerciseName: String, limit: Int): List<WorkoutSession>

    @Query("SELECT DISTINCT routineName FROM workout_sessions ORDER BY routineName ASC")
    fun getRoutineNamesWithHistory(): List<String>
}
