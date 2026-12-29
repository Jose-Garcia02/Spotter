package com.josegarcia.appgym.data.tables

import androidx.room.*

@Entity(
    tableName = "routine_exercises",
    foreignKeys = [
        ForeignKey(
            entity = Routine::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["routineId"])]
)
data class RoutineExercise @JvmOverloads constructor(
    @JvmField var routineId: Int = 0,
    @JvmField var exerciseName: String? = null,
    @JvmField var order: Int = 0,
    @JvmField var targetSets: Int = 3,
    @JvmField var targetUnit: String? = null,
    @PrimaryKey(autoGenerate = true) @JvmField var id: Int = 0
)
