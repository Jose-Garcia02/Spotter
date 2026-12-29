package com.josegarcia.appgym.ui.splits

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.josegarcia.appgym.data.database.AppDatabase
import com.josegarcia.appgym.data.tables.Split
import com.josegarcia.appgym.ui.shared.SpotterConfirmDialog

@Composable
fun MySplitsScreen(
    onBack: () -> Unit,
    onCreateSplit: () -> Unit,
    onEditSplit: (splitId: Long) -> Unit
) {
    val context = LocalContext.current
    val splitDao = remember { AppDatabase.getDatabase(context).splitDao() }
    val splits by splitDao.getUserSplitsLiveData().observeAsState(initial = emptyList<Split>())
    var splitToDelete by remember { mutableStateOf<Split?>(null) }

    BackHandler { onBack() }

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
        ) {
            Text(
                text = "Mis Planes",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 48.dp, bottom = 24.dp)
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(8.dp)
            ) {
                items(splits, key = { it.id }) { split ->
                    SplitSummaryCard(
                        split = split,
                        onClick = { onEditSplit(split.id.toLong()) },
                        showDelete = true,
                        onDelete = { splitToDelete = split }
                    )
                }
            }

            Button(
                onClick = onCreateSplit,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                contentPadding = PaddingValues(16.dp)
            ) {
                Text(
                    text = "Crear Nuevo Plan",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }

    splitToDelete?.let { split ->
        SpotterConfirmDialog(
            title = "Eliminar Plan",
            message = "¿Estás seguro de eliminar este plan? Se perderán las rutinas asociadas.",
            confirmText = "Eliminar",
            isDestructive = true,
            onConfirm = {
                AppDatabase.databaseWriteExecutor.execute {
                    splitDao.delete(split)
                }
                splitToDelete = null
            },
            onDismiss = { splitToDelete = null }
        )
    }
}
