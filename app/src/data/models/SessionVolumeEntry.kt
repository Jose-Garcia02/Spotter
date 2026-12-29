package com.josegarcia.appgym.data.models

data class SessionVolumeEntry @JvmOverloads constructor(
    @JvmField var date: Long = 0L,
    @JvmField var totalVolume: Float = 0f
)
