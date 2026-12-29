package com.josegarcia.appgym.data.tables

import androidx.room.*

@Entity(
    tableName = "exercise_catalog",
    indices = [
        Index(value = ["name"]),
        Index(value = ["muscleTag"])
    ]
)
data class ExerciseCatalog @JvmOverloads constructor(
    @JvmField var name: String = "",
    @JvmField var defaultUnit: String? = null,
    @JvmField var muscleTag: String = "",
    @JvmField var isActive: Boolean = true,
    @JvmField var createdAt: Long = System.currentTimeMillis(),
    @JvmField var updatedAt: Long = System.currentTimeMillis(),
    @PrimaryKey(autoGenerate = true) @JvmField var id: Long = 0L
)
