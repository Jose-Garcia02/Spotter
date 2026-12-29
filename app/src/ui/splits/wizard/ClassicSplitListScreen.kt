package com.josegarcia.appgym.ui.splits.wizard

import android.widget.Toast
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
import com.josegarcia.appgym.ui.splits.SplitSummaryCard

@Composable
fun ClassicSplitListScreen(
    isInitialSetup: Boolean,
    onBack: () -> Unit,
    onSelectTemplate: (templateType: String) -> Unit
) {
    val context = LocalContext.current
    val splitDao = remember { AppDatabase.getDatabase(context).splitDao() }
    val templates by splitDao.getTemplateSplitsLiveData().observeAsState(initial = emptyList<Split>())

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
                text = "Elige un Plan",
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
                items(templates, key = { it.id }) { template ->
                    SplitSummaryCard(
                        split = template,
                        onClick = {
                            Toast.makeText(context, "Preparando borrador...", Toast.LENGTH_SHORT).show()
                            onSelectTemplate(template.name ?: "")
                        }
                    )
                }
            }
        }
    }
}
