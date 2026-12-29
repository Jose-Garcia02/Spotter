package com.josegarcia.appgym.data.tables

import androidx.room.*
import com.josegarcia.appgym.util.RoutineColor

@Entity(
    tableName = "routines",
    foreignKeys = [
        ForeignKey(
            entity = Split::class,
            parentColumns = ["id"],
            childColumns = ["splitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["splitId"])]
)
data class Routine @JvmOverloads constructor(
    @JvmField var splitId: Int = 0,
    @JvmField var name: String? = null,
    @JvmField var colorKey: String = RoutineColor.PRIMARY_ACCENT,
    @JvmField var isSystem: Boolean = false,
    @JvmField var orderIndex: Int = 0,
    @PrimaryKey(autoGenerate = true) @JvmField var id: Int = 0
)
