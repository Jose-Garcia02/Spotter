package com.josegarcia.appgym.util

object ExerciseUtils {

    const val DEFAULT_TARGET_SETS = 3

    /**
     * Determina si un ejercicio debe usar "Placas" (pl) como unidad por defecto
     * basándose en el nombre del ejercicio.
     * Esta lógica centralizada facilita la gestión de metadatos de ejercicios.
     *
     * @param exerciseName El nombre del ejercicio.
     * @return true si el ejercicio suele ser en máquina multipolea o de placas.
     */
    @JvmStatic
    fun shouldUsePlacas(exerciseName: String?): Boolean {
        if (exerciseName == null) return false
        val lower = exerciseName.lowercase()

        return lower.contains("posterior") ||
            lower.contains("bayesian") ||
            (lower.contains("extension") && (lower.contains("cuadriceps") || lower.contains("triceps"))) ||
            lower.contains("laterales") ||
            lower.contains("aperturas") ||
            lower.contains("cruces") ||
            lower.contains("jalon") ||
            lower.contains("remo en maquina")
    }

    /**
     * Obtiene el número de series sugerido por defecto para un ejercicio dado.
     *
     * @param exerciseName El nombre del ejercicio.
     * @return Número de series (e.g., 2 para ejercicios muy taxantes, 3 estándar).
     */
    @JvmStatic
    fun getDefaultSetCount(exerciseName: String?): Int {
        if (exerciseName == Constants.EX_SENTADILLA_HACK ||
            exerciseName == Constants.EX_SENTADILLA_LIBRE ||
            exerciseName == Constants.EX_PRENSA_PIERNA
        ) {
            return 2
        }
        return 3
    }

    /**
     * Normaliza una unidad a su valor canónico de almacenamiento.
     */
    @JvmStatic
    fun normalizeUnitForStorage(unit: String?): String {
        return when (unit?.trim()?.lowercase()) {
            "pl", "placas", "placa" -> Constants.UNIT_PLACAS
            "lbs", "lb" -> Constants.UNIT_LBS
            else -> Constants.UNIT_KG
        }
    }

    /**
     * Formatea una unidad para mostrarla en el editor (KG, LBS o PL).
     */
    @JvmStatic
    fun formatUnitForEditor(unit: String?): String {
        return when (normalizeUnitForStorage(unit)) {
            Constants.UNIT_LBS -> "LBS"
            Constants.UNIT_PLACAS -> "PL"
            else -> "KG"
        }
    }

    /**
     * Devuelve la siguiente unidad del ciclo del editor: KG -> LBS -> PL -> KG.
     */
    @JvmStatic
    fun nextEditorUnit(unit: String?): String {
        return when (formatUnitForEditor(unit)) {
            "KG" -> "LBS"
            "LBS" -> "PL"
            else -> "KG"
        }
    }

    /**
     * Resuelve la unidad por defecto para un ejercicio: usa la del catálogo si existe
     * y, en caso contrario, deduce PL/KG a partir del nombre.
     */
    @JvmStatic
    fun resolveDefaultUnit(exerciseName: String?, catalogUnit: String?): String {
        if (!catalogUnit.isNullOrBlank()) {
            return formatUnitForEditor(catalogUnit)
        }
        return if (shouldUsePlacas(exerciseName)) "PL" else "KG"
    }
}
