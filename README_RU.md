<div align="center">

# Подходы (Podhody)

Оффлайн-дневник тренировок для Android на **Kotlin + Jetpack Compose + Room**, выполненный в формате «блокнота с памятью и блоками на одном листе» с автоматическим сравнением результатов между неделями.

<p>
  <img src="https://img.shields.io/badge/Kotlin-2.0-0D1117?style=for-the-badge&logo=kotlin&logoColor=7F52FF" alt="Kotlin 2.0" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-0D1117?style=for-the-badge&logo=jetpackcompose&logoColor=4285F4" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-0D1117?style=for-the-badge&logo=android&logoColor=3DDC84" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Room-SQLite%20%2B%20KSP-0D1117?style=for-the-badge&logo=sqlite&logoColor=42A5F5" alt="Room SQLite" />
  <a href="https://github.com/ShelomentsevYaroslav/podhody-android/actions/workflows/android-ci.yml">
    <img src="https://img.shields.io/github/actions/workflow/status/ShelomentsevYaroslav/podhody-android/android-ci.yml?branch=main&style=for-the-badge&label=Android%20CI&labelColor=0D1117" alt="Android CI" />
  </a>
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-MIT-0D1117?style=for-the-badge&logoColor=white" alt="MIT License" />
  </a>
</p>

[English](README.md) · **Русский**

</div>

---

## Основные возможности

* **Блоки на одном листе недели**: сворачиваемые тренировочные блоки (например, *«День 1 · Грудь и трицепс»*, *«День 2 · Спина»*) с 7 цветами меток, изменением порядка и подсчётом суммарного тоннажа.
* **Преемственность недель**: кнопка **«Новая неделя»** клонирует структуру блоков и упражнений с выбранной недели с пустыми подходами, а прошлые веса и повторения сразу отображаются как подсказка.
* **Быстрая запись подходов**:
  * Тач-чипсы подходов прямо в карточке упражнения и инлайн-кнопка `+`.
  * Предзаполнение из последнего подхода или соответствующего подхода прошлой недели, шаговые кнопки `±2.5 кг` и `±1 повт`, кнопка **«Сохранить и +1»** с тактильным откликом.
  * Поддержка упражнений со своим весом (пустое поле веса для подтягиваний и брусьев).
  * Отметка **«Разминочный подход (Р)»** — такие подходы визуально выделяются и не искажают тоннаж и сравнение.
* **Автоматическое сравнение с прошлой неделей**:
  * Сравнение ведётся с ближайшей предыдущей неделей, где были рабочие подходы этого упражнения.
  * Цветной бейдж прогресса (`▲` рост, `▼` спад, `±` смешанно, `=` без изменений) по макс. весу и тоннажу (или по повторениям для bodyweight-упражнений).
  * Раскрываемая построчная детализация по каждому рабочему подходу и сводки по блоку и неделе.
* **История и линейный график**: по тапу на название упражнения открываются все прошлые недели, личные рекорды и кастомный `Canvas`-график (Макс. вес / Тоннаж / Повторения).
* **Автодополнение названий**: подсказки из личной истории пользователя (в приоритете) и встроенного каталога из ~50 популярных упражнений.
* **Встроенный таймер отдыха**: пресеты `60 / 90 / 120 / 180с`, корректировка `±15с`, живой отсчёт в шапке на базе `SystemClock.elapsedRealtime()` и вибрация по окончании.
* **Тёмная и светлая темы**: спортивная контрастная тёмная тема по умолчанию и светлый «бумажный» вариант с сохранением выбора в DataStore.

---

## Архитектура и оптимизации производительности

* **MVVM + Unidirectional Data Flow**: `Room` → `Flow` (`distinctUntilChanged`) → `MainViewModel` → `StateFlow<WeekSheetUiState>`.
* **Тяжёлые расчёты вне UI-потока**: сопоставление прошлых недель, расчёт дельт и форматирование чипсов выполняются на `Dispatchers.Default`.
* **Плавный скролл `LazyColumn` без джиттера**:
  * Плоский список типизированных элементов `SheetListItem` (`BlockHeader`, `BlockEmpty`, `ExerciseRow`, `BlockFooter`) со стабильными `key` и `contentType`.
  * Отказ от `IntrinsicSize.Min`: боковая цветная полоса и внешняя рамка блока рисуются за один проход через `Modifier.drawBehind`.
  * Изолированная рекомпозиция таймера (`TimerHeaderButton`, `RestTimerBarHost`, `TimerCompletionEffect`) — экран и список не перерисовываются при тиках таймера.
  * `@Immutable` модели и ленивое создание `DropdownMenu`.
* **Оптимизированная Release-сборка**: R8-минификация и сжатие ресурсов (`isMinifyEnabled = true`, `isShrinkResources = true`) — итоговый APK ~1.5 МБ.

---

## Стек технологий

* **Язык**: Kotlin 2.0
* **UI**: Jetpack Compose (Material 3), Edge-to-Edge, Custom `Canvas`
* **Хранение данных**: Room (SQLite + KSP), Jetpack DataStore Preferences
* **Асинхронность**: Kotlin Coroutines & Flow
* **Тесты**: JUnit 4 (юнит-тесты калькулятора прогресса, парсеров и каталога)
* **CI**: GitHub Actions (автоматический прогон тестов и сборка Release APK)

---

## Сборка и тесты

```bash
# Прогон юнит-тестов
./gradlew :app:testDebugUnitTest

# Сборка R8 Release APK
./gradlew :app:assembleRelease
```

Требования: JDK 17, Android SDK 35 (Min SDK 26 / Android 8.0+).
