package com.josegarcia.appgym.data.queries

import androidx.lifecycle.LiveData
import androidx.room.*
import com.josegarcia.appgym.data.tables.Routine

@Dao
interface RoutineDao {
    @Insert
    fun insert(routine: Routine): Long

    @Insert
    fun insertAll(routines: List<Routine>): List<Long>

    @Update
    fun update(routine: Routine)

    @Delete
    fun delete(routine: Routine)

    @Query("SELECT * FROM routines ORDER BY id ASC")
    fun getAllRoutines(): LiveData<List<Routine>>

    @Query("SELECT * FROM routines WHERE splitId = :splitId ORDER BY id ASC")
    fun getRoutinesForSplit(splitId: Int): LiveData<List<Routine>>

    @Query("SELECT * FROM routines WHERE splitId = :splitId ORDER BY id ASC")
    fun getRoutinesForSplitSync(splitId: Int): List<Routine> // For background thread checks

    @Query("SELECT * FROM routines WHERE id = :id")
    fun getRoutineById(id: Int): Routine?

    @Query("SELECT count(*) FROM routines")
    fun getCount(): Int
}
