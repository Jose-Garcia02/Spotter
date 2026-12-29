package com.josegarcia.appgym.data

import android.app.Application
import androidx.lifecycle.LiveData
import com.josegarcia.appgym.data.database.AppDatabase
import com.josegarcia.appgym.data.queries.BodyWeightDao
import com.josegarcia.appgym.data.tables.BodyWeightLog

class BodyWeightRepository(application: Application) {
    private val mBodyWeightDao: BodyWeightDao
    private val mAllLogs: LiveData<List<BodyWeightLog>>

    init {
        val db = AppDatabase.getDatabase(application)
        mBodyWeightDao = db.bodyWeightDao()
        mAllLogs = mBodyWeightDao.getAllLogs()
    }

    fun getAllLogs(): LiveData<List<BodyWeightLog>> {
        return mAllLogs
    }

    fun getLatestLog(): LiveData<BodyWeightLog?> {
        return mBodyWeightDao.getLastLog()
    }

    fun insert(log: BodyWeightLog) {
        AppDatabase.databaseWriteExecutor.execute {
            mBodyWeightDao.insert(log)
        }
    }

    fun delete(log: BodyWeightLog) {
        AppDatabase.databaseWriteExecutor.execute {
            mBodyWeightDao.delete(log)
        }
    }
}
