package com.josegarcia.appgym.data.models

import android.graphics.Color

data class PerformanceComparison @JvmOverloads constructor(
    @JvmField var isHeader: Boolean = false,
    @JvmField var exerciseName: String? = null,
    @JvmField var setOrder: Int = 0,
    @JvmField var status: String? = null,
    @JvmField var currentWeight: Double = 0.0,
    @JvmField var currentReps: Int = 0,
    @JvmField var previousWeight: Double = 0.0,
    @JvmField var previousReps: Int = 0,
    @JvmField var unit: String? = null
) {
    // Color basado en status
    fun getStatusColor(): Int {
        return when (status) {
            "MEJORA" -> Color.GREEN
            "EMPEORA" -> Color.RED
            "MANTIENE" -> Color.GRAY
            "NUEVO" -> Color.BLUE // Or some other neutral color
            else -> Color.GRAY
        }
    }
}
