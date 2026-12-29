package com.josegarcia.appgym.data.tables

import androidx.room.*

@Entity(tableName = "body_weight_logs")
data class BodyWeightLog @JvmOverloads constructor(
    @JvmField var timestamp: Long = 0L,
    @JvmField var weight: Float = 0f,
    @JvmField var photoUri: String? = null,
    @PrimaryKey(autoGenerate = true) @JvmField var id: Long = 0L
)
