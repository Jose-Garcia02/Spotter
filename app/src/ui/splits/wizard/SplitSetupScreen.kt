package com.josegarcia.appgym.ui.splits.wizard

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.josegarcia.appgym.ui.splits.*

@Composable
fun SetupSplitScreen(
    isInitialSetup: Boolean,
    onBack: (() -> Unit)?,
    onChooseClassic: () -> Unit,
    onChooseCustom: () -> Unit,
    onFinished: () -> Unit
) {
    if (onBack != null) {
        BackHandler { onBack?.invoke() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            if (!isInitialSetup) {
                IconButton(
                    onClick = onFinished,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                        .size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Cerrar",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Bienvenido a Spotter",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Elige cómo quieres empezar",
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(48.dp))

                SetupOptionCard(
                    title = "Splits Clásicos",
                    subtitle = "Upper/Lower, Push Pull Legs, Arnold...",
                    onClick = onChooseClassic
                )
                Spacer(modifier = Modifier.height(16.dp))
                SetupOptionCard(
                    title = "Híbrido / Mezcla",
                    subtitle = "Combina estilos para tu semana",
                    onClick = {
                        SetupWizardState.isHybrid = true
                        onChooseCustom()
                    }
                )
                Spacer(modifier = Modifier.height(16.dp))
                SetupOptionCard(
                    title = "Totalmente Personalizado",
                    subtitle = "Crea tu rutina desde cero",
                    onClick = {
                        SetupWizardState.isHybrid = false
                        onChooseCustom()
                    }
                )
            }
        }
    }
}

@Composable
private fun SetupOptionCard(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = setupCardColor(),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
        ) {
            Text(
                text = title,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
