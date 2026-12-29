package com.josegarcia.appgym.data.tables

import androidx.room.*

@Entity(tableName = "splits")
data class Split @JvmOverloads constructor(
    @JvmField var name: String? = null,
    @JvmField var description: String? = null,
    @JvmField var isActive: Boolean = false,
    @JvmField var type: String? = null,
    @JvmField var isTemplate: Boolean = false,
    @PrimaryKey(autoGenerate = true) @JvmField var id: Int = 0
)
