package com.fitlog.app.ui.workout

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitlog.app.data.ExerciseEntity
import com.fitlog.app.data.SaveExerciseResult
import com.fitlog.app.data.SetWithSupersetItems
import com.fitlog.app.data.SupersetItemWithExercise
import com.fitlog.app.data.WorkoutExerciseWithDetails
import com.fitlog.app.data.formatHeaderDate
import com.fitlog.app.data.formatWeight
import com.fitlog.app.ui.components.ExercisePickerSheet
import com.fitlog.app.ui.components.NoteEditDialog
import com.fitlog.app.ui.components.PrevWorkoutBadgeBox
import com.fitlog.app.ui.components.RepsInputDialog
import com.fitlog.app.ui.components.WeightInputDialog
import com.fitlog.app.ui.theme.FailureActiveColor
import com.fitlog.app.viewmodel.AppTab
import com.fitlog.app.viewmodel.FitLogViewModel
import com.fitlog.app.viewmodel.UiEvent
import java.time.LocalDate

@Composable
fun WorkoutScreen(viewModel: FitLogViewModel) {
    val activeDate by viewModel.activeWorkoutDate.collectAsState()
    val workout by viewModel.activeWorkout.collectAsState()
    val exercisesCatalog by viewModel.exercises.collectAsState()
    val allExercises by viewModel.allExercises.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    var showAddExerciseSheet by rememberSaveable { mutableStateOf(false) }
    var supersetTargetSetId by rememberSaveable { mutableStateOf<Long?>(null) }
    var confirmClearDay by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.uiEvents.collect { event ->
            snackbarHostState.currentSnackbarData?.dismiss()
            when (event) {
                is UiEvent.Message -> {
                    snackbarHostState.showSnackbar(
                        message = event.text,
                        duration = SnackbarDuration.Short
                    )
                }
                is UiEvent.UndoableDelete -> {
                    val res = snackbarHostState.showSnackbar(
                        message = event.text,
                        actionLabel = "Отменить",
                        duration = SnackbarDuration.Short
                    )
                    if (res == SnackbarResult.ActionPerformed) {
                        viewModel.undoLastDelete()
                    }
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Date Bar
            Surface(
                tonalElevation = 2.dp,
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { viewModel.shiftActiveDate(-1) }) {
                        Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Предыдущий день")
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { viewModel.goToToday() },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = formatHeaderDate(activeDate),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (activeDate != LocalDate.now()) {
                            Text(
                                text = "Нажмите, чтобы вернуться на сегодня",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    IconButton(onClick = { viewModel.shiftActiveDate(1) }) {
                        Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Следующий день")
                    }

                    if (workout != null && workout!!.exercises.isNotEmpty()) {
                        IconButton(onClick = { confirmClearDay = true }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Очистить тренировку",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            val currentExercises = workout?.exercises.orEmpty()

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 68.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (currentExercises.isEmpty()) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 20.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Тренировка пока пуста",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Добавьте первое упражнение или скопируйте прошлую тренировку из календаря.",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { showAddExerciseSheet = true }) {
                                        Icon(
                                            Icons.Default.Add,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Упражнение")
                                    }
                                    OutlinedButton(onClick = { viewModel.selectTab(AppTab.CALENDAR) }) {
                                        Icon(
                                            Icons.Default.DateRange,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Из календаря")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(currentExercises, key = { it.workoutExercise.id }) { exDetails ->
                        WorkoutExerciseCard(
                            details = exDetails,
                            viewModel = viewModel,
                            onRequestAddSuperset = { setId -> supersetTargetSetId = setId }
                        )
                    }

                    item {
                        Button(
                            onClick = { showAddExerciseSheet = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Добавить упражнение")
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(8.dp)
        )
    }

    if (showAddExerciseSheet) {
        ExercisePickerSheet(
            title = "Добавить упражнение",
            exercises = exercisesCatalog,
            allExercises = allExercises,
            onDismiss = { showAddExerciseSheet = false },
            onSelectExercise = { ex ->
                showAddExerciseSheet = false
                viewModel.addExerciseToActiveWorkout(ex.id)
            },
            onCreateAndSelect = { name, category, weightStep, repsStep ->
                showAddExerciseSheet = false
                viewModel.saveExercise(null, name, category, weightStep, repsStep) { res ->
                    val targetId = when (res) {
                        is SaveExerciseResult.Saved -> res.id
                        is SaveExerciseResult.DuplicateActive -> res.existingId
                    }
                    viewModel.addExerciseToActiveWorkout(targetId)
                }
            }
        )
    }

    if (supersetTargetSetId != null) {
        val targetSetId = supersetTargetSetId!!
        ExercisePickerSheet(
            title = "Добавить в суперсет подхода",
            exercises = exercisesCatalog,
            allExercises = allExercises,
            onDismiss = { supersetTargetSetId = null },
            onSelectExercise = { ex ->
                supersetTargetSetId = null
                viewModel.addSupersetItem(targetSetId, ex.id)
            },
            onCreateAndSelect = { name, category, weightStep, repsStep ->
                supersetTargetSetId = null
                viewModel.saveExercise(null, name, category, weightStep, repsStep) { res ->
                    val exId = when (res) {
                        is SaveExerciseResult.Saved -> res.id
                        is SaveExerciseResult.DuplicateActive -> res.existingId
                    }
                    viewModel.addSupersetItem(targetSetId, exId)
                }
            }
        )
    }

    if (confirmClearDay) {
        AlertDialog(
            onDismissRequest = { confirmClearDay = false },
            title = { Text("Удалить тренировку?") },
            text = { Text("Все упражнения и подходы за выбранный день будут удалены.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmClearDay = false
                        viewModel.deleteEntireWorkout(activeDate)
                    }
                ) {
                    Text("Удалить")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearDay = false }) {
                    Text("Отмена")
                }
            }
        )
    }
}

@Composable
private fun WorkoutExerciseCard(
    details: WorkoutExerciseWithDetails,
    viewModel: FitLogViewModel,
    onRequestAddSuperset: (Long) -> Unit
) {
    val we = details.workoutExercise
    val exercise = details.exercise
    var showExNoteDialog by rememberSaveable(we.id) { mutableStateOf(false) }
    var confirmDeleteEx by rememberSaveable(we.id) { mutableStateOf(false) }

    Card(
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = exercise.name,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${exercise.category} • шаг ${formatWeight(exercise.weightStep)} кг / ${exercise.repsStep} повт.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                TextButton(
                    onClick = { showExNoteDialog = true },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Заметка упражнения",
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text("Заметка", fontSize = 12.sp)
                }

                IconButton(
                    onClick = { confirmDeleteEx = true },
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Удалить упражнение",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            PrevWorkoutBadgeBox(
                sourceDate = we.prevSourceDate,
                prevIsFailure = false,
                prevNote = we.prevNote,
                onDismissNote = { viewModel.dismissWorkoutExercisePrevNote(we.id) }
            )

            if (!we.note.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                        .clickable { showExNoteDialog = true }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "Заметка: ${we.note}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(Modifier.height(6.dp))

            details.sets.forEachIndexed { index, setDetails ->
                if (index > 0) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                }
                WorkoutSetBlock(
                    setDetails = setDetails,
                    parentExercise = exercise,
                    viewModel = viewModel,
                    onRequestAddSuperset = { onRequestAddSuperset(setDetails.set.id) }
                )
            }

            Spacer(Modifier.height(8.dp))

            FilledTonalButton(
                onClick = { viewModel.addSet(we.id, exercise.id) },
                contentPadding = PaddingValues(vertical = 6.dp, horizontal = 12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(4.dp))
                Text("+ Подход", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (showExNoteDialog) {
        NoteEditDialog(
            title = "Заметка к упражнению",
            initialNote = we.note,
            onDismiss = { showExNoteDialog = false },
            onSave = { updated ->
                showExNoteDialog = false
                viewModel.updateWorkoutExerciseNote(we.id, updated)
            }
        )
    }

    if (confirmDeleteEx) {
        AlertDialog(
            onDismissRequest = { confirmDeleteEx = false },
            title = { Text("Удалить упражнение?") },
            text = { Text("Упражнение «${exercise.name}» и его подходы за этот день будут удалены.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDeleteEx = false
                        viewModel.deleteWorkoutExercise(we.id, we.workoutId)
                    }
                ) {
                    Text("Удалить")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteEx = false }) {
                    Text("Отмена")
                }
            }
        )
    }
}

@Composable
private fun WorkoutSetBlock(
    setDetails: SetWithSupersetItems,
    parentExercise: ExerciseEntity,
    viewModel: FitLogViewModel,
    onRequestAddSuperset: () -> Unit
) {
    val s = setDetails.set
    var showWeightInput by rememberSaveable(s.id) { mutableStateOf(false) }
    var showRepsInput by rememberSaveable(s.id) { mutableStateOf(false) }
    var showNoteDialog by rememberSaveable(s.id) { mutableStateOf(false) }
    var confirmDeleteSupersetSet by rememberSaveable(s.id) { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "#${s.position}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            StepperBox(
                valueLabel = "${formatWeight(s.weight)} кг",
                onMinus = { viewModel.adjustSetWeight(s.id, -parentExercise.weightStep) },
                onPlus = { viewModel.adjustSetWeight(s.id, parentExercise.weightStep) },
                onTapValue = { showWeightInput = true },
                modifier = Modifier.weight(1.08f)
            )

            StepperBox(
                valueLabel = "${s.reps} повт",
                onMinus = { viewModel.adjustSetReps(s.id, -parentExercise.repsStep) },
                onPlus = { viewModel.adjustSetReps(s.id, parentExercise.repsStep) },
                onTapValue = { showRepsInput = true },
                modifier = Modifier.weight(0.92f)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FailureTogglePill(
                checked = s.isFailure,
                onToggle = { viewModel.toggleSetFailure(s.id, !s.isFailure) }
            )

            SmallActionPill(
                label = if (s.note.isNullOrBlank()) "Заметка" else "Заметка •",
                highlighted = !s.note.isNullOrBlank(),
                onClick = { showNoteDialog = true }
            )

            SmallActionPill(
                label = "+ Суперсет",
                highlighted = setDetails.supersetItems.isNotEmpty(),
                onClick = onRequestAddSuperset
            )

            Spacer(Modifier.weight(1f))

            IconButton(
                onClick = {
                    if (setDetails.supersetItems.isNotEmpty()) {
                        confirmDeleteSupersetSet = true
                    } else {
                        viewModel.deleteSet(s.id, s.position)
                    }
                },
                modifier = Modifier.size(26.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Удалить подход",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        PrevWorkoutBadgeBox(
            sourceDate = s.prevSourceDate,
            prevIsFailure = s.prevIsFailure,
            prevNote = s.prevNote,
            onDismissFailure = { viewModel.dismissSetPrevFailure(s.id) },
            onDismissNote = { viewModel.dismissSetPrevNote(s.id) }
        )

        if (!s.note.isNullOrBlank()) {
            Text(
                text = "Заметка: ${s.note}",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 3.dp)
                    .clickable { showNoteDialog = true }
            )
        }

        if (setDetails.supersetItems.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, start = 10.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(6.dp)
                    )
                    .padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Суперсет внутри подхода #${s.position}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "+ Ещё упражнение",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable { onRequestAddSuperset() }
                    )
                }

                setDetails.supersetItems.forEachIndexed { subIdx, subDetails ->
                    if (subIdx > 0) {
                        HorizontalDivider()
                    }
                    SupersetItemRow(
                        subDetails = subDetails,
                        parentSetId = s.id,
                        viewModel = viewModel
                    )
                }
            }
        }
    }

    if (showWeightInput) {
        WeightInputDialog(
            title = "Вес (кг) — ${parentExercise.name}",
            initialValue = formatWeight(s.weight),
            onDismiss = { showWeightInput = false },
            onConfirmWeight = { parsed ->
                showWeightInput = false
                viewModel.setSetWeight(s.id, parsed)
            }
        )
    }

    if (showRepsInput) {
        RepsInputDialog(
            title = "Повторения — ${parentExercise.name}",
            initialValue = s.reps.toString(),
            onDismiss = { showRepsInput = false },
            onConfirmReps = { parsed ->
                showRepsInput = false
                viewModel.setSetReps(s.id, parsed)
            }
        )
    }

    if (showNoteDialog) {
        NoteEditDialog(
            title = "Заметка к подходу #${s.position}",
            initialNote = s.note,
            onDismiss = { showNoteDialog = false },
            onSave = { updated ->
                showNoteDialog = false
                viewModel.updateSetNote(s.id, updated)
            }
        )
    }

    if (confirmDeleteSupersetSet) {
        AlertDialog(
            onDismissRequest = { confirmDeleteSupersetSet = false },
            title = { Text("Удалить подход #${s.position}?") },
            text = {
                Text("Внутри этого подхода есть суперсет (${setDetails.supersetItems.size} шт.). Удалить подход вместе с суперсетом?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        confirmDeleteSupersetSet = false
                        viewModel.deleteSet(s.id, s.position)
                    }
                ) {
                    Text("Удалить")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteSupersetSet = false }) {
                    Text("Отмена")
                }
            }
        )
    }
}

@Composable
private fun SupersetItemRow(
    subDetails: SupersetItemWithExercise,
    parentSetId: Long,
    viewModel: FitLogViewModel
) {
    val item = subDetails.item
    val ex = subDetails.exercise
    var showWeightInput by rememberSaveable(item.id) { mutableStateOf(false) }
    var showRepsInput by rememberSaveable(item.id) { mutableStateOf(false) }
    var showNoteDialog by rememberSaveable(item.id) { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${ex.name} (шаг ${formatWeight(ex.weightStep)} кг)",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "+ Повтор",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clickable { viewModel.addSupersetItem(parentSetId, ex.id) }
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
            IconButton(
                onClick = { viewModel.deleteSupersetItem(item.id, ex.name) },
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Удалить из суперсета",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        Spacer(Modifier.height(3.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StepperBox(
                valueLabel = "${formatWeight(item.weight)} кг",
                onMinus = { viewModel.adjustSupersetWeight(item.id, -ex.weightStep) },
                onPlus = { viewModel.adjustSupersetWeight(item.id, ex.weightStep) },
                onTapValue = { showWeightInput = true },
                modifier = Modifier.weight(1.08f)
            )
            StepperBox(
                valueLabel = "${item.reps} повт",
                onMinus = { viewModel.adjustSupersetReps(item.id, -ex.repsStep) },
                onPlus = { viewModel.adjustSupersetReps(item.id, ex.repsStep) },
                onTapValue = { showRepsInput = true },
                modifier = Modifier.weight(0.92f)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FailureTogglePill(
                checked = item.isFailure,
                onToggle = { viewModel.toggleSupersetFailure(item.id, !item.isFailure) }
            )
            SmallActionPill(
                label = if (item.note.isNullOrBlank()) "Заметка" else "Заметка •",
                highlighted = !item.note.isNullOrBlank(),
                onClick = { showNoteDialog = true }
            )
        }

        PrevWorkoutBadgeBox(
            sourceDate = item.prevSourceDate,
            prevIsFailure = item.prevIsFailure,
            prevNote = item.prevNote,
            onDismissFailure = { viewModel.dismissSupersetPrevFailure(item.id) },
            onDismissNote = { viewModel.dismissSupersetPrevNote(item.id) }
        )

        if (!item.note.isNullOrBlank()) {
            Text(
                text = "Заметка: ${item.note}",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp)
                    .clickable { showNoteDialog = true }
            )
        }
    }

    if (showWeightInput) {
        WeightInputDialog(
            title = "Вес (кг) — ${ex.name}",
            initialValue = formatWeight(item.weight),
            onDismiss = { showWeightInput = false },
            onConfirmWeight = { parsed ->
                showWeightInput = false
                viewModel.setSupersetWeight(item.id, parsed)
            }
        )
    }

    if (showRepsInput) {
        RepsInputDialog(
            title = "Повторения — ${ex.name}",
            initialValue = item.reps.toString(),
            onDismiss = { showRepsInput = false },
            onConfirmReps = { parsed ->
                showRepsInput = false
                viewModel.setSupersetReps(item.id, parsed)
            }
        )
    }

    if (showNoteDialog) {
        NoteEditDialog(
            title = "Заметка (${ex.name})",
            initialNote = item.note,
            onDismiss = { showNoteDialog = false },
            onSave = { updated ->
                showNoteDialog = false
                viewModel.updateSupersetNote(item.id, updated)
            }
        )
    }
}

@Composable
private fun StepperBox(
    valueLabel: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    onTapValue: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(6.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(6.dp)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(32.dp)
                .height(34.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable(onClick = onMinus),
            contentAlignment = Alignment.Center
        ) {
            Text("−", fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .height(34.dp)
                .clickable(onClick = onTapValue),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = valueLabel,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box(
            modifier = Modifier
                .width(32.dp)
                .height(34.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable(onClick = onPlus),
            contentAlignment = Alignment.Center
        ) {
            Text("+", fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun FailureTogglePill(
    checked: Boolean,
    onToggle: () -> Unit
) {
    val bg = if (checked) FailureActiveColor else Color.Transparent
    val border = if (checked) FailureActiveColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    val contentColor = if (checked) Color.White else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(5.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = if (checked) "✓ В отказ" else "В отказ",
            fontSize = 11.sp,
            fontWeight = if (checked) FontWeight.Bold else FontWeight.Normal,
            color = contentColor
        )
    }
}

@Composable
private fun SmallActionPill(
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit
) {
    val border = if (highlighted) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    }
    val textColor = if (highlighted) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .border(1.dp, border, RoundedCornerShape(5.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Normal,
            color = textColor
        )
    }
}
