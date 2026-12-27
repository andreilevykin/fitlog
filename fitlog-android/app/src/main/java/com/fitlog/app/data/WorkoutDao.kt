package com.fitlog.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
abstract class WorkoutDao {

    // --- Exercises catalog ---
    @Query("SELECT COUNT(*) FROM exercises")
    abstract suspend fun countAllExercises(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertExercises(exercises: List<ExerciseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertExercise(exercise: ExerciseEntity): Long

    @Update
    abstract suspend fun updateExercise(exercise: ExerciseEntity)

    @Query("SELECT * FROM exercises WHERE is_archived = 0 ORDER BY category ASC, name ASC")
    abstract fun observeActiveExercises(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises ORDER BY is_archived ASC, category ASC, name ASC")
    abstract fun observeAllExercises(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercises ORDER BY id ASC")
    abstract suspend fun getAllExercisesList(): List<ExerciseEntity>

    @Query("SELECT * FROM exercises WHERE id = :id LIMIT 1")
    abstract suspend fun getExerciseById(id: Long): ExerciseEntity?

    @Query("UPDATE exercises SET is_archived = :archived WHERE id = :id")
    abstract suspend fun setExerciseArchived(id: Long, archived: Boolean)

    // --- Workouts ---
    @Transaction
    @Query("SELECT * FROM workouts WHERE date = :date LIMIT 1")
    abstract fun observeWorkoutByDate(date: String): Flow<WorkoutWithDetails?>

    @Transaction
    @Query("SELECT * FROM workouts WHERE date = :date LIMIT 1")
    abstract suspend fun getWorkoutByDate(date: String): WorkoutWithDetails?

    @Transaction
    @Query("SELECT * FROM workouts ORDER BY date ASC")
    abstract suspend fun getAllWorkoutsWithDetails(): List<WorkoutWithDetails>

    @Query(
        "SELECT DISTINCT w.date FROM workouts w " +
            "INNER JOIN workout_exercises we ON we.workout_id = w.id " +
            "ORDER BY w.date DESC"
    )
    abstract fun observeWorkoutDates(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertWorkout(workout: WorkoutEntity): Long

    @Query("SELECT * FROM workouts WHERE date = :date LIMIT 1")
    abstract suspend fun getRawWorkoutByDate(date: String): WorkoutEntity?

    @Query("DELETE FROM workouts WHERE date = :date")
    abstract suspend fun deleteWorkoutByDate(date: String)

    @Query("DELETE FROM workouts WHERE id = :id")
    abstract suspend fun deleteWorkoutById(id: Long)

    // --- Workout Exercises ---
    @Query("SELECT COUNT(*) FROM workout_exercises WHERE workout_id = :workoutId")
    abstract suspend fun countExercisesInWorkout(workoutId: Long): Int

    @Query("SELECT MAX(position) FROM workout_exercises WHERE workout_id = :workoutId")
    abstract suspend fun getMaxExercisePosition(workoutId: Long): Int?

    @Insert
    abstract suspend fun insertWorkoutExercise(entity: WorkoutExerciseEntity): Long

    @Query("SELECT * FROM workout_exercises WHERE id = :id LIMIT 1")
    abstract suspend fun getWorkoutExerciseById(id: Long): WorkoutExerciseEntity?

    @Query("UPDATE workout_exercises SET note = :note WHERE id = :id")
    abstract suspend fun atomicSetWorkoutExerciseNote(id: Long, note: String?)

    @Query("UPDATE workout_exercises SET prev_note = NULL, prev_source_date = NULL WHERE id = :id")
    abstract suspend fun atomicDismissWorkoutExercisePrevNote(id: Long)

    @Query("DELETE FROM workout_exercises WHERE id = :id")
    abstract suspend fun deleteWorkoutExerciseById(id: Long)

    // --- Historical Performance (strictly up to target workout date, comparing sets & supersets) ---
    @Query(
        "SELECT ws.weight AS weight, ws.reps AS reps, w.date AS date, " +
            "we.position AS ex_pos, ws.position AS set_pos, 0 AS sub_pos " +
            "FROM workout_sets ws " +
            "INNER JOIN workout_exercises we ON ws.workout_exercise_id = we.id " +
            "INNER JOIN workouts w ON we.workout_id = w.id " +
            "WHERE we.exercise_id = :exerciseId AND w.date <= :upToDate " +
            "ORDER BY w.date DESC, we.position DESC, ws.position DESC LIMIT 1"
    )
    abstract suspend fun getLastSetUpToDate(
        exerciseId: Long,
        upToDate: String
    ): HistoricalPerformance?

    @Query(
        "SELECT si.weight AS weight, si.reps AS reps, w.date AS date, " +
            "we.position AS ex_pos, ws.position AS set_pos, si.position AS sub_pos " +
            "FROM superset_items si " +
            "INNER JOIN workout_sets ws ON si.parent_set_id = ws.id " +
            "INNER JOIN workout_exercises we ON ws.workout_exercise_id = we.id " +
            "INNER JOIN workouts w ON we.workout_id = w.id " +
            "WHERE si.exercise_id = :exerciseId AND w.date <= :upToDate " +
            "ORDER BY w.date DESC, we.position DESC, ws.position DESC, si.position DESC LIMIT 1"
    )
    abstract suspend fun getLastSupersetUpToDate(
        exerciseId: Long,
        upToDate: String
    ): HistoricalPerformance?

    open suspend fun resolveDefaultWeightAndReps(
        exerciseId: Long,
        upToDate: String
    ): Pair<Double, Int> {
        val setPerf = getLastSetUpToDate(exerciseId, upToDate)
        val subPerf = getLastSupersetUpToDate(exerciseId, upToDate)
        return pickLatestPerformance(setPerf, subPerf)
    }

    // --- Sets (atomic updates + queries) ---
    @Query("SELECT MAX(position) FROM workout_sets WHERE workout_exercise_id = :workoutExerciseId")
    abstract suspend fun getMaxSetPosition(workoutExerciseId: Long): Int?

    @Query("SELECT * FROM workout_sets WHERE workout_exercise_id = :workoutExerciseId ORDER BY position ASC")
    abstract suspend fun getSetsForWorkoutExercise(workoutExerciseId: Long): List<WorkoutSetEntity>

    @Insert
    abstract suspend fun insertSet(entity: WorkoutSetEntity): Long

    @Query("SELECT * FROM workout_sets WHERE id = :id LIMIT 1")
    abstract suspend fun getSetById(id: Long): WorkoutSetEntity?

    @Update
    abstract suspend fun updateSet(entity: WorkoutSetEntity)

    @Query(
        "UPDATE workout_sets SET weight = CASE " +
            "WHEN ROUND(weight + :delta, 2) < 0.0 THEN 0.0 " +
            "WHEN ROUND(weight + :delta, 2) > 10000.0 THEN 10000.0 " +
            "ELSE ROUND(weight + :delta, 2) END " +
            "WHERE id = :setId"
    )
    abstract suspend fun atomicAdjustSetWeight(setId: Long, delta: Double)

    @Query("UPDATE workout_sets SET weight = :weight WHERE id = :setId")
    abstract suspend fun atomicSetSetWeight(setId: Long, weight: Double)

    @Query(
        "UPDATE workout_sets SET reps = CASE " +
            "WHEN reps + :delta < 1 THEN 1 " +
            "WHEN reps + :delta > 10000 THEN 10000 " +
            "ELSE reps + :delta END " +
            "WHERE id = :setId"
    )
    abstract suspend fun atomicAdjustSetReps(setId: Long, delta: Int)

    @Query("UPDATE workout_sets SET reps = :reps WHERE id = :setId")
    abstract suspend fun atomicSetSetReps(setId: Long, reps: Int)

    @Query("UPDATE workout_sets SET is_failure = :isFailure WHERE id = :setId")
    abstract suspend fun atomicSetSetFailure(setId: Long, isFailure: Boolean)

    @Query("UPDATE workout_sets SET note = :note WHERE id = :setId")
    abstract suspend fun atomicSetSetNote(setId: Long, note: String?)

    @Query(
        "UPDATE workout_sets SET prev_is_failure = 0, " +
            "prev_source_date = CASE WHEN prev_note IS NOT NULL THEN prev_source_date ELSE NULL END " +
            "WHERE id = :setId"
    )
    abstract suspend fun atomicDismissSetPrevFailure(setId: Long)

    @Query(
        "UPDATE workout_sets SET prev_note = NULL, " +
            "prev_source_date = CASE WHEN prev_is_failure = 1 THEN prev_source_date ELSE NULL END " +
            "WHERE id = :setId"
    )
    abstract suspend fun atomicDismissSetPrevNote(setId: Long)

    @Query("DELETE FROM workout_sets WHERE id = :id")
    abstract suspend fun deleteSetById(id: Long)

    // --- Superset Items (atomic updates + queries) ---
    @Query("SELECT MAX(position) FROM superset_items WHERE parent_set_id = :parentSetId")
    abstract suspend fun getMaxSupersetPosition(parentSetId: Long): Int?

    @Query("SELECT * FROM superset_items WHERE parent_set_id = :parentSetId ORDER BY position ASC")
    abstract suspend fun getSupersetItemsForSet(parentSetId: Long): List<SupersetItemEntity>

    @Insert
    abstract suspend fun insertSupersetItem(entity: SupersetItemEntity): Long

    @Query("SELECT * FROM superset_items WHERE id = :id LIMIT 1")
    abstract suspend fun getSupersetItemById(id: Long): SupersetItemEntity?

    @Update
    abstract suspend fun updateSupersetItem(entity: SupersetItemEntity)

    @Query(
        "UPDATE superset_items SET weight = CASE " +
            "WHEN ROUND(weight + :delta, 2) < 0.0 THEN 0.0 " +
            "WHEN ROUND(weight + :delta, 2) > 10000.0 THEN 10000.0 " +
            "ELSE ROUND(weight + :delta, 2) END " +
            "WHERE id = :itemId"
    )
    abstract suspend fun atomicAdjustSupersetWeight(itemId: Long, delta: Double)

    @Query("UPDATE superset_items SET weight = :weight WHERE id = :itemId")
    abstract suspend fun atomicSetSupersetWeight(itemId: Long, weight: Double)

    @Query(
        "UPDATE superset_items SET reps = CASE " +
            "WHEN reps + :delta < 1 THEN 1 " +
            "WHEN reps + :delta > 10000 THEN 10000 " +
            "ELSE reps + :delta END " +
            "WHERE id = :itemId"
    )
    abstract suspend fun atomicAdjustSupersetReps(itemId: Long, delta: Int)

    @Query("UPDATE superset_items SET reps = :reps WHERE id = :itemId")
    abstract suspend fun atomicSetSupersetReps(itemId: Long, reps: Int)

    @Query("UPDATE superset_items SET is_failure = :isFailure WHERE id = :itemId")
    abstract suspend fun atomicSetSupersetFailure(itemId: Long, isFailure: Boolean)

    @Query("UPDATE superset_items SET note = :note WHERE id = :itemId")
    abstract suspend fun atomicSetSupersetNote(itemId: Long, note: String?)

    @Query(
        "UPDATE superset_items SET prev_is_failure = 0, " +
            "prev_source_date = CASE WHEN prev_note IS NOT NULL THEN prev_source_date ELSE NULL END " +
            "WHERE id = :itemId"
    )
    abstract suspend fun atomicDismissSupersetPrevFailure(itemId: Long)

    @Query(
        "UPDATE superset_items SET prev_note = NULL, " +
            "prev_source_date = CASE WHEN prev_is_failure = 1 THEN prev_source_date ELSE NULL END " +
            "WHERE id = :itemId"
    )
    abstract suspend fun atomicDismissSupersetPrevNote(itemId: Long)

    @Query("DELETE FROM superset_items WHERE id = :id")
    abstract suspend fun deleteSupersetItemById(id: Long)

    // --- Serialized Structural Transactions ---
    @Transaction
    open suspend fun renumberSets(workoutExerciseId: Long) {
        val remaining = getSetsForWorkoutExercise(workoutExerciseId)
        remaining.forEachIndexed { index, setEntity ->
            val expectedPos = index + 1
            if (setEntity.position != expectedPos) {
                updateSet(setEntity.copy(position = expectedPos))
            }
        }
    }

    @Transaction
    open suspend fun renumberSupersetItems(parentSetId: Long) {
        val remaining = getSupersetItemsForSet(parentSetId)
        remaining.forEachIndexed { index, item ->
            val expectedPos = index + 1
            if (item.position != expectedPos) {
                updateSupersetItem(item.copy(position = expectedPos))
            }
        }
    }

    @Transaction
    open suspend fun ensureWorkoutIdForDate(date: String): Long {
        val existing = getRawWorkoutByDate(date)
        if (existing != null) return existing.id
        val insertedId = insertWorkout(WorkoutEntity(date = date))
        if (insertedId != -1L) return insertedId
        return getRawWorkoutByDate(date)!!.id
    }

    @Transaction
    open suspend fun addExerciseToWorkoutTransaction(date: String, exerciseId: Long) {
        val (defaultWeight, defaultReps) = resolveDefaultWeightAndReps(exerciseId, date)
        val workoutId = ensureWorkoutIdForDate(date)
        val nextPos = (getMaxExercisePosition(workoutId) ?: 0) + 1
        val workoutExId = insertWorkoutExercise(
            WorkoutExerciseEntity(
                workoutId = workoutId,
                exerciseId = exerciseId,
                position = nextPos
            )
        )
        insertSet(
            WorkoutSetEntity(
                workoutExerciseId = workoutExId,
                position = 1,
                weight = defaultWeight,
                reps = defaultReps
            )
        )
    }

    @Transaction
    open suspend fun addSetTransaction(
        workoutExerciseId: Long,
        exerciseId: Long,
        upToDate: String
    ) {
        val existingSets = getSetsForWorkoutExercise(workoutExerciseId)
        val (weight, reps) = if (existingSets.isNotEmpty()) {
            val last = existingSets.last()
            last.weight to last.reps
        } else {
            resolveDefaultWeightAndReps(exerciseId, upToDate)
        }
        val nextPos = (getMaxSetPosition(workoutExerciseId) ?: 0) + 1
        insertSet(
            WorkoutSetEntity(
                workoutExerciseId = workoutExerciseId,
                position = nextPos,
                weight = weight,
                reps = reps
            )
        )
    }

    @Transaction
    open suspend fun addSupersetItemTransaction(
        parentSetId: Long,
        exerciseId: Long,
        upToDate: String
    ) {
        val existingItems = getSupersetItemsForSet(parentSetId)
        val sameExerciseLast = existingItems.lastOrNull { it.exerciseId == exerciseId }
        val (weight, reps) = if (sameExerciseLast != null) {
            sameExerciseLast.weight to sameExerciseLast.reps
        } else {
            resolveDefaultWeightAndReps(exerciseId, upToDate)
        }
        val nextPos = (getMaxSupersetPosition(parentSetId) ?: 0) + 1
        insertSupersetItem(
            SupersetItemEntity(
                parentSetId = parentSetId,
                exerciseId = exerciseId,
                position = nextPos,
                weight = weight,
                reps = reps
            )
        )
    }

    @Transaction
    open suspend fun deleteWorkoutExerciseTransaction(workoutExerciseId: Long, workoutId: Long) {
        deleteWorkoutExerciseById(workoutExerciseId)
        if (countExercisesInWorkout(workoutId) == 0) {
            deleteWorkoutById(workoutId)
        }
    }

    @Transaction
    open suspend fun deleteSetWithSnapshotTransaction(setId: Long): DeletedSetSnapshot? {
        val targetSet = getSetById(setId) ?: return null
        val subItems = getSupersetItemsForSet(setId)
        deleteSetById(setId)
        renumberSets(targetSet.workoutExerciseId)
        return DeletedSetSnapshot(set = targetSet, supersetItems = subItems)
    }

    @Transaction
    open suspend fun restoreDeletedSetTransaction(snapshot: DeletedSetSnapshot): Boolean {
        val parentWe = getWorkoutExerciseById(snapshot.set.workoutExerciseId) ?: return false
        val currentSets = getSetsForWorkoutExercise(parentWe.id)
        val insertIndex = (snapshot.set.position - 1).coerceIn(0, currentSets.size)

        // Shift subsequent sets by +1 before inserting restored set
        for (idx in insertIndex until currentSets.size) {
            val s = currentSets[idx]
            updateSet(s.copy(position = idx + 2))
        }

        val newSetId = insertSet(
            snapshot.set.copy(
                id = 0,
                position = insertIndex + 1
            )
        )
        snapshot.supersetItems.sortedBy { it.position }.forEachIndexed { subIdx, sub ->
            insertSupersetItem(
                sub.copy(
                    id = 0,
                    parentSetId = newSetId,
                    position = subIdx + 1
                )
            )
        }
        renumberSets(parentWe.id)
        return true
    }

    @Transaction
    open suspend fun deleteSupersetItemWithSnapshotTransaction(itemId: Long): SupersetItemEntity? {
        val item = getSupersetItemById(itemId) ?: return null
        deleteSupersetItemById(itemId)
        renumberSupersetItems(item.parentSetId)
        return item
    }

    @Transaction
    open suspend fun restoreDeletedSupersetItemTransaction(item: SupersetItemEntity): Boolean {
        val parentSet = getSetById(item.parentSetId) ?: return false
        val currentItems = getSupersetItemsForSet(parentSet.id)
        val insertIndex = (item.position - 1).coerceIn(0, currentItems.size)

        for (idx in insertIndex until currentItems.size) {
            val sub = currentItems[idx]
            updateSupersetItem(sub.copy(position = idx + 2))
        }
        insertSupersetItem(
            item.copy(
                id = 0,
                position = insertIndex + 1
            )
        )
        renumberSupersetItems(parentSet.id)
        return true
    }

    @Transaction
    open suspend fun saveOrRestoreExerciseTransaction(
        editingId: Long?,
        name: String,
        category: String,
        weightStep: Double,
        repsStep: Int
    ): SaveExerciseResult {
        val cleanName = normalizeExerciseName(name)
        val safeWeightStep = roundWeightStep(weightStep)
        val safeRepsStep = repsStep.coerceIn(1, MAX_REPS_STEP)
        val all = getAllExercisesList()
        val matching = all.firstOrNull { ex ->
            ex.id != editingId && exerciseNamesEqual(ex.name, cleanName)
        }

        if (editingId == null) {
            if (matching != null) {
                return if (!matching.isArchived) {
                    SaveExerciseResult.DuplicateActive(matching.id)
                } else {
                    updateExercise(
                        matching.copy(
                            name = cleanName,
                            category = category,
                            weightStep = safeWeightStep,
                            repsStep = safeRepsStep,
                            isArchived = false
                        )
                    )
                    SaveExerciseResult.Saved(matching.id, restoredFromArchive = true)
                }
            }
            val newId = insertExercise(
                ExerciseEntity(
                    name = cleanName,
                    category = category,
                    weightStep = safeWeightStep,
                    repsStep = safeRepsStep,
                    isArchived = false
                )
            )
            return SaveExerciseResult.Saved(newId, restoredFromArchive = false)
        } else {
            if (matching != null) {
                return SaveExerciseResult.DuplicateActive(matching.id)
            }
            val existing = getExerciseById(editingId)
            if (existing != null) {
                updateExercise(
                    existing.copy(
                        name = cleanName,
                        category = category,
                        weightStep = safeWeightStep,
                        repsStep = safeRepsStep
                    )
                )
            }
            return SaveExerciseResult.Saved(editingId, restoredFromArchive = false)
        }
    }

    @Transaction
    open suspend fun copyWorkoutTransaction(
        sourceDate: String,
        targetDate: String,
        replaceExisting: Boolean
    ) {
        val source = getWorkoutByDate(sourceDate)?.sorted() ?: return
        if (source.exercises.isEmpty()) return

        if (replaceExisting) {
            deleteWorkoutByDate(targetDate)
        }

        val targetWorkoutId = ensureWorkoutIdForDate(targetDate)
        var nextExPos = (getMaxExercisePosition(targetWorkoutId) ?: 0) + 1

        for (srcExDetails in source.exercises) {
            val srcEx = srcExDetails.workoutExercise
            val cleanExNote = srcEx.note?.trim()?.takeIf { it.isNotEmpty() }
            val newWorkoutExId = insertWorkoutExercise(
                WorkoutExerciseEntity(
                    workoutId = targetWorkoutId,
                    exerciseId = srcEx.exerciseId,
                    position = nextExPos++,
                    note = null,
                    prevNote = cleanExNote,
                    prevSourceDate = if (cleanExNote != null) sourceDate else null
                )
            )

            var nextSetPos = 1
            for (srcSetDetails in srcExDetails.sets) {
                val s = srcSetDetails.set
                val cleanSetNote = s.note?.trim()?.takeIf { it.isNotEmpty() }
                val hasSetPrev = s.isFailure || cleanSetNote != null
                val newSetId = insertSet(
                    WorkoutSetEntity(
                        workoutExerciseId = newWorkoutExId,
                        position = nextSetPos++,
                        weight = s.weight,
                        reps = s.reps,
                        isFailure = false,
                        note = null,
                        prevIsFailure = s.isFailure,
                        prevNote = cleanSetNote,
                        prevSourceDate = if (hasSetPrev) sourceDate else null
                    )
                )

                var nextSubPos = 1
                for (srcSubDetails in srcSetDetails.supersetItems) {
                    val sub = srcSubDetails.item
                    val cleanSubNote = sub.note?.trim()?.takeIf { it.isNotEmpty() }
                    val hasSubPrev = sub.isFailure || cleanSubNote != null
                    insertSupersetItem(
                        SupersetItemEntity(
                            parentSetId = newSetId,
                            exerciseId = sub.exerciseId,
                            position = nextSubPos++,
                            weight = sub.weight,
                            reps = sub.reps,
                            isFailure = false,
                            note = null,
                            prevIsFailure = sub.isFailure,
                            prevNote = cleanSubNote,
                            prevSourceDate = if (hasSubPrev) sourceDate else null
                        )
                    )
                }
            }
        }
    }

    @Transaction
    open suspend fun importBackupTransaction(
        payload: BackupPayload,
        replaceExistingDates: Boolean
    ): ImportStats {
        val currentExercises = getAllExercisesList().toMutableList()
        var addedExercises = 0

        suspend fun resolveOrInsertExercise(
            name: String,
            category: String,
            weightStep: Double,
            repsStep: Int,
            isArchived: Boolean
        ): Long {
            val foundIdx = currentExercises.indexOfFirst { exerciseNamesEqual(it.name, name) }
            if (foundIdx >= 0) {
                val existing = currentExercises[foundIdx]
                if (existing.isArchived && !isArchived) {
                    val unarchived = existing.copy(isArchived = false)
                    updateExercise(unarchived)
                    currentExercises[foundIdx] = unarchived
                }
                return existing.id
            }
            val newEntity = ExerciseEntity(
                name = normalizeExerciseName(name),
                category = if (category in EXERCISE_CATEGORIES) category else "Другое",
                weightStep = roundWeightStep(weightStep),
                repsStep = repsStep.coerceIn(1, MAX_REPS_STEP),
                isArchived = isArchived
            )
            val newId = insertExercise(newEntity)
            currentExercises.add(newEntity.copy(id = newId))
            addedExercises++
            return newId
        }

        for (exDto in payload.exercises) {
            resolveOrInsertExercise(
                name = exDto.name,
                category = exDto.category,
                weightStep = exDto.weightStep,
                repsStep = exDto.repsStep,
                isArchived = exDto.isArchived
            )
        }

        var importedWorkouts = 0
        var skippedWorkouts = 0

        for (wDto in payload.workouts) {
            val existingWorkout = getRawWorkoutByDate(wDto.date)
            if (existingWorkout != null && countExercisesInWorkout(existingWorkout.id) > 0) {
                if (!replaceExistingDates) {
                    skippedWorkouts++
                    continue
                }
                deleteWorkoutByDate(wDto.date)
            }

            val workoutId = ensureWorkoutIdForDate(wDto.date)
            wDto.exercises.sortedBy { it.position }.forEachIndexed { exIndex, weDto ->
                val exId = resolveOrInsertExercise(
                    name = weDto.exerciseName,
                    category = weDto.exerciseCategory,
                    weightStep = weDto.weightStep,
                    repsStep = weDto.repsStep,
                    isArchived = false
                )
                val weId = insertWorkoutExercise(
                    WorkoutExerciseEntity(
                        workoutId = workoutId,
                        exerciseId = exId,
                        position = exIndex + 1,
                        note = weDto.note,
                        prevNote = weDto.prevNote,
                        prevSourceDate = weDto.prevSourceDate
                    )
                )

                weDto.sets.sortedBy { it.position }.forEachIndexed { setIndex, setDto ->
                    val setId = insertSet(
                        WorkoutSetEntity(
                            workoutExerciseId = weId,
                            position = setIndex + 1,
                            weight = roundWeight(setDto.weight),
                            reps = setDto.reps.coerceIn(1, MAX_REPS),
                            isFailure = setDto.isFailure,
                            note = setDto.note,
                            prevIsFailure = setDto.prevIsFailure,
                            prevNote = setDto.prevNote,
                            prevSourceDate = setDto.prevSourceDate
                        )
                    )

                    setDto.supersetItems.sortedBy { it.position }.forEachIndexed { subIndex, subDto ->
                        val subExId = resolveOrInsertExercise(
                            name = subDto.exerciseName,
                            category = subDto.exerciseCategory,
                            weightStep = subDto.weightStep,
                            repsStep = subDto.repsStep,
                            isArchived = false
                        )
                        insertSupersetItem(
                            SupersetItemEntity(
                                parentSetId = setId,
                                exerciseId = subExId,
                                position = subIndex + 1,
                                weight = roundWeight(subDto.weight),
                                reps = subDto.reps.coerceIn(1, MAX_REPS),
                                isFailure = subDto.isFailure,
                                note = subDto.note,
                                prevIsFailure = subDto.prevIsFailure,
                                prevNote = subDto.prevNote,
                                prevSourceDate = subDto.prevSourceDate
                            )
                        )
                    }
                }
            }
            importedWorkouts++
        }

        return ImportStats(
            importedWorkouts = importedWorkouts,
            skippedWorkouts = skippedWorkouts,
            addedExercises = addedExercises
        )
    }
}
