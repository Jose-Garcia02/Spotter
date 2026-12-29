package com.josegarcia.appgym.ui.exercises

import com.josegarcia.appgym.data.tables.ExerciseCatalog
import com.josegarcia.appgym.util.Constants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseManagementSupportTest {

    @Test
    fun normalizeMuscleTagTrimsAndUsesDefaultForBlankOrNull() {
        assertEquals("Pecho", normalizeMuscleTag("  Pecho  "))
        assertEquals("Otro", normalizeMuscleTag("   "))
        assertEquals("Otro", normalizeMuscleTag(null))
    }

    @Test
    fun buildManagementMuscleFiltersDeduplicatesAndPlacesDefaultLast() {
        val exercises = listOf(
            exercise(1, "Press", "pecho"),
            exercise(2, "Apertura", "Pecho"),
            exercise(3, "Curl", "Bíceps"),
            exercise(4, "Sentadilla", " "),
            exercise(5, "Peso muerto", "otro")
        )

        assertEquals(
            listOf(EXERCISE_MGMT_FILTER_ALL, "Bíceps", "pecho", "Otro"),
            buildManagementMuscleFilters(exercises)
        )
    }

    @Test
    fun filterCatalogExercisesSupportsMuscleSearchAndAlphabeticalOrdering() {
        val exercises = listOf(
            exercise(1, "Zancada", "Piernas"),
            exercise(2, "Press banca", "Pecho"),
            exercise(3, "Curl bíceps", "Bíceps"),
            exercise(4, "Apertura", "Pecho")
        )

        assertEquals(
            listOf("Apertura", "Curl bíceps", "Press banca", "Zancada"),
            filterCatalogExercises(exercises, "", EXERCISE_MGMT_FILTER_ALL).map { it.name }
        )
        assertEquals(
            listOf("Apertura", "Press banca"),
            filterCatalogExercises(exercises, "", "pecho").map { it.name }
        )
        assertEquals(
            listOf("Press banca"),
            filterCatalogExercises(exercises, "  PRESS ", EXERCISE_MGMT_FILTER_ALL).map { it.name }
        )
        assertEquals(
            listOf("Curl bíceps"),
            filterCatalogExercises(exercises, "bíceps", EXERCISE_MGMT_FILTER_ALL).map { it.name }
        )
        assertEquals(
            listOf("Press banca"),
            filterCatalogExercises(exercises, "press", "Pecho").map { it.name }
        )
        assertTrue(filterCatalogExercises(exercises, "no existe", EXERCISE_MGMT_FILTER_ALL).isEmpty())
    }

    @Test
    fun groupExercisesByMuscleGroupsCaseInsensitivelyAndSortsSectionsAndExercises() {
        val sections = groupExercisesByMuscle(
            listOf(
                exercise(1, "Zancada", "Piernas"),
                exercise(2, "Press", "pecho"),
                exercise(3, "Apertura", "Pecho"),
                exercise(4, "Curl", "Bíceps"),
                exercise(5, "Peso muerto", " ")
            )
        )

        assertEquals(listOf("Bíceps", "pecho", "Piernas", "Otro"), sections.map { it.muscleTag })
        assertEquals(listOf("Apertura", "Press"), sections[1].exercises.map { it.name })
        assertEquals(listOf("Peso muerto"), sections.last().exercises.map { it.name })
    }

    @Test
    fun formatUnitBadgeNormalizesAliases() {
        assertEquals("Placas", formatUnitBadge("PL"))
        assertEquals("LBS", formatUnitBadge("LB"))
        assertEquals("KG", formatUnitBadge("KG"))
        assertEquals("KG", formatUnitBadge(null))
    }

    @Test
    fun duplicateAndValidationHelpersHandleBlankDuplicateAndEditingNames() {
        val exercises = listOf(
            exercise(7, "Press de banca", "Pecho"),
            exercise(8, "Curl", "Bíceps")
        )

        assertFalse(hasDuplicateExerciseName(exercises, "   "))
        assertTrue(hasDuplicateExerciseName(exercises, "  PRESS DE BANCA "))
        assertFalse(hasDuplicateExerciseName(exercises, " Press de banca ", excludingId = 7))
        assertEquals("El nombre es obligatorio", validateExerciseName("  ", exercises))
        assertEquals(
            "Ya existe un ejercicio con ese nombre",
            validateExerciseName(" press de banca ", exercises)
        )
        assertNull(validateExerciseName("Press actualizado", exercises, excludingId = 7))
        assertNull(validateExerciseName("Peso muerto", exercises))
    }

    @Test
    fun buildFilterAndGroupCardModelsPrecomputeAndOrderCorrectly() {
        val exercises = listOf(
            exercise(1, "Zancada", "Piernas"),
            exercise(2, "Press", "pecho"),
            exercise(3, "Apertura", "Pecho"),
            exercise(4, "Peso muerto", " ")
        )

        val models = buildExerciseCardModels(exercises)
        assertEquals(listOf("Apertura", "Peso muerto", "Press", "Zancada"), models.map { it.name })
        assertEquals("Otro", models[1].muscleLabel)
        assertEquals("KG", models[1].unitBadge)

        assertTrue(filterExerciseCardModels(models, "", EXERCISE_MGMT_FILTER_ALL) === models)
        assertEquals(
            listOf("Apertura", "Press"),
            filterExerciseCardModels(models, "", "Pecho").map { it.name }
        )
        assertEquals(
            listOf("Press"),
            filterExerciseCardModels(models, "  press ", "pecho").map { it.name }
        )
        assertEquals(
            listOf("Zancada"),
            filterExerciseCardModels(models, "piernas", EXERCISE_MGMT_FILTER_ALL).map { it.name }
        )

        val sections = groupExerciseCardModels(models)
        assertEquals(
            listOf("PECHO · 2", "PIERNAS · 1", "OTRO · 1"),
            sections.map { it.headerText }
        )
        assertEquals(listOf("header_pecho", "header_piernas", "header_otro"), sections.map { it.key })
        assertEquals(listOf("Apertura", "Press"), sections[0].exercises.map { it.name })
    }

    private fun exercise(id: Long, name: String, muscleTag: String): ExerciseCatalog =
        ExerciseCatalog(
            name = name,
            defaultUnit = Constants.UNIT_KG,
            muscleTag = muscleTag
        ).apply {
            this.id = id
        }
}
