package com.josegarcia.appgym.ui.workout

import androidx.compose.runtime.Immutable
import com.josegarcia.appgym.data.tables.ExerciseCatalog
import com.josegarcia.appgym.util.Constants
import com.josegarcia.appgym.util.ExerciseUtils

internal const val EXERCISE_SELECTION_SEPARATOR = "\u001F"
internal const val MUSCLE_FILTER_ALL = "Todos"
internal const val DEFAULT_MUSCLE_TAG = "Otro"

internal val EXERCISE_MUSCLE_FILTERS: List<String> = listOf(
    MUSCLE_FILTER_ALL, "Pecho", "Espalda", "Hombro", "Biceps", "Triceps", "Pierna", "Core", DEFAULT_MUSCLE_TAG
)

internal val EXERCISE_CREATE_MUSCLES: List<String> = listOf(
    "Pecho", "Espalda", "Hombro", "Biceps", "Triceps", "Pierna", "Core", DEFAULT_MUSCLE_TAG
)

internal val EXERCISE_CREATE_UNITS: List<String> = listOf(
    Constants.UNIT_KG, Constants.UNIT_LBS, Constants.UNIT_PLACAS
)

@Immutable
internal data class SelectableExerciseItem(
    val name: String,
    val muscleTag: String,
    val unit: String
)

internal fun buildSelectableExercises(
    catalog: List<ExerciseCatalog>,
    historyNames: List<String>,
    createdItems: List<SelectableExerciseItem>
): List<SelectableExerciseItem> {
    val byKey = LinkedHashMap<String, SelectableExerciseItem>()

    createdItems.forEach { item ->
        val trimmed = item.name.trim()
        if (trimmed.isEmpty()) return@forEach
        val key = trimmed.lowercase()
        if (key in byKey) return@forEach
        byKey[key] = SelectableExerciseItem(
            name = trimmed,
            muscleTag = item.muscleTag.trim().ifBlank { DEFAULT_MUSCLE_TAG },
            unit = ExerciseUtils.normalizeUnitForStorage(item.unit)
        )
    }

    catalog.forEach { entry ->
        val trimmed = entry.name.trim()
        if (trimmed.isEmpty()) return@forEach
        val key = trimmed.lowercase()
        if (key in byKey) return@forEach
        byKey[key] = SelectableExerciseItem(
            name = trimmed,
            muscleTag = entry.muscleTag.trim().ifBlank { DEFAULT_MUSCLE_TAG },
            unit = ExerciseUtils.normalizeUnitForStorage(entry.defaultUnit)
        )
    }

    historyNames.forEach { rawName ->
        val trimmed = rawName.trim()
        if (trimmed.isEmpty()) return@forEach
        val key = trimmed.lowercase()
        if (key in byKey) return@forEach
        byKey[key] = SelectableExerciseItem(
            name = trimmed,
            muscleTag = DEFAULT_MUSCLE_TAG,
            unit = if (ExerciseUtils.shouldUsePlacas(trimmed)) Constants.UNIT_PLACAS else Constants.UNIT_KG
        )
    }

    return byKey.values.sortedBy { it.name.lowercase() }
}

internal fun filterSelectableExercises(
    items: List<SelectableExerciseItem>,
    query: String,
    selectedMuscle: String
): List<SelectableExerciseItem> {
    val search = query.trim().lowercase()
    return items.filter { item ->
        val matchesMuscle = selectedMuscle == MUSCLE_FILTER_ALL ||
            item.muscleTag.equals(selectedMuscle, ignoreCase = true)
        val matchesQuery = search.isEmpty() ||
            item.name.lowercase().contains(search) ||
            item.muscleTag.lowercase().contains(search)
        matchesMuscle && matchesQuery
    }
}

internal fun buildAvailableMuscleFilters(items: List<SelectableExerciseItem>): List<String> {
    val byKey = LinkedHashMap<String, String>()
    items.forEach { item ->
        val trimmed = item.muscleTag.trim()
        if (trimmed.isEmpty()) return@forEach
        val key = trimmed.lowercase()
        if (key !in byKey) {
            byKey[key] = trimmed
        }
    }
    val sorted = byKey.values.sortedWith(
        compareBy<String>(
            { it.equals(DEFAULT_MUSCLE_TAG, ignoreCase = true) },
            { it.lowercase() }
        )
    )
    return listOf(MUSCLE_FILTER_ALL) + sorted
}

fun buildCreateMuscleOptions(catalog: List<ExerciseCatalog>): List<String> {
    val byKey = LinkedHashMap<String, String>()
    catalog.forEach { entry ->
        val trimmed = entry.muscleTag.trim()
        if (trimmed.isEmpty()) return@forEach
        val key = trimmed.lowercase()
        if (key !in byKey) {
            byKey[key] = trimmed
        }
    }
    EXERCISE_CREATE_MUSCLES.forEach { muscle ->
        val key = muscle.lowercase()
        if (key !in byKey) {
            byKey[key] = muscle
        }
    }
    return byKey.values.sortedWith(
        compareBy<String>(
            { it.equals(DEFAULT_MUSCLE_TAG, ignoreCase = true) },
            { it.lowercase() }
        )
    )
}

internal fun formatSelectionResult(selectedNames: List<String>): String {
    return when {
        selectedNames.isEmpty() -> ""
        selectedNames.size == 1 -> selectedNames.first()
        else -> selectedNames.joinToString(EXERCISE_SELECTION_SEPARATOR)
    }
}
