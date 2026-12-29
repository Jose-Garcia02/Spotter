package com.josegarcia.appgym.data.tables

import androidx.room.*

@Entity(tableName = "workout_sessions")
data class WorkoutSession @JvmOverloads constructor(
    @JvmField var date: Long = 0L,
    @JvmField var routineName: String? = null,
    @PrimaryKey(autoGenerate = true) @JvmField var id: Long = 0L
)
