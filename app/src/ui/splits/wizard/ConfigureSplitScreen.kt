package com.josegarcia.appgym.ui.splits.wizard

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.josegarcia.appgym.data.database.AppDatabase
import com.josegarcia.appgym.ui.shared.SpotterEmptyState
import com.josegarcia.appgym.ui.splits.*

@Composable
fun ConfigureSplitScreen(
    templateType: String,
    splitId: Long = -1L,
    isInitialSetup: Boolean,
    onBack: () -> Unit,
    onFinished: () -> Unit
) {
    val context = LocalContext.current
    val isExisting = splitId > 0L
    var isLoading by remember { mutableStateOf(true) }
    var loadedData by remember { mutableStateOf<SplitEditorData?>(null) }
    var loadFailed by remember { mutableStateOf(false) }

    val handleBack: () -> Unit = {
        if (!isExisting) {
            SplitDraftManager.getInstance().clear()
        }
        onBack()
    }

    LaunchedEffect(templateType, splitId) {
        isLoading = true
        loadFailed = false
        AppDatabase.databaseWriteExecutor.execute {
            val loaded = if (isExisting) {
                SplitWizardSupport.loadExistingSplitForEdit(context, splitId.toInt())
            } else {
                SplitWizardSupport.loadOrBuildTemplateDraft(context, templateType)
            }
            SplitWizardSupport.runOnMain {
                if (loaded != null && loaded.routines.isNotEmpty()) {
                    loadedData = loaded
                    loadFailed = false
                } else {
                    loadFailed = true
                }
                isLoading = false
            }
        }
    }

    when {
        isLoading -> {
            BackHandler { handleBack() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }
        loadFailed || loadedData == null -> {
            BackHandler { handleBack() }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .statusBarsPadding()
            ) {
                Text(
                    text = "Configurar Rutina",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(16.dp)
                )
                SpotterEmptyState(
                    icon = Icons.Default.Warning,
                    title = "No se pudo cargar la rutina",
                    subtitle = if (isExisting) {
                        "El plan seleccionado no existe o no tiene días."
                    } else {
                        SplitWizardSupport.ERROR_DRAFT
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        else -> {
            loadedData?.let { data ->
                SplitEditorHost(
                    initialData = data,
                    isInitialSetup = isInitialSetup,
                    onBack = onBack,
                    onSaved = onFinished
                )
            }
        }
    }
}
