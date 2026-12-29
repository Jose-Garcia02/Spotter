package com.josegarcia.appgym.ui.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.lifecycle.viewmodel.compose.viewModel
import com.josegarcia.appgym.R
import com.josegarcia.appgym.ui.theme.*
import com.josegarcia.appgym.util.RoutineColor
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenExercises: () -> Unit,
    onOpenMySplits: () -> Unit,
    onThemeChanged: (Int) -> Unit,
    viewModel: SettingsViewModel = viewModel()
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current

    var selectedTheme by remember {
        val saved = viewModel.getSavedTheme(context)
        mutableStateOf(
            if (saved == SpotterThemeMode.LIGHT) SpotterThemeMode.LIGHT else SpotterThemeMode.DARK
        )
    }

    var activeHelpTopic by remember { mutableStateOf<CsvHelpTopic?>(null) }

    val statusMessage by viewModel.getStatusMessage().observeAsState()
    LaunchedEffect(statusMessage) {
        val message = statusMessage
        if (!message.isNullOrEmpty()) {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            viewModel.clearStatusMessage()
        }
    }

    val createHistoryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            viewModel.exportHistory(context, uri)
        }
    }

    val openHistoryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importHistory(context, uri)
        }
    }

    val createWeightLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBodyWeight(context, uri)
        }
    }

    val openWeightLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBodyWeight(context, uri)
        }
    }

    val vividBlue = RoutineColor.resolveComposeColor(RoutineColor.VIVID_BLUE, isDark)
    val vividGreen = RoutineColor.resolveComposeColor(RoutineColor.VIVID_GREEN, isDark)
    val vividPurple = RoutineColor.resolveComposeColor(RoutineColor.VIVID_PURPLE, isDark)
    val vividCyan = RoutineColor.resolveComposeColor(RoutineColor.VIVID_CYAN, isDark)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            Text(
                text = "Ajustes y Datos",
                color = MaterialTheme.colorScheme.onBackground,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(32.dp))

            SectionHeaderWithInfo(
                text = "Gestión de Datos (CSV)",
                color = vividBlue,
                infoContentDescription = "Información sobre CSV de historial",
                onInfoClick = { activeHelpTopic = CsvHelpTopic.HISTORY }
            )
            Spacer(modifier = Modifier.height(16.dp))

            SettingsActionButton(
                text = "Exportar Historial (CSV)",
                icon = Icons.Default.FileUpload,
                iconTint = vividBlue,
                onClick = {
                    val fileName = "gym_history_" +
                        SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date()) + ".csv"
                    createHistoryLauncher.launch(fileName)
                }
            )
            Spacer(modifier = Modifier.height(16.dp))

            SettingsActionButton(
                text = "Importar Historial (CSV)",
                icon = Icons.Default.FileDownload,
                iconTint = vividBlue,
                onClick = { openHistoryLauncher.launch(arrayOf("*/*")) }
            )
            Spacer(modifier = Modifier.height(24.dp))

            SettingsDivider(isDark = isDark)
            Spacer(modifier = Modifier.height(24.dp))

            SectionHeaderWithInfo(
                text = "Gestión de Datos - Peso Corporal",
                color = vividGreen,
                infoContentDescription = "Información sobre CSV de peso corporal",
                onInfoClick = { activeHelpTopic = CsvHelpTopic.BODY_WEIGHT }
            )
            Spacer(modifier = Modifier.height(16.dp))

            SettingsActionButton(
                text = "Exportar Peso (CSV)",
                icon = Icons.Default.FileUpload,
                iconTint = vividGreen,
                onClick = {
                    val fileName = "body_weight_" +
                        SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date()) + ".csv"
                    createWeightLauncher.launch(fileName)
                }
            )
            Spacer(modifier = Modifier.height(16.dp))

            SettingsActionButton(
                text = "Importar Peso (CSV)",
                icon = Icons.Default.FileDownload,
                iconTint = vividGreen,
                onClick = { openWeightLauncher.launch(arrayOf("*/*")) }
            )
            Spacer(modifier = Modifier.height(24.dp))

            SettingsDivider(isDark = isDark)
            Spacer(modifier = Modifier.height(24.dp))

            SectionHeader(
                text = "Rutina y Plan",
                color = vividPurple
            )
            Spacer(modifier = Modifier.height(16.dp))

            SettingsActionButton(
                text = "Cambiar / Editar Rutina",
                icon = Icons.Default.Edit,
                iconTint = vividPurple,
                onClick = onOpenMySplits
            )
            Spacer(modifier = Modifier.height(16.dp))

            SettingsActionButton(
                text = "Gestionar Ejercicios",
                icon = Icons.Default.FitnessCenter,
                iconTint = vividPurple,
                onClick = onOpenExercises
            )
            Spacer(modifier = Modifier.height(32.dp))

            SectionHeader(
                text = stringResource(R.string.theme_title),
                color = vividCyan
            )
            Spacer(modifier = Modifier.height(8.dp))

            ThemeSegmentedSelector(
                selectedTheme = selectedTheme,
                onThemeSelected = { mode ->
                    if (selectedTheme != mode) {
                        viewModel.setTheme(context, mode)
                        selectedTheme = mode
                        onThemeChanged(mode)
                    }
                }
            )
            Spacer(modifier = Modifier.height(32.dp))

            Spacer(modifier = Modifier.height(80.dp))
        }
    }

    activeHelpTopic?.let { topic ->
        val accentColor = if (topic == CsvHelpTopic.HISTORY) vividBlue else vividGreen
        CsvHelpDialog(
            topic = topic,
            accentColor = accentColor,
            onDismiss = { activeHelpTopic = null }
        )
    }
}

private enum class CsvHelpTopic {
    HISTORY,
    BODY_WEIGHT
}

@Composable
private fun SectionHeaderWithInfo(
    text: String,
    color: Color,
    infoContentDescription: String,
    onInfoClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SectionHeader(
            text = text,
            color = color,
            modifier = Modifier.weight(1f)
        )
        IconButton(
            onClick = onInfoClick,
            modifier = Modifier.size(32.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = infoContentDescription,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SectionHeader(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Text(
        text = text.uppercase(Locale.getDefault()),
        color = color,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        modifier = modifier
    )
}

@Composable
private fun SettingsDivider(isDark: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(
                if (isDark) Color(0x33FFFFFF) else MaterialTheme.colorScheme.outlineVariant
            )
    )
}

@Composable
private fun SettingsActionButton(
    text: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val cardColor = if (isDark) {
        MaterialTheme.colorScheme.surfaceContainer
    } else {
        MaterialTheme.colorScheme.surface
    }

    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(
            containerColor = cardColor,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
            focusedElevation = 0.dp,
            hoveredElevation = 0.dp,
            disabledElevation = 0.dp
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Start
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ThemeSegmentedSelector(
    selectedTheme: Int,
    onThemeSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val options = remember {
        listOf(
            Triple(SpotterThemeMode.DARK, R.string.theme_dark, Icons.Default.DarkMode),
            Triple(SpotterThemeMode.LIGHT, R.string.theme_light, Icons.Default.LightMode)
        )
    }

    SingleChoiceSegmentedButtonRow(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        options.forEachIndexed { index, (mode, labelRes, icon) ->
            val selected = selectedTheme == mode
            SegmentedButton(
                selected = selected,
                onClick = { onThemeSelected(mode) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    activeBorderColor = MaterialTheme.colorScheme.primary,
                    inactiveContainerColor = MaterialTheme.colorScheme.surface,
                    inactiveContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    inactiveBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                icon = {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                label = {
                    Text(
                        text = stringResource(labelRes),
                        fontSize = 14.sp,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            )
        }
    }
}

@Composable
private fun CsvHelpDialog(
    topic: CsvHelpTopic,
    accentColor: Color,
    onDismiss: () -> Unit
) {
    val isHistory = topic == CsvHelpTopic.HISTORY
    val title = if (isHistory) "Formato CSV · Historial" else "Formato CSV · Peso Corporal"
    val duplicateNotice = if (isHistory) {
        "Solo añade sesiones nuevas. Las existentes se omiten para evitar duplicados."
    } else {
        "Solo añade pesajes nuevos. Si ya existe uno en ±24 h, se omite."
    }
    val columns = if (isHistory) {
        listOf(
            "Fecha" to "20 de febrero de 2024",
            "Ejercicio" to "Press Banca",
            "Unidad" to "KG",
            "Rutina" to "Pecho A",
            "S1 Peso" to "100",
            "S1 Reps" to "12",
            "S2 Peso" to "100",
            "S2 Reps" to "10",
            "S3 Peso" to "95",
            "S3 Reps" to "8"
        )
    } else {
        listOf(
            "Fecha" to "1708456000000",
            "Fecha legible" to "20/02/2024 08:30",
            "Peso (kg)" to "75.5"
        )
    }
    val tipText = if (isHistory) {
        "Exporta primero para obtener una plantilla lista."
    } else {
        "Exporta primero para ver el formato exacto."
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(16.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(
                            color = accentColor.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accentColor.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = duplicateNotice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Estructura del archivo",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = accentColor
                    )
                    CsvPreviewTable(
                        columns = columns,
                        accentColor = accentColor
                    )
                    if (isHistory) {
                        Text(
                            text = "Desliza la tabla →",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.End)
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isHistory) {
                        CsvRuleRow(
                            icon = Icons.Default.FitnessCenter,
                            label = "Unidades",
                            badges = listOf("KG", "LBS", "PL"),
                            accentColor = accentColor
                        )
                        CsvRuleRow(
                            icon = Icons.Default.CalendarToday,
                            label = "Series",
                            badges = listOf("Hasta 3 por fila"),
                            accentColor = accentColor
                        )
                    } else {
                        CsvRuleRow(
                            icon = Icons.Default.CalendarToday,
                            label = "Fecha",
                            badges = listOf("Timestamp", "dd/MM/yyyy", "yyyy-MM-dd"),
                            accentColor = accentColor
                        )
                        CsvRuleRow(
                            icon = Icons.Default.MonitorWeight,
                            label = "Peso",
                            badges = listOf("1 – 300 kg"),
                            accentColor = accentColor
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lightbulb,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = tipText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp)
            ) {
                Text(text = stringResource(R.string.understood))
            }
        }
    )
}

@Composable
private fun CsvPreviewTable(
    columns: List<Pair<String, String>>,
    accentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .height(IntrinsicSize.Min)
        ) {
            columns.forEachIndexed { index, (header, sample) ->
                Column(modifier = Modifier.width(IntrinsicSize.Max)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(accentColor.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = header,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor,
                            maxLines = 1
                        )
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = sample,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
                if (index < columns.lastIndex) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(1.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    )
                }
            }
        }
    }
}

@Composable
private fun CsvRuleRow(
    icon: ImageVector,
    label: String,
    badges: List<String>,
    accentColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            badges.forEach { badge ->
                CsvValueBadge(text = badge, accentColor = accentColor)
            }
        }
    }
}

@Composable
private fun CsvValueBadge(
    text: String,
    accentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = accentColor.copy(alpha = 0.12f)
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = accentColor,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}
