package com.fitlog.app.ui.calendar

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitlog.app.data.WorkoutExerciseWithDetails
import com.fitlog.app.data.formatHeaderDate
import com.fitlog.app.data.formatWeight
import com.fitlog.app.viewmodel.FitLogViewModel
import java.time.LocalDate
import java.time.YearMonth

private val MONTH_NAMES_RU = listOf(
    "Январь", "Февраль", "Март", "Апрель", "Май", "Июнь",
    "Июль", "Август", "Сентябрь", "Октябрь", "Ноябрь", "Декабрь"
)

private val WEEKDAYS_RU = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

private fun formatYearMonthRu(ym: YearMonth): String {
    return "${MONTH_NAMES_RU[ym.monthValue - 1]} ${ym.year}"
}

@Composable
fun CalendarScreen(viewModel: FitLogViewModel) {
    val month by viewModel.calendarMonth.collectAsState()
    val selectedDate by viewModel.calendarSelectedDate.collectAsState()
    val workoutDates by viewModel.workoutDates.collectAsState()
    val previewWorkout by viewModel.calendarPreviewWorkout.collectAsState()

    var showCopyDialog by rememberSaveable { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                MonthGrid(
                    yearMonth = month,
                    selectedDate = selectedDate,
                    workoutDates = workoutDates,
                    onPrevMonth = { viewModel.shiftCalendarMonth(-1) },
                    onNextMonth = { viewModel.shiftCalendarMonth(1) },
                    onSelectDate = { viewModel.selectCalendarDate(it) }
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatHeaderDate(selectedDate),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                if (selectedDate != LocalDate.now()) {
                    TextButton(onClick = { viewModel.selectCalendarDate(LocalDate.now()) }) {
                        Text("На сегодня", fontSize = 12.sp)
                    }
                }
            }
        }

        val exercises = previewWorkout?.exercises.orEmpty()
        if (exercises.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "В этот день тренировок не записано",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(onClick = { viewModel.openDateInWorkout(selectedDate) }) {
                            Text("Начать тренировку в этот день")
                        }
                    }
                }
            }
        } else {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.openDateInWorkout(selectedDate) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Открыть день")
                    }
                    Button(
                        onClick = { showCopyDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Скопировать")
                    }
                }
            }

            items(exercises, key = { it.workoutExercise.id }) { exDetails ->
                CalendarExerciseSummaryCard(exDetails)
            }
        }
    }

    if (showCopyDialog) {
        CopyWorkoutDialog(
            sourceDate = selectedDate,
            workoutDates = workoutDates,
            onDismiss = { showCopyDialog = false },
            onConfirmCopy = { targetDate, replaceExisting ->
                showCopyDialog = false
                viewModel.copyWorkout(
                    sourceDate = selectedDate,
                    targetDate = targetDate,
                    replaceExisting = replaceExisting
                )
            }
        )
    }
}

@Composable
fun MonthGrid(
    yearMonth: YearMonth,
    selectedDate: LocalDate,
    workoutDates: Set<String>,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (LocalDate) -> Unit
) {
    val today = LocalDate.now()
    val firstDayOfMonth = yearMonth.atDay(1)
    val leadingEmpty = firstDayOfMonth.dayOfWeek.value - 1
    val daysInMonth = yearMonth.lengthOfMonth()
    val totalCells = ((leadingEmpty + daysInMonth + 6) / 7) * 7

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onPrevMonth) {
                Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Предыдущий месяц")
            }
            Text(
                text = formatYearMonthRu(yearMonth),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = onNextMonth) {
                Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Следующий месяц")
            }
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            WEEKDAYS_RU.forEach { wd ->
                Text(
                    text = wd,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        for (week in 0 until (totalCells / 7)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
            ) {
                for (dow in 0 until 7) {
                    val cellIndex = week * 7 + dow
                    val dayNum = cellIndex - leadingEmpty + 1
                    if (dayNum < 1 || dayNum > daysInMonth) {
                        Spacer(modifier = Modifier.weight(1f).height(40.dp))
                    } else {
                        val date = yearMonth.atDay(dayNum)
                        val isSelected = date == selectedDate
                        val isToday = date == today
                        val hasWorkout = workoutDates.contains(date.toString())

                        val bgColor = when {
                            isSelected -> MaterialTheme.colorScheme.primary
                            isToday -> MaterialTheme.colorScheme.primaryContainer
                            else -> Color.Transparent
                        }
                        val textColor = when {
                            isSelected -> MaterialTheme.colorScheme.onPrimary
                            isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                            else -> MaterialTheme.colorScheme.onSurface
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .padding(horizontal = 2.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(bgColor)
                                .clickable { onSelectDate(date) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = dayNum.toString(),
                                fontSize = 13.sp,
                                fontWeight = if (isSelected || isToday || hasWorkout) FontWeight.Bold else FontWeight.Normal,
                                color = textColor
                            )
                            Spacer(Modifier.height(2.dp))
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            !hasWorkout -> Color.Transparent
                                            isSelected -> MaterialTheme.colorScheme.onPrimary
                                            else -> MaterialTheme.colorScheme.primary
                                        }
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarExerciseSummaryCard(details: WorkoutExerciseWithDetails) {
    val we = details.workoutExercise
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = details.exercise.name,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )

            if (!we.note.isNullOrBlank()) {
                Text(
                    text = "Заметка: ${we.note}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            details.sets.forEach { setDetails ->
                val s = setDetails.set
                val failTag = if (s.isFailure) " • В отказ" else ""
                val noteTag = if (!s.note.isNullOrBlank()) " • (${s.note})" else ""
                Text(
                    text = "#${s.position}: ${formatWeight(s.weight)} кг × ${s.reps}$failTag$noteTag",
                    fontSize = 13.sp
                )
                setDetails.supersetItems.forEach { sub ->
                    val subFail = if (sub.item.isFailure) " • В отказ" else ""
                    val subNote = if (!sub.item.note.isNullOrBlank()) " • (${sub.item.note})" else ""
                    Text(
                        text = "   ↳ ${sub.exercise.name}: ${formatWeight(sub.item.weight)} кг × ${sub.item.reps}$subFail$subNote",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun CopyWorkoutDialog(
    sourceDate: LocalDate,
    workoutDates: Set<String>,
    onDismiss: () -> Unit,
    onConfirmCopy: (targetDate: LocalDate, replaceExisting: Boolean) -> Unit
) {
    val defaultTarget = if (sourceDate == LocalDate.now()) {
        LocalDate.now().plusDays(1)
    } else {
        LocalDate.now()
    }
    var targetDateStr by rememberSaveable(sourceDate.toString()) {
        mutableStateOf(defaultTarget.toString())
    }
    var pickerMonthStr by rememberSaveable(sourceDate.toString()) {
        mutableStateOf(YearMonth.from(defaultTarget).toString())
    }

    val targetDate = LocalDate.parse(targetDateStr)
    val pickerMonth = YearMonth.parse(pickerMonthStr)

    val isSameDate = targetDate == sourceDate
    val targetOccupied = !isSameDate && workoutDates.contains(targetDateStr)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Куда скопировать тренировку?", fontSize = 17.sp, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Цель: ${formatHeaderDate(targetDate)}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    if (targetDate != LocalDate.now() && sourceDate != LocalDate.now()) {
                        TextButton(
                            onClick = {
                                targetDateStr = LocalDate.now().toString()
                                pickerMonthStr = YearMonth.now().toString()
                            }
                        ) {
                            Text("Сегодня", fontSize = 12.sp)
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                            RoundedCornerShape(8.dp)
                        )
                ) {
                    MonthGrid(
                        yearMonth = pickerMonth,
                        selectedDate = targetDate,
                        workoutDates = workoutDates,
                        onPrevMonth = { pickerMonthStr = pickerMonth.plusMonths(-1).toString() },
                        onNextMonth = { pickerMonthStr = pickerMonth.plusMonths(1).toString() },
                        onSelectDate = { targetDateStr = it.toString() }
                    )
                }

                if (isSameDate) {
                    Text(
                        text = "Выберите другую дату для копирования (исходная и целевая даты совпадают).",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.error
                    )
                } else if (targetOccupied) {
                    HorizontalDivider()
                    Text(
                        text = "На выбранную дату уже есть тренировка. Дополнить её или заменить?",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        },
        confirmButton = {
            if (!isSameDate) {
                if (targetOccupied) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { onConfirmCopy(targetDate, true) }) {
                            Text("Заменить", fontSize = 12.sp)
                        }
                        Button(onClick = { onConfirmCopy(targetDate, false) }) {
                            Text("Дополнить", fontSize = 12.sp)
                        }
                    }
                } else {
                    Button(onClick = { onConfirmCopy(targetDate, false) }) {
                        Text("Скопировать")
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Отмена")
            }
        }
    )
}
