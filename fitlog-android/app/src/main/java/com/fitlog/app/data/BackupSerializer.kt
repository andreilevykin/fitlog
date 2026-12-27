package com.fitlog.app.data

import java.time.LocalDate
import org.json.JSONArray
import org.json.JSONObject

data class BackupExerciseDto(
    val name: String,
    val category: String,
    val weightStep: Double,
    val repsStep: Int,
    val isArchived: Boolean
)

data class BackupSupersetDto(
    val exerciseName: String,
    val exerciseCategory: String,
    val weightStep: Double,
    val repsStep: Int,
    val position: Int,
    val weight: Double,
    val reps: Int,
    val isFailure: Boolean,
    val note: String?,
    val prevIsFailure: Boolean,
    val prevNote: String?,
    val prevSourceDate: String?
)

data class BackupSetDto(
    val position: Int,
    val weight: Double,
    val reps: Int,
    val isFailure: Boolean,
    val note: String?,
    val prevIsFailure: Boolean,
    val prevNote: String?,
    val prevSourceDate: String?,
    val supersetItems: List<BackupSupersetDto>
)

data class BackupWorkoutExerciseDto(
    val exerciseName: String,
    val exerciseCategory: String,
    val weightStep: Double,
    val repsStep: Int,
    val position: Int,
    val note: String?,
    val prevNote: String?,
    val prevSourceDate: String?,
    val sets: List<BackupSetDto>
)

data class BackupWorkoutDto(
    val date: String,
    val exercises: List<BackupWorkoutExerciseDto>
)

data class BackupPayload(
    val exercises: List<BackupExerciseDto>,
    val workouts: List<BackupWorkoutDto>
)

data class ImportStats(
    val importedWorkouts: Int,
    val skippedWorkouts: Int,
    val addedExercises: Int
)

object BackupSerializer {

    private fun JSONObject.optNullableString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key, "").trim().takeIf { it.isNotEmpty() }
    }

    fun exportToJson(
        exercises: List<ExerciseEntity>,
        workouts: List<WorkoutWithDetails>
    ): String {
        val root = JSONObject()
        root.put("formatVersion", 1)
        root.put("exportedAt", LocalDate.now().toString())

        val exArray = JSONArray()
        for (ex in exercises) {
            exArray.put(
                JSONObject().apply {
                    put("name", ex.name)
                    put("category", ex.category)
                    put("weightStep", roundWeightStep(ex.weightStep))
                    put("repsStep", ex.repsStep.coerceIn(1, MAX_REPS_STEP))
                    put("isArchived", ex.isArchived)
                }
            )
        }
        root.put("exercises", exArray)

        val workoutsArray = JSONArray()
        for (wRaw in workouts) {
            val w = wRaw.sorted()
            if (w.exercises.isEmpty()) continue
            val wObj = JSONObject()
            wObj.put("date", w.workout.date)

            val wExArray = JSONArray()
            for (weDetails in w.exercises) {
                val we = weDetails.workoutExercise
                val ex = weDetails.exercise
                val weObj = JSONObject().apply {
                    put("exerciseName", ex.name)
                    put("exerciseCategory", ex.category)
                    put("weightStep", roundWeightStep(ex.weightStep))
                    put("repsStep", ex.repsStep.coerceIn(1, MAX_REPS_STEP))
                    put("position", we.position)
                    if (!we.note.isNullOrBlank()) put("note", we.note)
                    if (!we.prevNote.isNullOrBlank()) put("prevNote", we.prevNote)
                    if (!we.prevSourceDate.isNullOrBlank()) put("prevSourceDate", we.prevSourceDate)
                }

                val setsArray = JSONArray()
                for (setDetails in weDetails.sets) {
                    val s = setDetails.set
                    val sObj = JSONObject().apply {
                        put("position", s.position)
                        put("weight", roundWeight(s.weight))
                        put("reps", s.reps.coerceIn(1, MAX_REPS))
                        put("isFailure", s.isFailure)
                        if (!s.note.isNullOrBlank()) put("note", s.note)
                        put("prevIsFailure", s.prevIsFailure)
                        if (!s.prevNote.isNullOrBlank()) put("prevNote", s.prevNote)
                        if (!s.prevSourceDate.isNullOrBlank()) put("prevSourceDate", s.prevSourceDate)
                    }

                    val subArray = JSONArray()
                    for (subDetails in setDetails.supersetItems) {
                        val sub = subDetails.item
                        val subEx = subDetails.exercise
                        subArray.put(
                            JSONObject().apply {
                                put("exerciseName", subEx.name)
                                put("exerciseCategory", subEx.category)
                                put("weightStep", roundWeightStep(subEx.weightStep))
                                put("repsStep", subEx.repsStep.coerceIn(1, MAX_REPS_STEP))
                                put("position", sub.position)
                                put("weight", roundWeight(sub.weight))
                                put("reps", sub.reps.coerceIn(1, MAX_REPS))
                                put("isFailure", sub.isFailure)
                                if (!sub.note.isNullOrBlank()) put("note", sub.note)
                                put("prevIsFailure", sub.prevIsFailure)
                                if (!sub.prevNote.isNullOrBlank()) put("prevNote", sub.prevNote)
                                if (!sub.prevSourceDate.isNullOrBlank()) put("prevSourceDate", sub.prevSourceDate)
                            }
                        )
                    }
                    sObj.put("supersetItems", subArray)
                    setsArray.put(sObj)
                }

                weObj.put("sets", setsArray)
                wExArray.put(weObj)
            }

            wObj.put("exercises", wExArray)
            workoutsArray.put(wObj)
        }
        root.put("workouts", workoutsArray)
        return root.toString(2)
    }

    fun importFromJson(rawJson: String): BackupPayload {
        val root = JSONObject(rawJson)
        val version = root.optInt("formatVersion", 1)
        require(version == 1) { "Неподдерживаемая версия формата резервной копии: $version" }

        val exercises = mutableListOf<BackupExerciseDto>()
        val exArray = root.optJSONArray("exercises") ?: JSONArray()
        for (i in 0 until exArray.length()) {
            val obj = exArray.getJSONObject(i)
            val name = normalizeExerciseName(obj.optString("name", ""))
            if (name.isEmpty()) continue
            val catRaw = obj.optString("category", "Другое")
            val category = if (catRaw in EXERCISE_CATEGORIES) catRaw else "Другое"
            exercises.add(
                BackupExerciseDto(
                    name = name,
                    category = category,
                    weightStep = roundWeightStep(obj.optDouble("weightStep", 2.5)),
                    repsStep = obj.optInt("repsStep", 1).coerceIn(1, MAX_REPS_STEP),
                    isArchived = obj.optBoolean("isArchived", false)
                )
            )
        }

        val workouts = mutableListOf<BackupWorkoutDto>()
        val wArray = root.optJSONArray("workouts") ?: JSONArray()
        for (i in 0 until wArray.length()) {
            val wObj = wArray.getJSONObject(i)
            val dateStr = LocalDate.parse(wObj.getString("date").trim()).toString()
            val wExList = mutableListOf<BackupWorkoutExerciseDto>()
            val wExArray = wObj.optJSONArray("exercises") ?: JSONArray()

            for (j in 0 until wExArray.length()) {
                val weObj = wExArray.getJSONObject(j)
                val exName = normalizeExerciseName(weObj.optString("exerciseName", ""))
                if (exName.isEmpty()) continue
                val exCatRaw = weObj.optString("exerciseCategory", "Другое")
                val exCat = if (exCatRaw in EXERCISE_CATEGORIES) exCatRaw else "Другое"

                val setsList = mutableListOf<BackupSetDto>()
                val setsArray = weObj.optJSONArray("sets") ?: JSONArray()
                for (k in 0 until setsArray.length()) {
                    val sObj = setsArray.getJSONObject(k)
                    val subList = mutableListOf<BackupSupersetDto>()
                    val subArray = sObj.optJSONArray("supersetItems") ?: JSONArray()

                    for (m in 0 until subArray.length()) {
                        val subObj = subArray.getJSONObject(m)
                        val subName = normalizeExerciseName(subObj.optString("exerciseName", ""))
                        if (subName.isEmpty()) continue
                        val subCatRaw = subObj.optString("exerciseCategory", "Другое")
                        val subCat = if (subCatRaw in EXERCISE_CATEGORIES) subCatRaw else "Другое"
                        subList.add(
                            BackupSupersetDto(
                                exerciseName = subName,
                                exerciseCategory = subCat,
                                weightStep = roundWeightStep(subObj.optDouble("weightStep", 2.5)),
                                repsStep = subObj.optInt("repsStep", 1).coerceIn(1, MAX_REPS_STEP),
                                position = subObj.optInt("position", m + 1),
                                weight = roundWeight(subObj.optDouble("weight", 0.0)),
                                reps = subObj.optInt("reps", 1).coerceIn(1, MAX_REPS),
                                isFailure = subObj.optBoolean("isFailure", false),
                                note = subObj.optNullableString("note"),
                                prevIsFailure = subObj.optBoolean("prevIsFailure", false),
                                prevNote = subObj.optNullableString("prevNote"),
                                prevSourceDate = subObj.optNullableString("prevSourceDate")
                            )
                        )
                    }

                    setsList.add(
                        BackupSetDto(
                            position = sObj.optInt("position", k + 1),
                            weight = roundWeight(sObj.optDouble("weight", 0.0)),
                            reps = sObj.optInt("reps", 1).coerceIn(1, MAX_REPS),
                            isFailure = sObj.optBoolean("isFailure", false),
                            note = sObj.optNullableString("note"),
                            prevIsFailure = sObj.optBoolean("prevIsFailure", false),
                            prevNote = sObj.optNullableString("prevNote"),
                            prevSourceDate = sObj.optNullableString("prevSourceDate"),
                            supersetItems = subList
                        )
                    )
                }

                wExList.add(
                    BackupWorkoutExerciseDto(
                        exerciseName = exName,
                        exerciseCategory = exCat,
                        weightStep = roundWeightStep(weObj.optDouble("weightStep", 2.5)),
                        repsStep = weObj.optInt("repsStep", 1).coerceIn(1, MAX_REPS_STEP),
                        position = weObj.optInt("position", j + 1),
                        note = weObj.optNullableString("note"),
                        prevNote = weObj.optNullableString("prevNote"),
                        prevSourceDate = weObj.optNullableString("prevSourceDate"),
                        sets = setsList
                    )
                )
            }

            if (wExList.isNotEmpty()) {
                workouts.add(BackupWorkoutDto(date = dateStr, exercises = wExList))
            }
        }

        return BackupPayload(exercises = exercises, workouts = workouts)
    }
}
