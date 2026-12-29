package com.josegarcia.appgym.data.database

import com.josegarcia.appgym.data.tables.Routine
import com.josegarcia.appgym.util.*

object InitialData {

    // Helper to generic Routines given a Split ID
    @JvmStatic
    fun getUpperLowerRoutines(splitId: Int): List<Routine> {
        val routines = ArrayList<Routine>()
        routines.add(Routine(splitId, Constants.ROUTINE_UPPER_A, RoutineColor.PRIMARY_ACCENT, true, 1))
        routines.add(Routine(splitId, Constants.ROUTINE_UPPER_B, RoutineColor.SECONDARY_ACCENT, true, 2))
        routines.add(Routine(splitId, Constants.ROUTINE_LOWER_A, RoutineColor.PRIMARY_ACCENT, true, 3))
        routines.add(Routine(splitId, Constants.ROUTINE_LOWER_B, RoutineColor.SECONDARY_ACCENT, true, 4))
        // Removed ROUTINE_FREE based on requirement
        return routines
    }

    @JvmStatic
    fun getPPLRoutines(splitId: Int): List<Routine> {
        val routines = ArrayList<Routine>()
        routines.add(Routine(splitId, Constants.ROUTINE_PUSH_A, RoutineColor.VIVID_RED, true, 1))
        routines.add(Routine(splitId, Constants.ROUTINE_PULL_A, RoutineColor.VIVID_BLUE, true, 2))
        routines.add(Routine(splitId, Constants.ROUTINE_LEGS_A, RoutineColor.VIVID_GREEN, true, 3))
        routines.add(Routine(splitId, Constants.ROUTINE_PUSH_B, RoutineColor.VIVID_RED, true, 4))
        routines.add(Routine(splitId, Constants.ROUTINE_PULL_B, RoutineColor.VIVID_BLUE, true, 5))
        routines.add(Routine(splitId, Constants.ROUTINE_LEGS_B, RoutineColor.VIVID_GREEN, true, 6))
        return routines
    }

    @JvmStatic
    fun getArnoldRoutines(splitId: Int): List<Routine> {
        val routines = ArrayList<Routine>()
        routines.add(Routine(splitId, Constants.ROUTINE_ARNOLD_CHEST_BACK_A, RoutineColor.VIVID_GOLD, true, 1))
        routines.add(Routine(splitId, Constants.ROUTINE_ARNOLD_SHOULDERS_ARMS_A, RoutineColor.VIVID_PURPLE, true, 2))
        routines.add(Routine(splitId, Constants.ROUTINE_ARNOLD_LEGS_A, RoutineColor.VIVID_GREEN, true, 3))
        routines.add(Routine(splitId, Constants.ROUTINE_ARNOLD_CHEST_BACK_B, RoutineColor.VIVID_GOLD, true, 4))
        routines.add(Routine(splitId, Constants.ROUTINE_ARNOLD_SHOULDERS_ARMS_B, RoutineColor.VIVID_PURPLE, true, 5))
        routines.add(Routine(splitId, Constants.ROUTINE_ARNOLD_LEGS_B, RoutineColor.VIVID_GREEN, true, 6))
        return routines
    }

    @JvmStatic
    fun getFullBodyRoutines(splitId: Int): List<Routine> {
        val routines = ArrayList<Routine>()
        routines.add(Routine(splitId, Constants.ROUTINE_FULLBODY_A, RoutineColor.VIVID_BLUE, true, 1))
        routines.add(Routine(splitId, Constants.ROUTINE_FULLBODY_B, RoutineColor.VIVID_RED, true, 2))
        routines.add(Routine(splitId, Constants.ROUTINE_FULLBODY_C, RoutineColor.VIVID_GREEN, true, 3))
        return routines
    }

    @JvmStatic
    fun getExercisesForRoutine(routineName: String?): Array<String> {
        return when (routineName) {
            Constants.ROUTINE_UPPER_A -> arrayOf(
                Constants.EX_PRESS_MANCUERNAS, Constants.EX_REMO_T, Constants.EX_ELEVACIONES_LATERALES,
                Constants.EX_JALON_PECHO, Constants.EX_APERTURAS, Constants.EX_CURL_PREDICADOR, Constants.EX_PRESS_FRANCES
            )
            Constants.ROUTINE_UPPER_B -> arrayOf(
                Constants.EX_PRESS_MANCUERNAS, Constants.EX_JALON_PECHO, Constants.EX_PRESS_MILITAR,
                Constants.EX_REMO_MAQUINA, Constants.EX_HOMBRO_POSTERIOR, Constants.EX_EXTENSION_TRICEPS, Constants.EX_CURL_BAYESIAN
            )
            Constants.ROUTINE_LOWER_A -> arrayOf(
                Constants.EX_ADUCTORES, Constants.EX_SENTADILLA_HACK, Constants.EX_CURL_FEMORAL,
                Constants.EX_EXTENSION_CUADRICEPS, Constants.EX_PANTORRILLA
            )
            Constants.ROUTINE_LOWER_B -> arrayOf(
                Constants.EX_ADUCTORES, Constants.EX_SENTADILLA_LIBRE, Constants.EX_CURL_FEMORAL,
                Constants.EX_PUENTE_GLUTEO, Constants.EX_PANTORRILLA
            )
            Constants.ROUTINE_FULLBODY_A -> arrayOf(
                Constants.EX_PRESS_MANCUERNAS, Constants.EX_REMO_T, Constants.EX_SENTADILLA_LIBRE,
                Constants.EX_CURL_FEMORAL, Constants.EX_PRESS_MILITAR
            )
            Constants.ROUTINE_FULLBODY_B -> arrayOf(
                Constants.EX_JALON_PECHO, Constants.EX_SENTADILLA_HACK, Constants.EX_PRESS_MANCUERNAS,
                Constants.EX_PUENTE_GLUTEO, Constants.EX_ELEVACIONES_LATERALES
            )
            Constants.ROUTINE_FULLBODY_C -> arrayOf(
                Constants.EX_SENTADILLA_LIBRE, Constants.EX_REMO_MAQUINA, Constants.EX_APERTURAS,
                Constants.EX_EXTENSION_CUADRICEPS, Constants.EX_EXTENSION_TRICEPS
            )
            Constants.ROUTINE_PUSH_A,
            Constants.ROUTINE_PUSH_B -> arrayOf(
                Constants.EX_PRESS_MANCUERNAS, Constants.EX_PRESS_MILITAR, Constants.EX_ELEVACIONES_LATERALES,
                Constants.EX_APERTURAS, Constants.EX_EXTENSION_TRICEPS, Constants.EX_PRESS_FRANCES
            )
            Constants.ROUTINE_PULL_A,
            Constants.ROUTINE_PULL_B -> arrayOf(
                Constants.EX_JALON_PECHO, Constants.EX_REMO_T, Constants.EX_REMO_MAQUINA,
                Constants.EX_HOMBRO_POSTERIOR, Constants.EX_CURL_PREDICADOR, Constants.EX_CURL_BAYESIAN
            )
            Constants.ROUTINE_LEGS_A,
            Constants.ROUTINE_LEGS_B,
            Constants.ROUTINE_ARNOLD_LEGS_A,
            Constants.ROUTINE_ARNOLD_LEGS_B -> arrayOf(
                Constants.EX_SENTADILLA_LIBRE, Constants.EX_PRENSA_PIERNA, Constants.EX_CURL_FEMORAL,
                Constants.EX_EXTENSION_CUADRICEPS, Constants.EX_PANTORRILLA
            )
            Constants.ROUTINE_ARNOLD_CHEST_BACK_A,
            Constants.ROUTINE_ARNOLD_CHEST_BACK_B -> arrayOf(
                Constants.EX_PRESS_MANCUERNAS, Constants.EX_REMO_T, Constants.EX_APERTURAS,
                Constants.EX_JALON_PECHO, Constants.EX_PULLOVER_POLEA
            )
            Constants.ROUTINE_ARNOLD_SHOULDERS_ARMS_A,
            Constants.ROUTINE_ARNOLD_SHOULDERS_ARMS_B -> arrayOf(
                Constants.EX_PRESS_MILITAR, Constants.EX_ELEVACIONES_LATERALES, Constants.EX_HOMBRO_POSTERIOR,
                Constants.EX_CURL_PREDICADOR, Constants.EX_EXTENSION_TRICEPS, Constants.EX_CURL_BAYESIAN, Constants.EX_PRESS_FRANCES
            )
            else -> emptyArray()
        }
    }
}
