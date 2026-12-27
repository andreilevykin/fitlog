package com.fitlog.app

import com.fitlog.app.data.BackupSerializer
import com.fitlog.app.data.ExerciseEntity
import com.fitlog.app.data.HistoricalPerformance
import com.fitlog.app.data.SetWithSupersetItems
import com.fitlog.app.data.SupersetItemEntity
import com.fitlog.app.data.SupersetItemWithExercise
import com.fitlog.app.data.WorkoutEntity
import com.fitlog.app.data.WorkoutExerciseEntity
import com.fitlog.app.data.WorkoutExerciseWithDetails
import com.fitlog.app.data.WorkoutSetEntity
import com.fitlog.app.data.WorkoutWithDetails
import com.fitlog.app.data.exerciseNamesEqual
import com.fitlog.app.data.formatWeight
import com.fitlog.app.data.parseRepsInput
import com.fitlog.app.data.parseWeightInput
import com.fitlog.app.data.parseWeightStepInput
import com.fitlog.app.data.pickLatestPerformance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FitLogLogicTest {

    @Test
    fun weightParsingRejectsNanInfinityAndOutOfBounds() {
        assertNull(parseWeightInput("NaN"))
        assertNull(parseWeightInput("Infinity"))
        assertNull(parseWeightInput("-Infinity"))
        assertNull(parseWeightInput("-2.5"))
        assertNull(parseWeightInput("10000.1"))
        assertEquals(0.0, parseWeightInput("0")!!, 0.0001)
        assertEquals(82.5, parseWeightInput("82,5")!!, 0.0001)
        assertEquals(81.25, parseWeightInput("81.25")!!, 0.0001)
    }

    @Test
    fun weightStepRejectsZeroAndNan() {
        assertNull(parseWeightStepInput("0"))
        assertNull(parseWeightStepInput("0.0"))
        assertNull(parseWeightStepInput("-1"))
        assertNull(parseWeightStepInput("NaN"))
        assertNull(parseWeightStepInput("Infinity"))
        assertEquals(2.5, parseWeightStepInput("2,5")!!, 0.0001)
        assertEquals(1.25, parseWeightStepInput("1.25")!!, 0.0001)
    }

    @Test
    fun formatWeightHandlesNonFiniteSafely() {
        assertEquals("0", formatWeight(Double.NaN))
        assertEquals("0", formatWeight(Double.POSITIVE_INFINITY))
        assertEquals("0", formatWeight(-5.0))
        assertEquals("80", formatWeight(80.0))
        assertEquals("82.5", formatWeight(82.5))
        assertEquals("81.25", formatWeight(81.25))
    }

    @Test
    fun repsValidationClampsRange() {
        assertNull(parseRepsInput("0"))
        assertNull(parseRepsInput("-3"))
        assertNull(parseRepsInput("abc"))
        assertEquals(12, parseRepsInput("12"))
    }

    @Test
    fun pickLatestPerformanceChoosesMoreRecentSupersetOverOlderSet() {
        val olderStandalone = HistoricalPerformance(
            weight = 14.0,
            reps = 10,
            date = "2026-12-10",
            exPos = 1,
            setPos = 3,
            subPos = 0
        )
        val newerSuperset = HistoricalPerformance(
            weight = 18.0,
            reps = 8,
            date = "2026-12-20",
            exPos = 2,
            setPos = 1,
            subPos = 1
        )
        assertEquals(18.0 to 8, pickLatestPerformance(olderStandalone, newerSuperset))
    }

    @Test
    fun cyrillicExerciseNamesCompareCaseInsensitively() {
        assertTrue(exerciseNamesEqual("  Жим   штанги лёжа ", "жим штанги ЛЁЖА"))
        assertFalse(exerciseNamesEqual("Жим штанги лёжа", "Жим гантелей лёжа"))
    }

    @Test
    fun backupJsonRoundTripPreservesWorkoutsSupersetsAndNotes() {
        val squat = ExerciseEntity(id = 1, name = "Приседания со штангой", category = "Ноги", weightStep = 2.5, repsStep = 1)
        val curls = ExerciseEntity(id = 2, name = "Сгибание рук с гантелями", category = "Руки", weightStep = 2.0, repsStep = 1)

        val workout = WorkoutWithDetails(
            workout = WorkoutEntity(id = 10, date = "2026-12-25"),
            exercises = listOf(
                WorkoutExerciseWithDetails(
                    workoutExercise = WorkoutExerciseEntity(
                        id = 100,
                        workoutId = 10,
                        exerciseId = 1,
                        position = 1,
                        note = "Отличная техника",
                        prevNote = "Спал 6 часов",
                        prevSourceDate = "2026-12-18"
                    ),
                    exercise = squat,
                    sets = listOf(
                        SetWithSupersetItems(
                            set = WorkoutSetEntity(
                                id = 1000,
                                workoutExerciseId = 100,
                                position = 1,
                                weight = 102.5,
                                reps = 6,
                                isFailure = true,
                                note = "Тяжело",
                                prevIsFailure = false,
                                prevNote = null,
                                prevSourceDate = null
                            ),
                            supersetItems = listOf(
                                SupersetItemWithExercise(
                                    item = SupersetItemEntity(
                                        id = 2000,
                                        parentSetId = 1000,
                                        exerciseId = 2,
                                        position = 1,
                                        weight = 16.0,
                                        reps = 12,
                                        isFailure = false,
                                        note = "Памп"
                                    ),
                                    exercise = curls
                                )
                            )
                        )
                    )
                )
            )
        )

        val json = BackupSerializer.exportToJson(listOf(squat, curls), listOf(workout))
        val parsed = BackupSerializer.importFromJson(json)

        assertEquals(2, parsed.exercises.size)
        assertEquals(1, parsed.workouts.size)
        val w = parsed.workouts.first()
        assertEquals("2026-12-25", w.date)
        val ex = w.exercises.first()
        assertEquals("Приседания со штангой", ex.exerciseName)
        assertEquals("Отличная техника", ex.note)
        assertEquals("Спал 6 часов", ex.prevNote)
        val s = ex.sets.first()
        assertEquals(102.5, s.weight, 0.001)
        assertEquals(6, s.reps)
        assertTrue(s.isFailure)
        assertEquals(1, s.supersetItems.size)
        assertEquals("Сгибание рук с гантелями", s.supersetItems.first().exerciseName)
        assertEquals(16.0, s.supersetItems.first().weight, 0.001)
    }
}
