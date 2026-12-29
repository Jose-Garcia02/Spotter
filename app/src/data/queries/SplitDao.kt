package com.josegarcia.appgym.data.queries

import androidx.lifecycle.LiveData
import androidx.room.*
import com.josegarcia.appgym.data.tables.Split

@Dao
interface SplitDao {
    @Insert
    fun insert(split: Split): Long

    @Query("SELECT * FROM splits WHERE isActive = 1 LIMIT 1")
    fun getActiveSplit(): LiveData<Split?>

    @Query("SELECT * FROM splits")
    fun getAllSplits(): List<Split>

    @Query("SELECT * FROM splits")
    fun getAllSplitsLiveData(): LiveData<List<Split>>

    @Query("SELECT * FROM splits WHERE isTemplate = 1")
    fun getTemplateSplits(): List<Split>

    @Query("SELECT * FROM splits WHERE isTemplate = 1")
    fun getTemplateSplitsLiveData(): LiveData<List<Split>>

    @Query("SELECT * FROM splits WHERE isTemplate = 0")
    fun getUserSplits(): List<Split>

    @Query("SELECT * FROM splits WHERE isTemplate = 0")
    fun getUserSplitsLiveData(): LiveData<List<Split>>

    @Query("SELECT * FROM splits WHERE id = :id")
    fun getSplitById(id: Int): Split?

    @Query("UPDATE splits SET isActive = 0")
    fun deactivateAll()

    @Query("UPDATE splits SET isActive = 1 WHERE id = :splitId")
    fun activateSplit(splitId: Int)

    @Transaction
    fun setActiveSplit(splitId: Int) {
        deactivateAll()
        activateSplit(splitId)
    }

    @Delete
    fun delete(split: Split)
}
