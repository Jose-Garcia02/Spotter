package com.josegarcia.appgym.ui.navigation

import android.net.Uri

object SpotterRoutes {
    const val HOME = "home"

    const val BODY_WEIGHT = "body_weight"
    const val YEARLY_FREQUENCY = "yearly_frequency"
    const val PERFORMANCE = "performance"
    const val EXERCISES = "exercises"
    const val MY_SPLITS = "my_splits"

    const val SETUP_SPLIT = "setup_split?initial={initial}"
    fun setupSplit(initial: Boolean = false) = "setup_split?initial=$initial"

    const val CLASSIC_SPLITS = "classic_splits?initial={initial}"
    fun classicSplits(initial: Boolean = false) = "classic_splits?initial=$initial"

    const val CONFIGURE_SPLIT = "configure_split?template={template}&splitId={splitId}&initial={initial}"
    fun configureSplit(
        template: String = "",
        splitId: Long = -1L,
        initial: Boolean = false
    ) = "configure_split?template=${Uri.encode(template)}&splitId=$splitId&initial=$initial"

    const val CUSTOM_WIZARD = "custom_wizard?splitId={splitId}&initial={initial}"
    fun customWizard(splitId: Long = -1L, initial: Boolean = false) =
        "custom_wizard?splitId=$splitId&initial=$initial"

    const val TRACKER = "tracker?routineId={routineId}&routineName={routineName}&sessionId={sessionId}"
    fun tracker(
        routineId: Long = -1L,
        routineName: String = "",
        sessionId: Long = -1L
    ) = "tracker?routineId=$routineId&routineName=${Uri.encode(routineName)}&sessionId=$sessionId"

    const val EXERCISE_SELECTION = "exercise_selection"
}
