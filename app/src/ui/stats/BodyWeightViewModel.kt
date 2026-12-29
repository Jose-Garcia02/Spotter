package com.josegarcia.appgym.ui.stats

import android.app.Application
import androidx.annotation.NonNull
import androidx.lifecycle.*
import com.josegarcia.appgym.data.BodyWeightRepository
import com.josegarcia.appgym.data.database.AppDatabase
import com.josegarcia.appgym.data.tables.BodyWeightLog

class BodyWeightViewModel(@NonNull application: Application) : AndroidViewModel(application) {

    private val mRepository: BodyWeightRepository = BodyWeightRepository(application)
    private val mAllLogs: LiveData<List<BodyWeightLog>> = mRepository.getAllLogs()
    private val mLatestLog: LiveData<BodyWeightLog?> = mRepository.getLatestLog()

    fun getAllLogs(): LiveData<List<BodyWeightLog>> = mAllLogs

    fun getLatestLog(): LiveData<BodyWeightLog?> = mLatestLog

    fun insert(log: BodyWeightLog) {
        mRepository.insert(log)
    }

    fun update(log: BodyWeightLog) {
        val app = getApplication<Application>()
        AppDatabase.databaseWriteExecutor.execute {
            AppDatabase.getDatabase(app).bodyWeightDao().update(log)
        }
    }

    fun delete(log: BodyWeightLog) {
        mRepository.delete(log)
    }
}
