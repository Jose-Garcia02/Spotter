package com.josegarcia.appgym

import com.josegarcia.appgym.data.tables.RoutineExercise
import com.josegarcia.appgym.ui.navigation.SpotterRoutes
import com.josegarcia.appgym.util.Constants
import com.josegarcia.appgym.util.ExerciseUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseUtilsAndRoutesTest {

    @Test
    fun shouldUsePlacas_detectsMachineAndCableExercises_caseInsensitive() {
        assertTrue(ExerciseUtils.shouldUsePlacas("Jalon al pecho"))
        assertTrue(ExerciseUtils.shouldUsePlacas("Extension de Cuadriceps"))
        assertTrue(ExerciseUtils.shouldUsePlacas("ELEVACIONES LATERALES"))
        assertTrue(ExerciseUtils.shouldUsePlacas("Remo en Maquina"))
        assertFalse(ExerciseUtils.shouldUsePlacas("Press Banca"))
        assertFalse(ExerciseUtils.shouldUsePlacas(null))
    }

    @Test
    fun getDefaultSetCount_returns2ForHeavyCompounds_and3Otherwise() {
        assertEquals(2, ExerciseUtils.getDefaultSetCount(Constants.EX_SENTADILLA_HACK))
        assertEquals(2, ExerciseUtils.getDefaultSetCount(Constants.EX_SENTADILLA_LIBRE))
        assertEquals(2, ExerciseUtils.getDefaultSetCount(Constants.EX_PRENSA_PIERNA))
        assertEquals(3, ExerciseUtils.getDefaultSetCount("Press Banca"))
        assertEquals(3, ExerciseUtils.getDefaultSetCount(null))
    }

    @Test
    fun normalizeUnitForStorage_normalizesLegacyAndCanonicalValues() {
        assertEquals("kg", ExerciseUtils.normalizeUnitForStorage("KG"))
        assertEquals("kg", ExerciseUtils.normalizeUnitForStorage("kg"))
        assertEquals("lbs", ExerciseUtils.normalizeUnitForStorage("LBS"))
        assertEquals("lbs", ExerciseUtils.normalizeUnitForStorage("lb"))
        assertEquals("placas", ExerciseUtils.normalizeUnitForStorage("PL"))
        assertEquals("placas", ExerciseUtils.normalizeUnitForStorage("placa"))
        assertEquals("placas", ExerciseUtils.normalizeUnitForStorage("placas"))
        assertEquals("kg", ExerciseUtils.normalizeUnitForStorage(null))
        assertEquals("kg", ExerciseUtils.normalizeUnitForStorage("   "))
    }

    @Test
    fun formatUnitForEditor_mapsStorageUnitsToEditorLabels() {
        assertEquals("KG", ExerciseUtils.formatUnitForEditor("kg"))
        assertEquals("LBS", ExerciseUtils.formatUnitForEditor("lbs"))
        assertEquals("PL", ExerciseUtils.formatUnitForEditor("placas"))
        assertEquals("PL", ExerciseUtils.formatUnitForEditor("PL"))
        assertEquals("KG", ExerciseUtils.formatUnitForEditor(null))
    }

    @Test
    fun nextEditorUnit_cyclesThroughAllEditorUnits() {
        assertEquals("LBS", ExerciseUtils.nextEditorUnit("KG"))
        assertEquals("PL", ExerciseUtils.nextEditorUnit("LBS"))
        assertEquals("KG", ExerciseUtils.nextEditorUnit("PL"))
        assertEquals("KG", ExerciseUtils.nextEditorUnit("placas"))
    }

    @Test
    fun resolveDefaultUnit_prefersCatalogUnitAndFallsBackToShouldUsePlacas() {
        assertEquals("LBS", ExerciseUtils.resolveDefaultUnit("Press Banca", "LBS"))
        assertEquals("KG", ExerciseUtils.resolveDefaultUnit("Press Banca", "kg"))
        assertEquals("PL", ExerciseUtils.resolveDefaultUnit("Jalon al pecho", null))
        assertEquals("PL", ExerciseUtils.resolveDefaultUnit("Jalon al pecho", "  "))
        assertEquals("KG", ExerciseUtils.resolveDefaultUnit("Press Banca", null))
        assertEquals("KG", ExerciseUtils.resolveDefaultUnit(null, null))
    }

    @Test
    fun routineExercise_defaultTargetSetsIs3() {
        assertEquals(3, RoutineExercise().targetSets)
        assertEquals(ExerciseUtils.DEFAULT_TARGET_SETS, RoutineExercise().targetSets)
    }

    @Test
    fun spotterRoutes_buildersFormatExpectedRoutes() {
        assertEquals("home", SpotterRoutes.HOME)
        assertEquals("yearly_frequency", SpotterRoutes.YEARLY_FREQUENCY)
        assertEquals("body_weight", SpotterRoutes.BODY_WEIGHT)
        assertEquals("performance", SpotterRoutes.PERFORMANCE)
        assertEquals("exercises", SpotterRoutes.EXERCISES)
        assertEquals("my_splits", SpotterRoutes.MY_SPLITS)
        assertEquals("exercise_selection", SpotterRoutes.EXERCISE_SELECTION)
        assertEquals("setup_split?initial=true", SpotterRoutes.setupSplit(initial = true))
        assertEquals("setup_split?initial=false", SpotterRoutes.setupSplit())
        assertEquals("classic_splits?initial=true", SpotterRoutes.classicSplits(initial = true))
        assertEquals("custom_wizard?splitId=7&initial=false", SpotterRoutes.customWizard(splitId = 7L, initial = false))
    }
}
