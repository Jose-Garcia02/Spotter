package com.josegarcia.appgym.ui.train

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.lifecycle.viewmodel.compose.viewModel
import com.josegarcia.appgym.R
import com.josegarcia.appgym.data.tables.Routine
import com.josegarcia.appgym.ui.home.HomeViewModel
import com.josegarcia.appgym.ui.theme.*
import com.josegarcia.appgym.util.*

private val RoutineCardShape = RoundedCornerShape(16.dp)
private val FabShape = RoundedCornerShape(16.dp)

private fun trainTextStyle(
    fontSize: TextUnit,
    lineHeight: TextUnit,
    fontWeight: FontWeight = FontWeight.Normal,
    color: Color = Color.Unspecified
): TextStyle = TextStyle(
    color = color,
    fontSize = fontSize,
    lineHeight = lineHeight,
    fontWeight = fontWeight,
    letterSpacing = 0.sp
)

@Composable
fun TrainScreen(
    onOpenRoutine: (routineId: Long, routineName: String) -> Unit,
    onOpenMySplits: () -> Unit,
    viewModel: HomeViewModel = viewModel()
) {
    val routines by viewModel.getActiveRoutines().observeAsState(emptyList())

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = stringResource(R.string.home_title),
                modifier = Modifier.padding(bottom = 16.dp),
                style = trainTextStyle(
                    fontSize = 24.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            )

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 84.dp)
            ) {
                items(routines, key = { it.id }) { routine ->
                    RoutineGridCard(
                        routine = routine,
                        modifier = Modifier
                            .padding(8.dp)
                            .height(120.dp),
                        onClick = {
                            if (Constants.ROUTINE_FREE == routine.name) {
                                onOpenRoutine(-1L, Constants.ROUTINE_FREE)
                            } else {
                                onOpenRoutine(routine.id.toLong(), routine.name ?: "")
                            }
                        }
                    )
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { onOpenRoutine(-1L, Constants.ROUTINE_FREE) },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp),
            shape = FabShape,
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            elevation = FloatingActionButtonDefaults.elevation(
                defaultElevation = 2.dp,
                pressedElevation = 4.dp
            ),
            icon = {
                Icon(
                    imageVector = Icons.Filled.FitnessCenter,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            },
            text = {
                Text(
                    text = "Entrenamiento libre",
                    fontWeight = FontWeight.SemiBold
                )
            }
        )
    }
}

@Composable
private fun RoutineGridCard(
    routine: Routine,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val cardColor = remember(routine.colorKey, isDark) {
        RoutineColor.resolveComposeColor(routine.colorKey, isDark)
    }

    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoutineCardShape,
        colors = CardDefaults.cardColors(containerColor = cardColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = routine.name ?: "",
                textAlign = TextAlign.Center,
                style = trainTextStyle(
                    fontSize = 20.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.background
                )
            )
        }
    }
}
