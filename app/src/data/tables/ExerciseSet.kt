package com.josegarcia.appgym.data.tables

import androidx.room.*

@Entity(
    tableName = "exercise_sets",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSession::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["sessionId"])]
)
data class ExerciseSet @JvmOverloads constructor(
    @JvmField var sessionId: Long = 0L,
    @JvmField var exerciseName: String? = null,
    @JvmField var weight: Double = 0.0,
    @JvmField var reps: Int = 0,
    @JvmField var setOrder: Int = 0,
    @JvmField var unit: String? = "kg",
    @PrimaryKey(autoGenerate = true) @JvmField var id: Long = 0L
)
