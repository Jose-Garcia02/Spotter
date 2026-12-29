package com.josegarcia.appgym.data.queries

import androidx.lifecycle.LiveData
import androidx.room.*
import com.josegarcia.appgym.data.tables.BodyWeightLog

@Dao
interface BodyWeightDao {
    @Insert
    fun insert(log: BodyWeightLog): Long

    @Update
    fun update(log: BodyWeightLog)

    @Delete
    fun delete(log: BodyWeightLog)

    @Query("SELECT * FROM body_weight_logs ORDER BY timestamp DESC")
    fun getAllLogs(): LiveData<List<BodyWeightLog>>

    @Query("SELECT * FROM body_weight_logs ORDER BY timestamp DESC")
    fun getAllLogsSync(): List<BodyWeightLog>

    @Query("SELECT * FROM body_weight_logs ORDER BY timestamp DESC LIMIT 1")
    fun getLastLog(): LiveData<BodyWeightLog?>

    @Query("SELECT * FROM body_weight_logs WHERE timestamp >= :start AND timestamp <= :end LIMIT 1")
    fun getByTimestampRange(start: Long, end: Long): BodyWeightLog?
}
