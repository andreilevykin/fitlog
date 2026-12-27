package com.fitlog.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fitlog.app.data.AppDatabase
import com.fitlog.app.data.BackupSerializer
import com.fitlog.app.data.ExerciseEntity
import com.fitlog.app.data.MAX_REPS
import com.fitlog.app.data.SaveExerciseResult
import com.fitlog.app.data.SeedExercises
import com.fitlog.app.data.UndoTrashItem
import com.fitlog.app.data.WorkoutWithDetails
import com.fitlog.app.data.roundWeight
import com.fitlog.app.data.sorted
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppTab {
    WORKOUT,
    CALENDAR,
    EXERCISES
}

sealed interface UiEvent {
    data class Message(val text: String) : UiEvent
    data class UndoableDelete(val text: String) : UiEvent
}

@OptIn(ExperimentalCoroutinesApi::class)
class FitLogViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.getInstance(application).workoutDao()

    private var lastSystemToday: LocalDate = LocalDate.now()
    private var lastDeletedItem: UndoTrashItem? = null

    private val _uiEvents = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val uiEvents: SharedFlow<UiEvent> = _uiEvents.asSharedFlow()

    private val _selectedTab = MutableStateFlow(AppTab.WORKOUT)
    val selectedTab: StateFlow<AppTab> = _selectedTab.asStateFlow()

    private val _activeWorkoutDate = MutableStateFlow(LocalDate.now())
    val activeWorkoutDate: StateFlow<LocalDate> = _activeWorkoutDate.asStateFlow()

    private val _calendarMonth = MutableStateFlow(YearMonth.now())
    val calendarMonth: StateFlow<YearMonth> = _calendarMonth.asStateFlow()

    private val _calendarSelectedDate = MutableStateFlow(LocalDate.now())
    val calendarSelectedDate: StateFlow<LocalDate> = _calendarSelectedDate.asStateFlow()

    val exercises: StateFlow<List<ExerciseEntity>> = dao.observeActiveExercises()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allExercises: StateFlow<List<ExerciseEntity>> = dao.observeAllExercises()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val workoutDates: StateFlow<Set<String>> = dao.observeWorkoutDates()
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val activeWorkout: StateFlow<WorkoutWithDetails?> = _activeWorkoutDate
        .flatMapLatest { date ->
            dao.observeWorkoutByDate(date.toString()).map { it?.sorted() }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val calendarPreviewWorkout: StateFlow<WorkoutWithDetails?> = _calendarSelectedDate
        .flatMapLatest { date ->
            dao.observeWorkoutByDate(date.toString()).map { it?.sorted() }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    init {
        viewModelScope.launch {
            if (dao.countAllExercises() == 0) {
                dao.insertExercises(SeedExercises.defaultList)
            }
        }
    }

    // Rolls date forward automatically if app stayed minimized overnight while on "Today"
    fun onAppResumed() {
        val currentToday = LocalDate.now()
        if (currentToday != lastSystemToday) {
            if (_activeWorkoutDate.value == lastSystemToday) {
                _activeWorkoutDate.value = currentToday
            }
            if (_calendarSelectedDate.value == lastSystemToday) {
                _calendarSelectedDate.value = currentToday
                _calendarMonth.value = YearMonth.from(currentToday)
            }
            lastSystemToday = currentToday
        }
    }

    // --- Navigation ---
    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun shiftActiveDate(days: Long) {
        _activeWorkoutDate.value = _activeWorkoutDate.value.plusDays(days)
    }

    fun goToToday() {
        val today = LocalDate.now()
        lastSystemToday = today
        _activeWorkoutDate.value = today
    }

    fun openDateInWorkout(date: LocalDate) {
        _activeWorkoutDate.value = date
        _selectedTab.value = AppTab.WORKOUT
    }

    fun shiftCalendarMonth(months: Long) {
        _calendarMonth.value = _calendarMonth.value.plusMonths(months)
    }

    fun selectCalendarDate(date: LocalDate) {
        _calendarSelectedDate.value = date
        _calendarMonth.value = YearMonth.from(date)
    }

    // --- Workout & Workout Exercises ---
    fun addExerciseToActiveWorkout(exerciseId: Long) {
        val dateStr = _activeWorkoutDate.value.toString()
        viewModelScope.launch {
            dao.addExerciseToWorkoutTransaction(dateStr, exerciseId)
        }
    }

    fun deleteWorkoutExercise(workoutExerciseId: Long, workoutId: Long) {
        viewModelScope.launch {
            dao.deleteWorkoutExerciseTransaction(workoutExerciseId, workoutId)
        }
    }

    fun deleteEntireWorkout(date: LocalDate) {
        viewModelScope.launch {
            dao.deleteWorkoutByDate(date.toString())
        }
    }

    fun updateWorkoutExerciseNote(workoutExerciseId: Long, note: String?) {
        val cleaned = note?.trim()?.takeIf { it.isNotEmpty() }
        viewModelScope.launch {
            dao.atomicSetWorkoutExerciseNote(workoutExerciseId, cleaned)
        }
    }

    fun dismissWorkoutExercisePrevNote(workoutExerciseId: Long) {
        viewModelScope.launch {
            dao.atomicDismissWorkoutExercisePrevNote(workoutExerciseId)
        }
    }

    // --- Sets ---
    fun addSet(workoutExerciseId: Long, exerciseId: Long) {
        val upToDate = _activeWorkoutDate.value.toString()
        viewModelScope.launch {
            dao.addSetTransaction(workoutExerciseId, exerciseId, upToDate)
        }
    }

    fun adjustSetWeight(setId: Long, delta: Double) {
        if (!delta.isFinite()) return
        viewModelScope.launch {
            dao.atomicAdjustSetWeight(setId, delta)
        }
    }

    fun setSetWeight(setId: Long, newWeight: Double) {
        val safe = roundWeight(newWeight)
        viewModelScope.launch {
            dao.atomicSetSetWeight(setId, safe)
        }
    }

    fun adjustSetReps(setId: Long, delta: Int) {
        viewModelScope.launch {
            dao.atomicAdjustSetReps(setId, delta)
        }
    }

    fun setSetReps(setId: Long, newReps: Int) {
        val safe = newReps.coerceIn(1, MAX_REPS)
        viewModelScope.launch {
            dao.atomicSetSetReps(setId, safe)
        }
    }

    fun toggleSetFailure(setId: Long, isFailure: Boolean) {
        viewModelScope.launch {
            dao.atomicSetSetFailure(setId, isFailure)
        }
    }

    fun updateSetNote(setId: Long, note: String?) {
        val cleaned = note?.trim()?.takeIf { it.isNotEmpty() }
        viewModelScope.launch {
            dao.atomicSetSetNote(setId, cleaned)
        }
    }

    fun dismissSetPrevFailure(setId: Long) {
        viewModelScope.launch {
            dao.atomicDismissSetPrevFailure(setId)
        }
    }

    fun dismissSetPrevNote(setId: Long) {
        viewModelScope.launch {
            dao.atomicDismissSetPrevNote(setId)
        }
    }

    fun deleteSet(setId: Long, setPosition: Int) {
        viewModelScope.launch {
            val snapshot = dao.deleteSetWithSnapshotTransaction(setId)
            if (snapshot != null) {
                lastDeletedItem = UndoTrashItem.SetItem(snapshot)
                _uiEvents.tryEmit(UiEvent.UndoableDelete("Подход #$setPosition удалён"))
            }
        }
    }

    // --- Nested Superset Items ---
    fun addSupersetItem(parentSetId: Long, exerciseId: Long) {
        val upToDate = _activeWorkoutDate.value.toString()
        viewModelScope.launch {
            dao.addSupersetItemTransaction(parentSetId, exerciseId, upToDate)
        }
    }

    fun adjustSupersetWeight(itemId: Long, delta: Double) {
        if (!delta.isFinite()) return
        viewModelScope.launch {
            dao.atomicAdjustSupersetWeight(itemId, delta)
        }
    }

    fun setSupersetWeight(itemId: Long, newWeight: Double) {
        val safe = roundWeight(newWeight)
        viewModelScope.launch {
            dao.atomicSetSupersetWeight(itemId, safe)
        }
    }

    fun adjustSupersetReps(itemId: Long, delta: Int) {
        viewModelScope.launch {
            dao.atomicAdjustSupersetReps(itemId, delta)
        }
    }

    fun setSupersetReps(itemId: Long, newReps: Int) {
        val safe = newReps.coerceIn(1, MAX_REPS)
        viewModelScope.launch {
            dao.atomicSetSupersetReps(itemId, safe)
        }
    }

    fun toggleSupersetFailure(itemId: Long, isFailure: Boolean) {
        viewModelScope.launch {
            dao.atomicSetSupersetFailure(itemId, isFailure)
        }
    }

    fun updateSupersetNote(itemId: Long, note: String?) {
        val cleaned = note?.trim()?.takeIf { it.isNotEmpty() }
        viewModelScope.launch {
            dao.atomicSetSupersetNote(itemId, cleaned)
        }
    }

    fun dismissSupersetPrevFailure(itemId: Long) {
        viewModelScope.launch {
            dao.atomicDismissSupersetPrevFailure(itemId)
        }
    }

    fun dismissSupersetPrevNote(itemId: Long) {
        viewModelScope.launch {
            dao.atomicDismissSupersetPrevNote(itemId)
        }
    }

    fun deleteSupersetItem(itemId: Long, exerciseName: String) {
        viewModelScope.launch {
            val snapshot = dao.deleteSupersetItemWithSnapshotTransaction(itemId)
            if (snapshot != null) {
                lastDeletedItem = UndoTrashItem.SupersetRow(snapshot, exerciseName)
                _uiEvents.tryEmit(UiEvent.UndoableDelete("Удалено из суперсета: $exerciseName"))
            }
        }
    }

    fun undoLastDelete() {
        val itemToRestore = lastDeletedItem ?: return
        lastDeletedItem = null
        viewModelScope.launch {
            val restored = when (itemToRestore) {
                is UndoTrashItem.SetItem -> dao.restoreDeletedSetTransaction(itemToRestore.snapshot)
                is UndoTrashItem.SupersetRow -> dao.restoreDeletedSupersetItemTransaction(itemToRestore.item)
            }
            if (!restored) {
                _uiEvents.tryEmit(UiEvent.Message("Не удалось восстановить: родительская карточка удалена"))
            }
        }
    }

    // --- Copy Workout ---
    fun copyWorkout(
        sourceDate: LocalDate,
        targetDate: LocalDate,
        replaceExisting: Boolean
    ) {
        viewModelScope.launch {
            dao.copyWorkoutTransaction(
                sourceDate = sourceDate.toString(),
                targetDate = targetDate.toString(),
                replaceExisting = replaceExisting
            )
            _activeWorkoutDate.value = targetDate
            _selectedTab.value = AppTab.WORKOUT
        }
    }

    // --- Catalog CRUD & Archive ---
    fun saveExercise(
        id: Long?,
        name: String,
        category: String,
        weightStep: Double,
        repsStep: Int,
        onResult: ((SaveExerciseResult) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val result = dao.saveOrRestoreExerciseTransaction(
                editingId = id,
                name = name,
                category = category,
                weightStep = weightStep,
                repsStep = repsStep
            )
            if (result is SaveExerciseResult.Saved && result.restoredFromArchive) {
                _uiEvents.tryEmit(UiEvent.Message("Упражнение восстановлено из архива с прежней историей"))
            }
            onResult?.invoke(result)
        }
    }

    fun setExerciseArchived(exerciseId: Long, archived: Boolean) {
        viewModelScope.launch {
            dao.setExerciseArchived(exerciseId, archived)
            val msg = if (archived) {
                "Упражнение скрыто в архив (история сохранена)"
            } else {
                "Упражнение возвращено из архива"
            }
            _uiEvents.tryEmit(UiEvent.Message(msg))
        }
    }

    // --- JSON Backup Export / Import ---
    fun exportBackupJson(
        onReady: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            try {
                val json = withContext(Dispatchers.IO) {
                    val allEx = dao.getAllExercisesList()
                    val allWorkouts = dao.getAllWorkoutsWithDetails()
                    BackupSerializer.exportToJson(allEx, allWorkouts)
                }
                onReady(json)
                _uiEvents.tryEmit(UiEvent.Message("Резервная копия успешно сохранена"))
            } catch (e: Exception) {
                onError(e.message ?: "Ошибка экспорта резервной копии")
            }
        }
    }

    fun importBackupJson(
        rawJson: String,
        replaceExistingDates: Boolean
    ) {
        viewModelScope.launch {
            try {
                val stats = withContext(Dispatchers.IO) {
                    val payload = BackupSerializer.importFromJson(rawJson)
                    dao.importBackupTransaction(payload, replaceExistingDates)
                }
                val skippedPart = if (stats.skippedWorkouts > 0) {
                    ", пропущено занятых дат: ${stats.skippedWorkouts}"
                } else {
                    ""
                }
                _uiEvents.tryEmit(
                    UiEvent.Message(
                        "Импортировано тренировок: ${stats.importedWorkouts}$skippedPart"
                    )
                )
            } catch (e: Exception) {
                _uiEvents.tryEmit(
                    UiEvent.Message("Ошибка импорта файла: проверьте формат JSON")
                )
            }
        }
    }
}
