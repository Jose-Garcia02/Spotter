package com.josegarcia.appgym.ui.exercises

import androidx.compose.runtime.Immutable
import com.josegarcia.appgym.data.tables.ExerciseCatalog
import com.josegarcia.appgym.util.Constants
import com.josegarcia.appgym.util.ExerciseUtils

internal const val EXERCISE_MGMT_FILTER_ALL = "Todos"
internal const val EXERCISE_MGMT_DEFAULT_MUSCLE = "Otro"
internal val EXERCISE_MGMT_UNITS: List<String> =
    listOf(Constants.UNIT_KG, Constants.UNIT_LBS, Constants.UNIT_PLACAS)

@Immutable
internal data class ExerciseMuscleSection(
    val muscleTag: String,
    val exercises: List<ExerciseCatalog>
)

@Immutable
internal data class ExerciseCardUiModel(
    val id: Long,
    val name: String,
    val muscleLabel: String,
    val unitBadge: String,
    val searchName: String,
    val searchMuscle: String
)

@Immutable
internal data class ExerciseUiSection(
    val key: String,
    val headerText: String,
    val exercises: List<ExerciseCardUiModel>
)

internal fun buildExerciseCardModels(exercises: List<ExerciseCatalog>): List<ExerciseCardUiModel> =
    exercises.map { exercise ->
        val muscleLabel = normalizeMuscleTag(exercise.muscleTag)
        ExerciseCardUiModel(
            id = exercise.id,
            name = exercise.name,
            muscleLabel = muscleLabel,
            unitBadge = formatUnitBadge(exercise.defaultUnit),
            searchName = exercise.name.lowercase(),
            searchMuscle = muscleLabel.lowercase()
        )
    }.sortedBy { it.searchName }

internal fun filterExerciseCardModels(
    models: List<ExerciseCardUiModel>,
    query: String,
    selectedMuscle: String
): List<ExerciseCardUiModel> {
    if (selectedMuscle == EXERCISE_MGMT_FILTER_ALL && query.isBlank()) {
        return models
    }
    val search = query.trim().lowercase()
    val hasMuscleFilter = selectedMuscle != EXERCISE_MGMT_FILTER_ALL
    return models.filter { item ->
        val matchesMuscle = !hasMuscleFilter || item.searchMuscle.equals(selectedMuscle, ignoreCase = true)
        val matchesQuery = search.isEmpty() ||
            item.searchName.contains(search) ||
            item.searchMuscle.contains(search)
        matchesMuscle && matchesQuery
    }
}

internal fun groupExerciseCardModels(models: List<ExerciseCardUiModel>): List<ExerciseUiSection> {
    val grouped = LinkedHashMap<String, Pair<String, MutableList<ExerciseCardUiModel>>>()
    models.forEach { item ->
        val key = item.searchMuscle
        val group = grouped.getOrPut(key) { item.muscleLabel to mutableListOf() }
        group.second += item
    }

    return grouped.entries
        .sortedWith(
            compareBy<Map.Entry<String, Pair<String, MutableList<ExerciseCardUiModel>>>> {
                it.key.equals(EXERCISE_MGMT_DEFAULT_MUSCLE, ignoreCase = true)
            }.thenBy { it.key }
        )
        .map { (key, value) ->
            val (muscleLabel, items) = value
            ExerciseUiSection(
                key = "header_$key",
                headerText = "${muscleLabel.uppercase()} · ${items.size}",
                exercises = items
            )
        }
}

internal fun normalizeMuscleTag(raw: String?): String =
    raw?.trim().orEmpty().ifBlank { EXERCISE_MGMT_DEFAULT_MUSCLE }

internal fun buildManagementMuscleFilters(exercises: List<ExerciseCatalog>): List<String> {
    val tagsByNormalizedValue = linkedMapOf<String, String>()
    exercises.forEach { exercise ->
        val tag = normalizeMuscleTag(exercise.muscleTag)
        tagsByNormalizedValue.putIfAbsent(tag.lowercase(), tag)
    }

    val sorted = tagsByNormalizedValue.values.sortedWith(
        compareBy<String> { it.equals(EXERCISE_MGMT_DEFAULT_MUSCLE, ignoreCase = true) }
            .thenBy { it.lowercase() }
    )
    return listOf(EXERCISE_MGMT_FILTER_ALL) + sorted
}

internal fun filterCatalogExercises(
    exercises: List<ExerciseCatalog>,
    query: String,
    selectedMuscle: String
): List<ExerciseCatalog> {
    val search = query.trim().lowercase()
    return exercises.filter { exercise ->
        val matchesMuscle = selectedMuscle == EXERCISE_MGMT_FILTER_ALL ||
            normalizeMuscleTag(exercise.muscleTag).equals(selectedMuscle, ignoreCase = true)
        val matchesQuery = search.isEmpty() ||
            exercise.name.lowercase().contains(search) ||
            normalizeMuscleTag(exercise.muscleTag).lowercase().contains(search)
        matchesMuscle && matchesQuery
    }.sortedBy { it.name.lowercase() }
}

internal fun groupExercisesByMuscle(exercises: List<ExerciseCatalog>): List<ExerciseMuscleSection> {
    val grouped = LinkedHashMap<String, Pair<String, MutableList<ExerciseCatalog>>>()
    exercises.forEach { exercise ->
        val tag = normalizeMuscleTag(exercise.muscleTag)
        val key = tag.lowercase()
        val group = grouped.getOrPut(key) { tag to mutableListOf() }
        group.second += exercise
    }

    return grouped.values
        .map { (muscleTag, groupedExercises) ->
            ExerciseMuscleSection(muscleTag, groupedExercises.sortedBy { it.name.lowercase() })
        }
        .sortedWith(
            compareBy<ExerciseMuscleSection> {
                it.muscleTag.equals(EXERCISE_MGMT_DEFAULT_MUSCLE, ignoreCase = true)
            }.thenBy { it.muscleTag.lowercase() }
        )
}

internal fun formatUnitBadge(rawUnit: String?): String =
    when (val unit = ExerciseUtils.normalizeUnitForStorage(rawUnit)) {
        Constants.UNIT_KG -> "KG"
        Constants.UNIT_LBS -> "LBS"
        Constants.UNIT_PLACAS -> "Placas"
        else -> unit
    }

internal fun hasDuplicateExerciseName(
    exercises: List<ExerciseCatalog>,
    candidateName: String,
    excludingId: Long? = null
): Boolean {
    val normalized = candidateName.trim().lowercase()
    if (normalized.isEmpty()) return false

    return exercises.any {
        (excludingId == null || it.id != excludingId) && it.name.trim().lowercase() == normalized
    }
}

internal fun validateExerciseName(
    candidateName: String,
    exercises: List<ExerciseCatalog>,
    excludingId: Long? = null
): String? {
    if (candidateName.trim().isEmpty()) return "El nombre es obligatorio"
    if (hasDuplicateExerciseName(exercises, candidateName, excludingId)) {
        return "Ya existe un ejercicio con ese nombre"
    }
    return null
}
