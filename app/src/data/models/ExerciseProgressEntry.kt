package com.josegarcia.appgym.data.models

data class ExerciseProgressEntry @JvmOverloads constructor(
    @JvmField var date: Long = 0L,
    @JvmField var setOrder: Int = 0,
    @JvmField var weight: Double = 0.0,
    @JvmField var reps: Int = 0,
    @JvmField var unit: String? = null
)
