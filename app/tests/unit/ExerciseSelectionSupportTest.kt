package com.josegarcia.appgym.ui.workout

import com.josegarcia.appgym.data.tables.ExerciseCatalog
import com.josegarcia.appgym.util.Constants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseSelectionSupportTest {

    @Test
    fun buildSelectableExercises_prioritizesCreatedOverCatalogOverHistory_caseInsensitive() {
        val created = listOf(SelectableExerciseItem("Press Banca", "Pecho", "kg"))
        val catalog = listOf(
            ExerciseCatalog(name = "PRESS BANCA", defaultUnit = "lbs", muscleTag = "Espalda"),
            ExerciseCatalog(name = "Remo T", defaultUnit = "lbs", muscleTag = "Espalda")
        )
        val history = listOf("press banca", "remo t")

        val result = buildSelectableExercises(catalog, history, created)

        assertEquals(
            listOf(
                SelectableExerciseItem("Press Banca", "Pecho", "kg"),
                SelectableExerciseItem("Remo T", "Espalda", "lbs")
            ),
            result
        )
    }

    @Test
    fun buildSelectableExercises_normalizesUnitsForCreatedAndCatalog() {
        val created = listOf(
            SelectableExerciseItem("Ejercicio PL", "Pecho", "PL"),
            SelectableExerciseItem("Ejercicio KG", "Pecho", "KG")
        )
        val catalog = listOf(
            ExerciseCatalog(name = "Ejercicio LBS", defaultUnit = "LB", muscleTag = "Pierna"),
            ExerciseCatalog(name = "Ejercicio Null", defaultUnit = null, muscleTag = "Pierna")
        )

        val result = buildSelectableExercises(catalog, emptyList(), created).associateBy { it.name }

        assertEquals(Constants.UNIT_PLACAS, result.getValue("Ejercicio PL").unit)
        assertEquals(Constants.UNIT_KG, result.getValue("Ejercicio KG").unit)
        assertEquals(Constants.UNIT_LBS, result.getValue("Ejercicio LBS").unit)
        assertEquals(Constants.UNIT_KG, result.getValue("Ejercicio Null").unit)
    }

    @Test
    fun buildSelectableExercises_historyOnlyUsesDefaultMuscleAndShouldUsePlacasFallback() {
        val history = listOf("Jalon al Pecho", "Press Banca")

        val result = buildSelectableExercises(emptyList(), history, emptyList()).associateBy { it.name }

        assertEquals(
            SelectableExerciseItem("Jalon al Pecho", DEFAULT_MUSCLE_TAG, Constants.UNIT_PLACAS),
            result.getValue("Jalon al Pecho")
        )
        assertEquals(
            SelectableExerciseItem("Press Banca", DEFAULT_MUSCLE_TAG, Constants.UNIT_KG),
            result.getValue("Press Banca")
        )
    }

    @Test
    fun buildSelectableExercises_ignoresBlankNames_andDefaultsBlankMuscleTag() {
        val created = listOf(
            SelectableExerciseItem("   ", "Pecho", "kg"),
            SelectableExerciseItem("  Peso Muerto  ", "", "kg")
        )
        val catalog = listOf(
            ExerciseCatalog(name = "", defaultUnit = "kg", muscleTag = "Pecho"),
            ExerciseCatalog(name = "   ", defaultUnit = "kg", muscleTag = "Pecho"),
            ExerciseCatalog(name = "Sentadilla", defaultUnit = "kg", muscleTag = "  ")
        )
        val history = listOf("", "   ")

        val result = buildSelectableExercises(catalog, history, created)

        assertEquals(
            listOf(
                SelectableExerciseItem("Peso Muerto", DEFAULT_MUSCLE_TAG, Constants.UNIT_KG),
                SelectableExerciseItem("Sentadilla", DEFAULT_MUSCLE_TAG, Constants.UNIT_KG)
            ),
            result
        )
    }

    @Test
    fun buildSelectableExercises_sortsAlphabeticallyIgnoringCase() {
        val history = listOf("press militar", "Aperturas", "jalon al pecho", "Curl Bayesian")

        val result = buildSelectableExercises(emptyList(), history, emptyList())

        assertEquals(
            listOf("Aperturas", "Curl Bayesian", "jalon al pecho", "press militar"),
            result.map { it.name }
        )
    }

    @Test
    fun filterSelectableExercises_allReturnsEveryItem() {
        val items = sampleItems()

        val result = filterSelectableExercises(items, "", MUSCLE_FILTER_ALL)

        assertEquals(items, result)
    }

    @Test
    fun filterSelectableExercises_filtersByMuscleGroupCaseInsensitive() {
        val items = sampleItems()

        val result = filterSelectableExercises(items, "", "pecho")

        assertEquals(listOf("Press Banca"), result.map { it.name })
    }

    @Test
    fun filterSelectableExercises_searchesByNameAndMuscleGroup() {
        val items = sampleItems()

        val byName = filterSelectableExercises(items, "  jalon ", MUSCLE_FILTER_ALL)
        val byMuscle = filterSelectableExercises(items, "espalda", MUSCLE_FILTER_ALL)

        assertEquals(listOf("Jalon al Pecho"), byName.map { it.name })
        assertEquals(listOf("Jalon al Pecho", "Remo T"), byMuscle.map { it.name })
    }

    @Test
    fun filterSelectableExercises_combinesMuscleFilterAndQuery() {
        val items = sampleItems()

        val result = filterSelectableExercises(items, "remo", "Espalda")

        assertEquals(listOf("Remo T"), result.map { it.name })
    }

    @Test
    fun filterSelectableExercises_combinedFilterReturnsEmptyWhenNoMatch() {
        val items = sampleItems()

        val result = filterSelectableExercises(items, "remo", "Pecho")

        assertTrue(result.isEmpty())
    }

    @Test
    fun buildAvailableMuscleFilters_usesDynamicDbTags_withTodosFirstAndOtroLast() {
        val items = listOf(
            SelectableExerciseItem("Curl Muñeca", "Antebrazo", Constants.UNIT_KG),
            SelectableExerciseItem("Hip Thrust", "Gluteo", Constants.UNIT_KG),
            SelectableExerciseItem("Press Banca", "Pecho", Constants.UNIT_KG),
            SelectableExerciseItem("Aperturas", "pecho", Constants.UNIT_PLACAS),
            SelectableExerciseItem("Ejercicio Libre", DEFAULT_MUSCLE_TAG, Constants.UNIT_KG)
        )

        val result = buildAvailableMuscleFilters(items)

        assertEquals(
            listOf(MUSCLE_FILTER_ALL, "Antebrazo", "Gluteo", "Pecho", DEFAULT_MUSCLE_TAG),
            result
        )
    }

    @Test
    fun buildCreateMuscleOptions_mergesDbAndBaseTags_caseInsensitive_withOtroLast() {
        val catalog = listOf(
            ExerciseCatalog(name = "Hip Thrust", defaultUnit = "kg", muscleTag = "Gluteo"),
            ExerciseCatalog(name = "Curl Muñeca", defaultUnit = "kg", muscleTag = "Antebrazo"),
            ExerciseCatalog(name = "Press Banca", defaultUnit = "kg", muscleTag = "pecho")
        )

        val result = buildCreateMuscleOptions(catalog)

        assertTrue(result.contains("Gluteo"))
        assertTrue(result.contains("Antebrazo"))
        assertTrue(result.contains("pecho"))
        assertEquals(1, result.count { it.equals("pecho", ignoreCase = true) })
        assertEquals(DEFAULT_MUSCLE_TAG, result.last())
    }

    @Test
    fun formatSelectionResult_emptyReturnsEmptyString() {
        assertEquals("", formatSelectionResult(emptyList()))
    }

    @Test
    fun formatSelectionResult_singleReturnsNameWithoutSeparator() {
        assertEquals("Press Banca", formatSelectionResult(listOf("Press Banca")))
    }

    @Test
    fun formatSelectionResult_multipleJoinsWithSeparator() {
        val result = formatSelectionResult(listOf("Press Banca", "Remo T", "Jalon al Pecho"))

        assertEquals(
            "Press Banca${EXERCISE_SELECTION_SEPARATOR}Remo T${EXERCISE_SELECTION_SEPARATOR}Jalon al Pecho",
            result
        )
    }

    private fun sampleItems(): List<SelectableExerciseItem> = listOf(
        SelectableExerciseItem("Jalon al Pecho", "Espalda", Constants.UNIT_PLACAS),
        SelectableExerciseItem("Press Banca", "Pecho", Constants.UNIT_KG),
        SelectableExerciseItem("Remo T", "Espalda", Constants.UNIT_LBS)
    )
}
