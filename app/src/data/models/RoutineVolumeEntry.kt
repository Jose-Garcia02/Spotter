package com.josegarcia.appgym.data.models

data class RoutineVolumeEntry @JvmOverloads constructor(
    @JvmField var routineName: String? = null,
    @JvmField var volume: Float = 0f
)
