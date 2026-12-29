package com.josegarcia.appgym.ui.splits

import com.josegarcia.appgym.data.tables.*

class SplitDraftManager private constructor() {

    private var draftSplit: Split? = null
    private var draftRoutines: MutableList<Routine> = ArrayList()
    private val draftExercises: MutableMap<Int, MutableList<RoutineExercise>> = HashMap()

    fun startDraft(split: Split, routines: List<Routine>) {
        draftSplit = split
        draftRoutines = routines.toMutableList()
        draftExercises.clear()

        // Initialize empty exercise lists for each routine (keyed by index)
        for (i in routines.indices) {
            draftExercises[i] = ArrayList()
        }
    }

    fun getDraftSplit(): Split? = draftSplit

    fun getDraftRoutines(): MutableList<Routine> = draftRoutines

    fun getExercisesForRoutine(routineIndex: Int): MutableList<RoutineExercise> =
        draftExercises.getOrPut(routineIndex) { ArrayList() }

    fun addExercise(routineIndex: Int, exercise: RoutineExercise) {
        getExercisesForRoutine(routineIndex).add(exercise)
    }

    fun setExercises(routineIndex: Int, exercises: List<RoutineExercise>) {
        draftExercises[routineIndex] = exercises.toMutableList()
    }

    fun updateRoutineName(routineIndex: Int, newName: String) {
        if (routineIndex in draftRoutines.indices) {
            draftRoutines[routineIndex].name = newName
        }
    }

    fun clear() {
        draftSplit = null
        draftRoutines.clear()
        draftExercises.clear()
    }

    fun hasDraft(): Boolean = draftSplit != null

    companion object {
        @Volatile
        private var instance: SplitDraftManager? = null

        @JvmStatic
        @Synchronized
        fun getInstance(): SplitDraftManager = instance ?: SplitDraftManager().also { instance = it }
    }
}
