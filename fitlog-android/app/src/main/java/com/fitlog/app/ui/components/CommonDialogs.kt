@file:OptIn(ExperimentalMaterial3Api::class)

package com.fitlog.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitlog.app.data.EXERCISE_CATEGORIES
import com.fitlog.app.data.ExerciseEntity
import com.fitlog.app.data.exerciseNamesEqual
import com.fitlog.app.data.formatSourceDateBadge
import com.fitlog.app.data.formatWeight
import com.fitlog.app.data.normalizeExerciseName
import com.fitlog.app.data.parseRepsInput
import com.fitlog.app.data.parseRepsStepInput
import com.fitlog.app.data.parseWeightInput
import com.fitlog.app.data.parseWeightStepInput
import com.fitlog.app.ui.theme.FailureActiveColor
import com.fitlog.app.ui.theme.PrevBadgeBgDark
import com.fitlog.app.ui.theme.PrevBadgeBgLight
import com.fitlog.app.ui.theme.PrevBadgeBorderDark
import com.fitlog.app.ui.theme.PrevBadgeBorderLight
import com.fitlog.app.ui.theme.PrevBadgeTextDark
import com.fitlog.app.ui.theme.PrevBadgeTextLight

@Composable
fun PrevWorkoutBadgeBox(
    sourceDate: String?,
    prevIsFailure: Boolean = false,
    prevNote: String? = null,
    onDismissFailure: (() -> Unit)? = null,
    onDismissNote: (() -> Unit)? = null
) {
    if (!prevIsFailure && prevNote.isNullOrBlank()) return

    val isDark = isSystemInDarkTheme()
    val bg = if (isDark) PrevBadgeBgDark else PrevBadgeBgLight
    val border = if (isDark) PrevBadgeBorderDark else PrevBadgeBorderLight
    val textColor = if (isDark) PrevBadgeTextDark else PrevBadgeTextLight
    val dateLabel = formatSourceDateBadge(sourceDate)
    val prefix = if (dateLabel.isNotEmpty()) "С прошлой трени ($dateLabel)" else "С прошлой трени"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        if (prevIsFailure) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$prefix: БЫЛ ОТКАЗ",
                    color = FailureActiveColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (onDismissFailure != null) {
                    IconButton(
                        onClick = onDismissFailure,
                        modifier = Modifier.size(22.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Скрыть прошлый отказ",
                            tint = textColor,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }

        if (!prevNote.isNullOrBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$prefix: $prevNote",
                    color = textColor,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f)
                )
                if (onDismissNote != null) {
                    IconButton(
                        onClick = onDismissNote,
                        modifier = Modifier.size(22.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Скрыть прошлую заметку",
                            tint = textColor,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WeightInputDialog(
    title: String,
    initialValue: String,
    onDismiss: () -> Unit,
    onConfirmWeight: (Double) -> Unit
) {
    var text by rememberSaveable { mutableStateOf(initialValue) }
    var errorMsg by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it
                        errorMsg = null
                    },
                    singleLine = true,
                    isError = errorMsg != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = parseWeightInput(text)
                    if (parsed == null) {
                        errorMsg = "Введите корректный вес от 0 до 10000 кг"
                    } else {
                        onConfirmWeight(parsed)
                    }
                }
            ) {
                Text("ОК")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}

@Composable
fun RepsInputDialog(
    title: String,
    initialValue: String,
    onDismiss: () -> Unit,
    onConfirmReps: (Int) -> Unit
) {
    var text by rememberSaveable { mutableStateOf(initialValue) }
    var errorMsg by rememberSaveable { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it
                        errorMsg = null
                    },
                    singleLine = true,
                    isError = errorMsg != null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = parseRepsInput(text)
                    if (parsed == null) {
                        errorMsg = "Введите целое число от 1 до 10000"
                    } else {
                        onConfirmReps(parsed)
                    }
                }
            ) {
                Text("ОК")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}

@Composable
fun NoteEditDialog(
    title: String,
    initialNote: String?,
    onDismiss: () -> Unit,
    onSave: (String?) -> Unit
) {
    var text by rememberSaveable { mutableStateOf(initialNote.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontSize = 18.sp, fontWeight = FontWeight.SemiBold) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("Введите заметку...") },
                minLines = 2,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = { onSave(text) }) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            Row {
                if (!initialNote.isNullOrBlank()) {
                    TextButton(onClick = { onSave(null) }) {
                        Text("Очистить", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Отмена")
                }
            }
        }
    )
}

@Composable
fun ExerciseFormDialog(
    existing: ExerciseEntity?,
    allExercises: List<ExerciseEntity>,
    onDismiss: () -> Unit,
    onSave: (name: String, category: String, weightStep: Double, repsStep: Int) -> Unit,
    onToggleArchive: ((Boolean) -> Unit)? = null
) {
    val stateKey = existing?.id ?: -1L
    var name by rememberSaveable(stateKey) { mutableStateOf(existing?.name ?: "") }
    var category by rememberSaveable(stateKey) {
        mutableStateOf(existing?.category ?: EXERCISE_CATEGORIES.first())
    }
    var weightStepText by rememberSaveable(stateKey) {
        mutableStateOf(if (existing != null) formatWeight(existing.weightStep) else "2.5")
    }
    var repsStepText by rememberSaveable(stateKey) {
        mutableStateOf(existing?.repsStep?.toString() ?: "1")
    }
    var errorText by rememberSaveable(stateKey) { mutableStateOf<String?>(null) }

    val matchingArchived = remember(name, allExercises, existing?.id) {
        if (existing != null || name.isBlank()) {
            null
        } else {
            allExercises.firstOrNull { ex ->
                ex.isArchived && exerciseNamesEqual(ex.name, name)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) "Новое упражнение" else "Настройка упражнения",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorText = null
                    },
                    label = { Text("Название") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (matchingArchived != null) {
                    Text(
                        text = "Упражнение с таким названием есть в архиве — при сохранении оно восстановится вместе с историей подходов.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text(
                    text = "Категория:",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    EXERCISE_CATEGORIES.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, fontSize = 12.sp) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = weightStepText,
                        onValueChange = {
                            weightStepText = it
                            errorText = null
                        },
                        label = { Text("Шаг веса (кг)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = repsStepText,
                        onValueChange = {
                            repsStepText = it
                            errorText = null
                        },
                        label = { Text("Шаг повт.") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp
                    )
                }

                if (existing != null && onToggleArchive != null) {
                    if (existing.isArchived) {
                        OutlinedButton(
                            onClick = { onToggleArchive(false) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Вернуть из архива в справочник")
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onToggleArchive(true) },
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Скрыть в архив")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = normalizeExerciseName(name)
                    val parsedWeightStep = parseWeightStepInput(weightStepText)
                    val parsedRepsStep = parseRepsStepInput(repsStepText)
                    val duplicateConflict = allExercises.firstOrNull { ex ->
                        ex.id != existing?.id &&
                            exerciseNamesEqual(ex.name, trimmed) &&
                            (!ex.isArchived || existing != null)
                    }
                    when {
                        trimmed.isEmpty() ->
                            errorText = "Введите название упражнения"
                        duplicateConflict != null ->
                            errorText = "Упражнение «${duplicateConflict.name}» уже существует"
                        parsedWeightStep == null ->
                            errorText = "Шаг веса должен быть больше 0 (от 0.05 до 500 кг)"
                        parsedRepsStep == null ->
                            errorText = "Шаг повторений должен быть от 1 до 100"
                        else -> onSave(trimmed, category, parsedWeightStep, parsedRepsStep)
                    }
                }
            ) {
                Text(if (matchingArchived != null) "Восстановить" else "Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}

@Composable
fun ExercisePickerSheet(
    title: String,
    exercises: List<ExerciseEntity>,
    allExercises: List<ExerciseEntity>,
    onDismiss: () -> Unit,
    onSelectExercise: (ExerciseEntity) -> Unit,
    onCreateAndSelect: (name: String, category: String, weightStep: Double, repsStep: Int) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("Все") }
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }

    val filtered = remember(exercises, query, selectedCategory) {
        exercises.filter { ex ->
            val matchesCat = selectedCategory == "Все" || ex.category == selectedCategory
            val matchesQuery = query.isBlank() || ex.name.contains(query.trim(), ignoreCase = true)
            matchesCat && matchesQuery
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                TextButton(onClick = { showCreateDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Своё")
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Поиск упражнения...") },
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
            }

            Spacer(Modifier.height(8.dp))

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Ничего не найдено. Нажмите «+ Своё», чтобы добавить.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(filtered, key = { it.id }) { ex ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectExercise(ex) }
                                .padding(vertical = 11.dp, horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ex.name, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                                Text(
                                    text = "${ex.category} • шаг ${formatWeight(ex.weightStep)} кг / ${ex.repsStep} повт.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Выбрать",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        HorizontalDivider()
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
                onCreateAndSelect(name, category, weightStep, repsStep)
            }
        )
    }
}
