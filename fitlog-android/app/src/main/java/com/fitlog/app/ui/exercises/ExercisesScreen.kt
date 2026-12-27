@file:OptIn(ExperimentalMaterial3Api::class)

package com.fitlog.app.ui.exercises

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitlog.app.data.EXERCISE_CATEGORIES
import com.fitlog.app.data.formatWeight
import com.fitlog.app.ui.components.ExerciseFormDialog
import com.fitlog.app.viewmodel.FitLogViewModel
import com.fitlog.app.viewmodel.UiEvent
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val ARCHIVE_CHIP = "Архив"

@Composable
fun ExercisesScreen(viewModel: FitLogViewModel) {
    val allExercises by viewModel.allExercises.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var query by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("Все") }
    var editingExerciseId by rememberSaveable { mutableStateOf<Long?>(null) }
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }
    var showBackupDialog by rememberSaveable { mutableStateOf(false) }
    var pendingImportJson by rememberSaveable { mutableStateOf<String?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.uiEvents.collect { event ->
            val msg = when (event) {
                is UiEvent.Message -> event.text
                is UiEvent.UndoableDelete -> event.text
            }
            snackbarHostState.showSnackbar(msg)
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupJson(
                onReady = { jsonText ->
                    scope.launch {
                        try {
                            withContext(Dispatchers.IO) {
                                context.contentResolver.openOutputStream(uri)?.use { out ->
                                    out.write(jsonText.toByteArray(Charsets.UTF_8))
                                } ?: error("Не удалось открыть файл для записи")
                            }
                        } catch (_: Exception) {
                            snackbarHostState.showSnackbar("Ошибка записи файла резервной копии")
                        }
                    }
                },
                onError = { errMsg ->
                    scope.launch { snackbarHostState.showSnackbar(errMsg) }
                }
            )
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val content = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            input.bufferedReader(Charsets.UTF_8).readText()
                        }
                    }
                    if (!content.isNullOrBlank()) {
                        pendingImportJson = content
                    } else {
                        snackbarHostState.showSnackbar("Выбранный файл пуст")
                    }
                } catch (_: Exception) {
                    snackbarHostState.showSnackbar("Не удалось прочитать выбранный файл")
                }
            }
        }
    }

    val archivedCount = remember(allExercises) { allExercises.count { it.isArchived } }

    val filtered = remember(allExercises, query, selectedCategory) {
        allExercises.filter { ex ->
            val catOk = when (selectedCategory) {
                ARCHIVE_CHIP -> ex.isArchived
                "Все" -> !ex.isArchived
                else -> !ex.isArchived && ex.category == selectedCategory
            }
            val queryOk = query.isBlank() || ex.name.contains(query.trim(), ignoreCase = true)
            catOk && queryOk
        }
    }

    val editingExercise = remember(allExercises, editingExerciseId) {
        editingExerciseId?.let { targetId -> allExercises.firstOrNull { it.id == targetId } }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showCreateDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Добавить упражнение")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Справочник и шаги",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = { showBackupDialog = true },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("Бэкап JSON", fontSize = 12.sp)
                }
            }

            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Поиск по названию...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                (listOf("Все") + EXERCISE_CATEGORIES).forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat, fontSize = 12.sp) }
                    )
                }
                if (archivedCount > 0 || selectedCategory == ARCHIVE_CHIP) {
                    FilterChip(
                        selected = selectedCategory == ARCHIVE_CHIP,
                        onClick = { selectedCategory = ARCHIVE_CHIP },
                        label = { Text("Архив ($archivedCount)", fontSize = 12.sp) }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (selectedCategory == ARCHIVE_CHIP) {
                            "В архиве нет скрытых упражнений"
                        } else {
                            "Упражнения не найдены"
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 76.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filtered, key = { it.id }) { ex ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingExerciseId = ex.id }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (ex.isArchived) "${ex.name} (в архиве)" else ex.name,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${ex.category} • Шаг кнопок: ${formatWeight(ex.weightStep)} кг / ${ex.repsStep} повт.",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (ex.isArchived) {
                                    TextButton(
                                        onClick = { viewModel.setExerciseArchived(ex.id, false) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = "Вернуть"
                                        )
                                        Text(" Вернуть", fontSize = 12.sp)
                                    }
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Настроить",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        ExerciseFormDialog(
            existing = null,
            allExercises = allExercises,
            onDismiss = { showCreateDialog = false },
            onSave = { name, category, weightStep, repsStep ->
                showCreateDialog = false
                viewModel.saveExercise(null, name, category, weightStep, repsStep)
            }
        )
    }

    if (editingExercise != null) {
        ExerciseFormDialog(
            existing = editingExercise,
            allExercises = allExercises,
            onDismiss = { editingExerciseId = null },
            onSave = { name, category, weightStep, repsStep ->
                editingExerciseId = null
                viewModel.saveExercise(editingExercise.id, name, category, weightStep, repsStep)
            },
            onToggleArchive = { archiveFlag ->
                editingExerciseId = null
                viewModel.setExerciseArchived(editingExercise.id, archiveFlag)
            }
        )
    }

    if (showBackupDialog) {
        AlertDialog(
            onDismissRequest = { showBackupDialog = false },
            title = { Text("Резервная копия данных", fontSize = 18.sp, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Сохраните всю историю тренировок, суперсеты, заметки и настройки шагов в JSON-файл или восстановите их из файла.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            showBackupDialog = false
                            val suggestedName = "fitlog-backup-${LocalDate.now()}.json"
                            exportLauncher.launch(suggestedName)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Экспортировать в файл (.json)")
                    }
                    OutlinedButton(
                        onClick = {
                            showBackupDialog = false
                            importLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Импортировать из файла (.json)")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showBackupDialog = false }) {
                    Text("Закрыть")
                }
            }
        )
    }

    if (pendingImportJson != null) {
        val jsonToImport = pendingImportJson!!
        AlertDialog(
            onDismissRequest = { pendingImportJson = null },
            title = { Text("Режим импорта тренировок", fontSize = 17.sp, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "Как поступить, если на некоторые даты в приложении уже записаны тренировки?",
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            pendingImportJson = null
                            viewModel.importBackupJson(jsonToImport, replaceExistingDates = true)
                        }
                    ) {
                        Text("Заменить совпавшие", fontSize = 12.sp)
                    }
                    Button(
                        onClick = {
                            pendingImportJson = null
                            viewModel.importBackupJson(jsonToImport, replaceExistingDates = false)
                        }
                    ) {
                        Text("Только пустые дни", fontSize = 12.sp)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportJson = null }) {
                    Text("Отмена")
                }
            }
        )
    }
}
