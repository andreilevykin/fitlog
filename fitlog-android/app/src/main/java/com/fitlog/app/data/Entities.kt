package com.fitlog.app.data

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.round

const val MAX_WEIGHT = 10000.0
const val MAX_REPS = 10000
const val MIN_WEIGHT_STEP = 0.05
const val MAX_WEIGHT_STEP = 500.0
const val MAX_REPS_STEP = 100

val EXERCISE_CATEGORIES = listOf(
    "Грудь",
    "Спина",
    "Ноги",
    "Плечи",
    "Руки",
    "Пресс",
    "Другое"
)

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "category")
    val category: String,
    @ColumnInfo(name = "weight_step")
    val weightStep: Double = 2.5,
    @ColumnInfo(name = "reps_step")
    val repsStep: Int = 1,
    @ColumnInfo(name = "is_archived")
    val isArchived: Boolean = false
)

@Entity(
    tableName = "workouts",
    indices = [Index(value = ["date"], unique = true)]
)
data class WorkoutEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "date")
    val date: String // YYYY-MM-DD
)

@Entity(
    tableName = "workout_exercises",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutEntity::class,
            parentColumns = ["id"],
            childColumns = ["workout_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exercise_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("workout_id"), Index("exercise_id")]
)
data class WorkoutExerciseEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "workout_id")
    val workoutId: Long,
    @ColumnInfo(name = "exercise_id")
    val exerciseId: Long,
    @ColumnInfo(name = "position")
    val position: Int,
    @ColumnInfo(name = "note")
    val note: String? = null,
    @ColumnInfo(name = "prev_note")
    val prevNote: String? = null,
    @ColumnInfo(name = "prev_source_date")
    val prevSourceDate: String? = null
)

@Entity(
    tableName = "workout_sets",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["workout_exercise_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("workout_exercise_id")]
)
data class WorkoutSetEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "workout_exercise_id")
    val workoutExerciseId: Long,
    @ColumnInfo(name = "position")
    val position: Int,
    @ColumnInfo(name = "weight")
    val weight: Double,
    @ColumnInfo(name = "reps")
    val reps: Int,
    @ColumnInfo(name = "is_failure")
    val isFailure: Boolean = false,
    @ColumnInfo(name = "note")
    val note: String? = null,
    @ColumnInfo(name = "prev_is_failure")
    val prevIsFailure: Boolean = false,
    @ColumnInfo(name = "prev_note")
    val prevNote: String? = null,
    @ColumnInfo(name = "prev_source_date")
    val prevSourceDate: String? = null
)

@Entity(
    tableName = "superset_items",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSetEntity::class,
            parentColumns = ["id"],
            childColumns = ["parent_set_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = ExerciseEntity::class,
            parentColumns = ["id"],
            childColumns = ["exercise_id"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("parent_set_id"), Index("exercise_id")]
)
data class SupersetItemEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "parent_set_id")
    val parentSetId: Long,
    @ColumnInfo(name = "exercise_id")
    val exerciseId: Long,
    @ColumnInfo(name = "position")
    val position: Int,
    @ColumnInfo(name = "weight")
    val weight: Double,
    @ColumnInfo(name = "reps")
    val reps: Int,
    @ColumnInfo(name = "is_failure")
    val isFailure: Boolean = false,
    @ColumnInfo(name = "note")
    val note: String? = null,
    @ColumnInfo(name = "prev_is_failure")
    val prevIsFailure: Boolean = false,
    @ColumnInfo(name = "prev_note")
    val prevNote: String? = null,
    @ColumnInfo(name = "prev_source_date")
    val prevSourceDate: String? = null
)

data class SupersetItemWithExercise(
    @Embedded val item: SupersetItemEntity,
    @Relation(
        parentColumn = "exercise_id",
        entityColumn = "id"
    )
    val exercise: ExerciseEntity
)

data class SetWithSupersetItems(
    @Embedded val set: WorkoutSetEntity,
    @Relation(
        entity = SupersetItemEntity::class,
        parentColumn = "id",
        entityColumn = "parent_set_id"
    )
    val supersetItems: List<SupersetItemWithExercise>
)

data class WorkoutExerciseWithDetails(
    @Embedded val workoutExercise: WorkoutExerciseEntity,
    @Relation(
        parentColumn = "exercise_id",
        entityColumn = "id"
    )
    val exercise: ExerciseEntity,
    @Relation(
        entity = WorkoutSetEntity::class,
        parentColumn = "id",
        entityColumn = "workout_exercise_id"
    )
    val sets: List<SetWithSupersetItems>
)

data class WorkoutWithDetails(
    @Embedded val workout: WorkoutEntity,
    @Relation(
        entity = WorkoutExerciseEntity::class,
        parentColumn = "id",
        entityColumn = "workout_id"
    )
    val exercises: List<WorkoutExerciseWithDetails>
)

data class HistoricalPerformance(
    @ColumnInfo(name = "weight") val weight: Double,
    @ColumnInfo(name = "reps") val reps: Int,
    @ColumnInfo(name = "date") val date: String,
    @ColumnInfo(name = "ex_pos") val exPos: Int,
    @ColumnInfo(name = "set_pos") val setPos: Int,
    @ColumnInfo(name = "sub_pos") val subPos: Int
)

data class DeletedSetSnapshot(
    val set: WorkoutSetEntity,
    val supersetItems: List<SupersetItemEntity>
)

sealed interface UndoTrashItem {
    data class SetItem(val snapshot: DeletedSetSnapshot) : UndoTrashItem
    data class SupersetRow(val item: SupersetItemEntity, val exerciseName: String) : UndoTrashItem
}

sealed interface SaveExerciseResult {
    data class Saved(val id: Long, val restoredFromArchive: Boolean) : SaveExerciseResult
    data class DuplicateActive(val existingId: Long) : SaveExerciseResult
}

fun WorkoutWithDetails.sorted(): WorkoutWithDetails {
    return copy(
        exercises = exercises
            .sortedBy { it.workoutExercise.position }
            .map { ex ->
                ex.copy(
                    sets = ex.sets
                        .sortedBy { it.set.position }
                        .map { s ->
                            s.copy(
                                supersetItems = s.supersetItems.sortedBy { it.item.position }
                            )
                        }
                )
            }
    )
}

fun pickLatestPerformance(
    setPerf: HistoricalPerformance?,
    subPerf: HistoricalPerformance?
): Pair<Double, Int> {
    val best = listOfNotNull(setPerf, subPerf).maxWithOrNull(
        compareBy<HistoricalPerformance> { it.date }
            .thenBy { it.exPos }
            .thenBy { it.setPos }
            .thenBy { it.subPos }
    )
    return if (best != null) {
        roundWeight(best.weight) to best.reps.coerceIn(1, MAX_REPS)
    } else {
        0.0 to 10
    }
}

fun normalizeExerciseName(name: String): String {
    return name.trim().replace(Regex("\\s+"), " ")}

fun exerciseNamesEqual(a: String, b: String): Boolean {
    val ru = Locale("ru")
    return normalizeExerciseName(a).lowercase(ru) == normalizeExerciseName(b).lowercase(ru)
}

fun roundWeight(value: Double): Double {
    if (!value.isFinite() || value <= 0.0) return 0.0
    val clamped = value.coerceAtMost(MAX_WEIGHT)
    return round(clamped * 100.0) / 100.0
}

fun roundWeightStep(value: Double): Double {
    if (!value.isFinite() || value < MIN_WEIGHT_STEP) return 2.5
    val clamped = value.coerceAtMost(MAX_WEIGHT_STEP)
    return round(clamped * 100.0) / 100.0
}

fun formatWeight(value: Double): String {
    if (!value.isFinite() || value <= 0.0) return "0"
    val rounded = roundWeight(value)
    return if (rounded % 1.0 == 0.0) {
        rounded.toLong().toString()
    } else {
        BigDecimal.valueOf(rounded).stripTrailingZeros().toPlainString()
    }
}

fun parseWeightInput(raw: String): Double? {
    val parsed = raw.trim().replace(',', '.').toDoubleOrNull() ?: return null
    if (!parsed.isFinite() || parsed < 0.0 || parsed > MAX_WEIGHT) return null
    return roundWeight(parsed)
}

fun parseWeightStepInput(raw: String): Double? {
    val parsed = raw.trim().replace(',', '.').toDoubleOrNull() ?: return null
    if (!parsed.isFinite() || parsed < MIN_WEIGHT_STEP || parsed > MAX_WEIGHT_STEP) return null
    return round(parsed * 100.0) / 100.0
}

fun parseRepsInput(raw: String): Int? {
    val parsed = raw.trim().toIntOrNull() ?: return null
    if (parsed < 1 || parsed > MAX_REPS) return null
    return parsed
}

fun parseRepsStepInput(raw: String): Int? {
    val parsed = raw.trim().toIntOrNull() ?: return null
    if (parsed < 1 || parsed > MAX_REPS_STEP) return null
    return parsed
}

private val SHORT_DATE_FMT = DateTimeFormatter.ofPattern("dd.MM", Locale("ru"))
private val SHORT_DATE_YEAR_FMT = DateTimeFormatter.ofPattern("dd.MM.yy", Locale("ru"))
private val HEADER_DATE_FMT = DateTimeFormatter.ofPattern("d MMM yyyy, EEE", Locale("ru"))

fun formatSourceDateBadge(isoDate: String?): String {
    if (isoDate.isNullOrBlank()) return ""
    return try {
        val parsed = LocalDate.parse(isoDate)
        if (parsed.year == LocalDate.now().year) {
            parsed.format(SHORT_DATE_FMT)
        } else {
            parsed.format(SHORT_DATE_YEAR_FMT)
        }
    } catch (_: Exception) {
        isoDate
    }
}

fun formatHeaderDate(date: LocalDate): String {
    val today = LocalDate.now()
    val base = date.format(HEADER_DATE_FMT)
    return when (date) {
        today -> "Сегодня • $base"
        today.minusDays(1) -> "Вчера • $base"
        today.plusDays(1) -> "Завтра • $base"
        else -> base
    }
}
