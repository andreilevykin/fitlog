package com.fitlog.app.data

object SeedExercises {
    val defaultList: List<ExerciseEntity> = listOf(
        // Грудь
        ExerciseEntity(name = "Жим штанги лёжа", category = "Грудь", weightStep = 2.5, repsStep = 1),
        ExerciseEntity(name = "Жим гантелей на наклонной", category = "Грудь", weightStep = 2.0, repsStep = 1),
        ExerciseEntity(name = "Отжимания на брусьях", category = "Грудь", weightStep = 2.5, repsStep = 1),
        ExerciseEntity(name = "Разводка гантелей лёжа", category = "Грудь", weightStep = 1.0, repsStep = 1),

        // Спина
        ExerciseEntity(name = "Становая тяга", category = "Спина", weightStep = 2.5, repsStep = 1),
        ExerciseEntity(name = "Подтягивания", category = "Спина", weightStep = 1.25, repsStep = 1),
        ExerciseEntity(name = "Тяга штанги в наклоне", category = "Спина", weightStep = 2.5, repsStep = 1),
        ExerciseEntity(name = "Тяга верхнего блока", category = "Спина", weightStep = 2.5, repsStep = 1),

        // Ноги
        ExerciseEntity(name = "Приседания со штангой", category = "Ноги", weightStep = 2.5, repsStep = 1),
        ExerciseEntity(name = "Жим ногами", category = "Ноги", weightStep = 5.0, repsStep = 1),
        ExerciseEntity(name = "Румынская тяга", category = "Ноги", weightStep = 2.5, repsStep = 1),
        ExerciseEntity(name = "Выпады с гантелями", category = "Ноги", weightStep = 2.0, repsStep = 1),
        ExerciseEntity(name = "Подъём на носки стоя", category = "Ноги", weightStep = 2.5, repsStep = 1),

        // Плечи
        ExerciseEntity(name = "Жим штанги стоя", category = "Плечи", weightStep = 2.5, repsStep = 1),
        ExerciseEntity(name = "Жим гантелей сидя", category = "Плечи", weightStep = 2.0, repsStep = 1),
        ExerciseEntity(name = "Махи гантелями в стороны", category = "Плечи", weightStep = 1.0, repsStep = 1),
        ExerciseEntity(name = "Тяга к лицу на блоке", category = "Плечи", weightStep = 1.25, repsStep = 1),

        // Руки
        ExerciseEntity(name = "Сгибание рук с гантелями", category = "Руки", weightStep = 2.0, repsStep = 1),
        ExerciseEntity(name = "Подъём штанги на бицепс", category = "Руки", weightStep = 2.5, repsStep = 1),
        ExerciseEntity(name = "Молотки с гантелями", category = "Руки", weightStep = 2.0, repsStep = 1),
        ExerciseEntity(name = "Французский жим", category = "Руки", weightStep = 1.25, repsStep = 1),
        ExerciseEntity(name = "Разгибание рук на блоке", category = "Руки", weightStep = 2.5, repsStep = 1),

        // Пресс
        ExerciseEntity(name = "Скручивания", category = "Пресс", weightStep = 1.0, repsStep = 1),
        ExerciseEntity(name = "Подъём ног в висе", category = "Пресс", weightStep = 1.0, repsStep = 1),
        ExerciseEntity(name = "Молитва на блоке", category = "Пресс", weightStep = 2.5, repsStep = 1),

        // Другое
        ExerciseEntity(name = "Гиперэкстензия", category = "Другое", weightStep = 2.5, repsStep = 1),
        ExerciseEntity(name = "Прогулка фермера", category = "Другое", weightStep = 2.0, repsStep = 1),
        ExerciseEntity(name = "Махи гирей", category = "Другое", weightStep = 2.0, repsStep = 1)
    )
}
