package com.josegarcia.appgym.data

import android.content.Context
import android.util.Log
import com.josegarcia.appgym.data.database.AppDatabase
import com.josegarcia.appgym.data.queries.*
import com.josegarcia.appgym.data.tables.*
import com.josegarcia.appgym.util.Constants
import java.io.*
import java.text.*
import java.util.*

object CsvWorkoutImporter {
    private const val TAG = "CsvWorkoutImporter"

    @JvmStatic
    fun importFromStream(inputStream: InputStream, dao: WorkoutDao) {
        try {
            val reader = BufferedReader(InputStreamReader(inputStream))
            val dateFormat = SimpleDateFormat("d 'de' MMMM 'de' yyyy", Locale("es", "ES"))
            val sessionCache = HashMap<String, Long>()

            var setCounter = 0
            var skippedLines = 0

            while (true) {
                val line = reader.readLine() ?: break
                val trimmed = line.trim()
                if (trimmed.isEmpty()) continue
                if (!trimmed[0].isDigit()) continue // Header check

                val tokens = line.split(",")
                if (tokens.size < 10) continue // Expect Unit column now

                // Fecha,Nombre,Unidad,Día de Rutina,S1-P,S1-R,S2-P,S2-R,S3-P,S3-R
                val dateStr = tokens[0].trim()
                val rawName = tokens[1].trim()
                val unit = tokens[2].trim()
                val routineName = tokens[3].trim()

                val exerciseName = normalizeExerciseName(rawName)
                val sessionKey = "$dateStr|$routineName"
                val cachedSessionId = sessionCache[sessionKey]

                val sessionId: Long
                if (cachedSessionId == null) {
                    var dateMillis = -1L
                    try {
                        val parsedDate = dateFormat.parse(dateStr)
                        if (parsedDate != null) dateMillis = parsedDate.time else continue
                    } catch (e: Exception) {
                        continue
                    }

                    val existingSession = dao.getSessionByDateAndRoutine(dateMillis, routineName)
                    if (existingSession != null) {
                        if (dao.getSetsForSession(existingSession.id).isNotEmpty()) {
                            sessionCache[sessionKey] = -1L // Skip
                            skippedLines++
                            continue
                        }
                        sessionId = existingSession.id
                    } else {
                        sessionId = dao.insertSession(WorkoutSession(dateMillis, routineName))
                    }
                    sessionCache[sessionKey] = sessionId
                } else if (cachedSessionId == -1L) {
                    skippedLines++
                    continue
                } else {
                    sessionId = cachedSessionId
                }

                val setsToInsert = ArrayList<ExerciseSet>()
                // Indices shifted by 1 due to Unit column
                parseAndAddSet(setsToInsert, sessionId, exerciseName, tokens[4], tokens[5], 1, unit)
                if (tokens.size >= 8) parseAndAddSet(setsToInsert, sessionId, exerciseName, tokens[6], tokens[7], 2, unit)
                if (tokens.size >= 10) parseAndAddSet(setsToInsert, sessionId, exerciseName, tokens[8], tokens[9], 3, unit)

                if (setsToInsert.isNotEmpty()) {
                    dao.insertSets(setsToInsert)
                    setCounter += setsToInsert.size
                }
            }
            Log.d(TAG, "Import finished. Added $setCounter sets.")
        } catch (e: Exception) {
            Log.e(TAG, "Error importing CSV stream", e)
        }
    }

    @JvmStatic
    fun exportDatabaseToCsv(context: Context, outputStream: OutputStream) {
        val db = AppDatabase.getDatabase(context)
        AppDatabase.databaseWriteExecutor.execute {
            try {
                val dao = db.workoutDao()
                val sessions = dao.getAllSessions() // Need to fetch sets for each

                val writer = BufferedWriter(OutputStreamWriter(outputStream))
                writer.write("Fecha,Nombre Ejercicio,Unidad,Día Rutina,Set 1 Peso,Set 1 Reps,Set 2 Peso,Set 2 Reps,Set 3 Peso,Set 3 Reps\n")

                val dateFormat = SimpleDateFormat("d 'de' MMMM 'de' yyyy", Locale("es", "ES"))

                for (session in sessions) {
                    val sets = dao.getSetsForSession(session.id)
                    if (sets.isEmpty()) continue

                    // Group by exercise name maintain order
                    // Since sets are ordered by ID/Order, we iterate and group
                    val exerciseGroup = LinkedHashMap<String?, MutableList<ExerciseSet>>()
                    for (set in sets) {
                        exerciseGroup.getOrPut(set.exerciseName) { ArrayList() }.add(set)
                    }

                    val dateStr = dateFormat.format(Date(session.date))

                    for ((exerciseName, exSets) in exerciseGroup) {
                        val line = StringBuilder()
                        line.append(dateStr).append(",")
                        line.append(exerciseName).append(",")

                        // Determine unit (check first set)
                        var unit = Constants.UNIT_KG
                        if (exSets.isNotEmpty()) {
                            val firstUnit = exSets[0].unit
                            if (!firstUnit.isNullOrEmpty()) {
                                unit = firstUnit
                            }
                        }
                        // Normalize unit display if needed or keep raw? csv usually raw but readable
                        unit = when {
                            unit.equals(Constants.UNIT_PLACAS, ignoreCase = true) -> "PL"
                            unit.equals(Constants.UNIT_LBS, ignoreCase = true) -> "LBS"
                            else -> "KG"
                        }

                        line.append(unit).append(",")
                        line.append(session.routineName).append(",")

                        // Limit to 3 sets as per CSV format or extend?
                        // The format seems to support dynamic but header implies 3.
                        // Let's write up to 3 sets to match format.

                        for (i in 0 until 3) {
                            if (i < exSets.size) {
                                val set = exSets[i]
                                line.append(set.weight).append(",")
                                line.append(set.reps)
                            } else {
                                line.append(",") // Empty weight
                                line.append("") // Empty reps
                            }
                            if (i < 2) line.append(",")
                        }
                        line.append("\n")
                        writer.write(line.toString())
                    }
                }
                writer.flush()
                writer.close()
                Log.d(TAG, "Export finished successfully.")
            } catch (e: Exception) {
                Log.e(TAG, "Error exporting CSV", e)
            }
        }
    }

    @JvmStatic
    fun exportBodyWeightToCsv(context: Context, outputStream: OutputStream) {
        val db = AppDatabase.getDatabase(context)
        AppDatabase.databaseWriteExecutor.execute {
            try {
                val dao = db.bodyWeightDao()
                val logs = dao.getAllLogsSync()

                val writer = BufferedWriter(OutputStreamWriter(outputStream))
                writer.write("Fecha (Timestamp),Fecha (Legible),Peso (kg)\n")

                val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

                for (log in logs) {
                    val line = StringBuilder()
                    line.append(log.timestamp).append(",")
                    line.append(dateFormat.format(Date(log.timestamp))).append(",")
                    line.append(log.weight)
                    line.append("\n")
                    writer.write(line.toString())
                }
                writer.flush()
                writer.close()
                Log.d(TAG, "Body Weight Export finished successfully.")
            } catch (e: Exception) {
                Log.e(TAG, "Error exporting Body Weight CSV", e)
            }
        }
    }

    @JvmStatic
    fun importBodyWeightFromStream(inputStream: InputStream, dao: BodyWeightDao) {
        try {
            val reader = BufferedReader(InputStreamReader(inputStream))

            var added = 0
            while (true) {
                val line = reader.readLine() ?: break
                val trimmed = line.trim()
                if (trimmed.isEmpty()) continue
                if (!trimmed[0].isDigit()) continue // Header check

                val tokens = line.split(",")
                if (tokens.size < 3) continue

                try {
                    val timestamp = parseLongOrDate(tokens[0].trim())
                    val weight = tokens[2].trim().toFloat()

                    if (weight < 1f || weight > 300f) {
                        Log.w(TAG, "Peso fuera de rango: $weight")
                        continue
                    }

                    val existing = dao.getByTimestampRange(timestamp - 86400000, timestamp + 86400000)
                    if (existing != null) {
                        Log.i(TAG, "Duplicado detectado, saltando")
                        continue
                    }

                    val log = BodyWeightLog(timestamp, weight, null)
                    dao.insert(log)
                    added++
                } catch (e: Exception) {
                    Log.e(TAG, "Error en línea: $line", e)
                }
            }
            Log.d(TAG, "Body Weight Import finished. Added $added entries.")
        } catch (e: Exception) {
            Log.e(TAG, "Error importing Body Weight CSV stream", e)
        }
    }

    private fun parseLongOrDate(value: String): Long {
        try {
            return value.toLong()
        } catch (e: NumberFormatException) {
            val formats = arrayOf(
                SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()),
                SimpleDateFormat("MM/dd/yyyy", Locale.getDefault()),
                SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            )
            for (format in formats) {
                try {
                    val date = format.parse(value)
                    if (date != null) return date.time
                } catch (ignored: ParseException) {
                }
            }
            throw IllegalArgumentException("Invalid date format: $value")
        }
    }

    private fun normalizeExerciseName(raw: String): String {
        // Since CSV is now standardized, we just trim the input.
        return raw.trim()
    }

    private fun parseAndAddSet(
        list: MutableList<ExerciseSet>,
        sessionId: Long,
        name: String,
        weightStr: String,
        repsStr: String,
        order: Int,
        explicitUnit: String?
    ) {
        try {
            val weight = weightStr.trim().toDouble()
            val reps = repsStr.trim().toInt()
            if (weight > 0 && reps > 0) {
                val set = ExerciseSet(sessionId, name, weight, reps, order)
                if (!explicitUnit.isNullOrEmpty()) {
                    set.unit = explicitUnit
                } else {
                    set.unit = resolveUnit(name)
                }
                list.add(set)
            }
        } catch (e: NumberFormatException) {
            // Ignore invalid numbes
        }
    }

    private fun resolveUnit(exerciseName: String?): String {
        val lower = exerciseName.orEmpty().lowercase(Locale.ROOT)
        if (lower.contains("posterior") ||
            lower.contains("bayesian") ||
            (lower.contains("extension") && (lower.contains("cuadriceps") || lower.contains("triceps"))) ||
            lower.contains("laterales") ||
            lower.contains("aperturas") ||
            lower.contains("cruces")
        ) {
            return Constants.UNIT_PLACAS
        }
        return Constants.UNIT_KG
    }
}
