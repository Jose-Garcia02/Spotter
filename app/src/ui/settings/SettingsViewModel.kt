package com.josegarcia.appgym.ui.settings

import android.content.Context
import android.net.Uri
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.*
import com.josegarcia.appgym.R
import com.josegarcia.appgym.data.CsvWorkoutImporter
import com.josegarcia.appgym.data.database.AppDatabase
import java.io.*
import java.util.concurrent.*

class SettingsViewModel : ViewModel() {

    private val statusMessage = MutableLiveData<String?>()
    private val isLoading = MutableLiveData(false)
    private val executor: ExecutorService = Executors.newSingleThreadExecutor()

    fun getStatusMessage(): LiveData<String?> = statusMessage

    fun clearStatusMessage() {
        statusMessage.value = null
    }

    fun exportHistory(context: Context, uri: Uri) {
        isLoading.value = true
        postMessage(context.getString(R.string.export_start))

        executor.execute {
            try {
                val os: OutputStream? = context.contentResolver.openOutputStream(uri)
                if (os != null) {
                    CsvWorkoutImporter.exportDatabaseToCsv(context, os)
                    postMessage(context.getString(R.string.export_history_success))
                } else {
                    postMessage(context.getString(R.string.export_error))
                }
            } catch (e: Exception) {
                postMessage(context.getString(R.string.export_fail, e.message))
            } finally {
                isLoading.postValue(false)
            }
        }
    }

    fun importHistory(context: Context, uri: Uri) {
        isLoading.value = true
        postMessage(context.getString(R.string.import_start))

        val db = AppDatabase.getDatabase(context)
        executor.execute {
            try {
                context.contentResolver.openInputStream(uri)?.use { isStream: InputStream ->
                    CsvWorkoutImporter.importFromStream(isStream, db.workoutDao())
                    postMessage(context.getString(R.string.import_history_success))
                } ?: postMessage(context.getString(R.string.import_open_error))
            } catch (e: Exception) {
                postMessage(context.getString(R.string.import_fail, e.message))
            } finally {
                isLoading.postValue(false)
            }
        }
    }

    fun exportBodyWeight(context: Context, uri: Uri) {
        isLoading.value = true
        postMessage(context.getString(R.string.export_weight_start))

        executor.execute {
            try {
                val os: OutputStream? = context.contentResolver.openOutputStream(uri)
                if (os != null) {
                    CsvWorkoutImporter.exportBodyWeightToCsv(context, os)
                    postMessage(context.getString(R.string.export_weight_success))
                } else {
                    postMessage(context.getString(R.string.export_error))
                }
            } catch (e: Exception) {
                postMessage(context.getString(R.string.export_fail, e.message))
            } finally {
                isLoading.postValue(false)
            }
        }
    }

    fun importBodyWeight(context: Context, uri: Uri) {
        isLoading.value = true
        postMessage(context.getString(R.string.import_start))

        val db = AppDatabase.getDatabase(context)
        executor.execute {
            try {
                context.contentResolver.openInputStream(uri)?.use { isStream: InputStream ->
                    CsvWorkoutImporter.importBodyWeightFromStream(isStream, db.bodyWeightDao())
                    postMessage(context.getString(R.string.import_weight_success))
                } ?: postMessage(context.getString(R.string.import_open_error))
            } catch (e: Exception) {
                postMessage(context.getString(R.string.import_fail, e.message))
            } finally {
                isLoading.postValue(false)
            }
        }
    }

    private fun postMessage(message: String?) {
        statusMessage.postValue(message)
    }

    fun setTheme(context: Context, mode: Int) {
        val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val normalizedMode = if (mode == 100) AppCompatDelegate.MODE_NIGHT_YES else mode
        prefs.edit().putInt(PREF_THEME, normalizedMode).apply()
    }

    fun getSavedTheme(context: Context): Int {
        val prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)
        val saved = prefs.getInt(PREF_THEME, AppCompatDelegate.MODE_NIGHT_YES)
        return if (saved == 100) AppCompatDelegate.MODE_NIGHT_YES else saved
    }

    companion object {
        private const val PREF_THEME = "pref_theme"
    }
}
