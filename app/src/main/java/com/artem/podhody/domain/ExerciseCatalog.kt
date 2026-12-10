package com.artem.podhody.domain

import com.artem.podhody.data.entity.normalizeExerciseName

object ExerciseCatalog {

    val popularRussianExercises: List<String> = listOf(
        // Грудь
        "Жим штанги лёжа",
        "Жим гантелей лёжа",
        "Жим штанги на наклонной",
        "Жим гантелей на наклонной",
        "Отжимания на брусьях",
        "Разведение гантелей лёжа",
        "Сведение рук в кроссовере",
        "Жим в тренажёре Смита",
        // Спина
        "Подтягивания",
        "Подтягивания с весом",
        "Становая тяга",
        "Тяга штанги в наклоне",
        "Тяга гантели одной рукой",
        "Тяга верхнего блока",
        "Тяга горизонтального блока",
        "Тяга Т-грифа",
        "Гиперэкстензия",
        "Шраги со штангой",
        // Ноги
        "Приседания со штангой",
        "Фронтальные приседания",
        "Жим ногами",
        "Румынская тяга",
        "Выпады с гантелями",
        "Болгарские выпады",
        "Разгибание ног в тренажёре",
        "Сгибание ног лёжа",
        "Подъём на носки стоя",
        "Ягодичный мост",
        // Плечи
        "Армейский жим стоя",
        "Жим гантелей сидя",
        "Жим в хаммере на плечи",
        "Махи гантелями в стороны",
        "Махи гантелями в наклоне",
        "Тяга штанги к подбородку",
        "Отведение в кроссовере",
        "Обратная бабочка",
        // Руки
        "Подъём штанги на бицепс",
        "Подъём гантелей на бицепс",
        "Молотки с гантелями",
        "Сгибания на скамье Скотта",
        "Французский жим лёжа",
        "Французский жим на блоке",
        "Разгибание рук на блоке с канатом",
        "Жим узким хватом",
        // Пресс и корпус
        "Подъём ног в висе",
        "Скручивания на блоке",
        "Скручивания на наклонной",
        "Планка"
    )

    fun suggestExercises(
        query: String,
        userHistoryNames: List<String>,
        limit: Int = 8
    ): List<String> {
        val trimmed = query.trim()
        val seenKeys = HashSet<String>()
        val combinedOrdered = ArrayList<String>()

        for (name in userHistoryNames) {
            val clean = name.trim()
            if (clean.isNotEmpty() && seenKeys.add(normalizeExerciseName(clean))) {
                combinedOrdered.add(clean)
            }
        }
        for (name in popularRussianExercises) {
            val clean = name.trim()
            if (clean.isNotEmpty() && seenKeys.add(normalizeExerciseName(clean))) {
                combinedOrdered.add(clean)
            }
        }

        if (trimmed.isEmpty()) {
            return combinedOrdered.take(limit)
        }

        val q = trimmed.lowercase()
        val startsWithMatches = combinedOrdered.filter { it.lowercase().startsWith(q) }
        val containsMatches = combinedOrdered.filter {
            !it.lowercase().startsWith(q) && it.lowercase().contains(q)
        }
        return (startsWithMatches + containsMatches).take(limit)
    }
}
