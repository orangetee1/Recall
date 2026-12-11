# Kotlin в Recall

На защите удобно открыть один файл и объяснить, какую задачу решает каждая конструкция. Начните со [Sm2.kt][sm2] для обычного Kotlin, перейдите к [DeckViewModels.kt][deckvm] для типов состояния и к [RecallNavHost.kt][nav] для лямбд, делегатов и DSL. Работа самих библиотек разобрана в [конспекте по технологиям](TECHNOLOGIES.md).

## 1. Читаем сигнатуру из проекта

```kotlin
fun Schedule.afterReview(grade: Grade, today: LocalDate): Schedule
```

Это заголовок функции, которая вычисляет следующее расписание карточки. Слева от точки указан **получатель** расширения. Вызов выглядит как `card.schedule.afterReview(grade, today())`. В теле функции свойства `repetitions` и `easeFactor` принадлежат текущему `Schedule`. В скобках указаны два параметра с типами, после скобок — тип результата. Функция создаёт и возвращает новый `Schedule`. Расширение объявлено на уровне файла и доступно в другом пакете через `import`. [Определение в Sm2.kt][sm2] · [вызов в RoomReviews][reviews]

| Что встречается | Как прочитать на примере Recall |
|---|---|
| `package`, `import` | Пакет даёт объявлениям полное имя. Импорт позволяет писать короткое. В `ReviewScreen.kt` имя `Card` обозначает модель карточки, в `DeckScreens.kt` импортирован одноимённый компонент Material. Импортировать можно также функцию расширения или отдельный метод, например `org.junit.Assert.assertEquals`. |
| Объявления верхнего уровня, вложенные и локальные объявления | Цвета темы и функции экранов объявлены прямо в файлах. `Showing` вложен в `ReviewState` и называется `ReviewState.Showing`. Функция `third` внутри метода `Sm2Test` видна лишь в этом методе. Локальная `suspend fun add` в тесте Room использует базу из окружения. |
| `private` и видимость по умолчанию | `private fun FlipCard` доступна внутри файла. `private fun showCard` доступна внутри класса. `ReviewScreen` и `ReviewViewModel` по умолчанию публичны. Имя `_state` само по себе доступа не ограничивает, это соглашение об именовании. |
| `fun`, блочное тело, тело-выражение | У функции с телом в фигурных скобках результат возвращается через `return`, как в `afterReview`. Запись `fun toDay(date: LocalDate): Long = date.toEpochDay()` возвращает значение справа. При теле-выражении Kotlin часто выводит тип результата, как у `RoomReviews.dueCards`. |
| Позиционные, именованные и необязательные аргументы | `Schedule(today, repetitions = 5, intervalDays = 49, easeFactor = 1.6)` сочетает два способа передачи. В `Schedule(today)` остальные поля получают значения по умолчанию. `vm.edit(answer = it)` меняет ответ, значение параметра `question` по умолчанию берётся из текущего состояния при вызове. |
| Разделители и комментарии | Код использует переносы строк, блоки в `{}`, завершающие запятые в многострочных списках. `//` вводит комментарий до конца строки, `/* … */` — блочный, как в файлах темы. |

## 2. Значения, свойства и типы

| Конструкция | Пример | Что важно объяснить |
|---|---|---|
| `val`, `var`, вывод типа | `val card = queue[index]`, `private var reviewed = 0` | У `val` нет присваивания нового значения, `var` можно переназначить. Тип выводится из выражения. У `val pending = cards.toMutableList()` ссылка постоянна, содержимое списка изменяется. |
| Вычисляемое свойство | `val canSave get() = …` | Геттер при чтении проверяет фазу редактора и оба поля. Отдельного флага, который надо синхронизировать с текстом, нет. |
| Делегированное свойство `by` | `val container by lazy { AppContainer(this) }` | При первом чтении делегат `lazy` создаёт контейнер, затем возвращает тот же экземпляр. `this` здесь — текущий объект `RecallApplication`. |
| Делегирование состояния Compose | `var menuOpen by remember { mutableStateOf(false) }` | Чтение и присваивание делегируются через `getValue` и `setValue`. Запись `menuOpen = true` меняет наблюдаемое состояние. У `val state by vm.state.collectAsStateWithLifecycle()` нужен только делегат чтения. |
| Отложенная инициализация | `private lateinit var db: RecallDatabase` | В тесте свойство с ненулевым типом получает значение в `@Before`. Если обратиться к нему раньше, возникнет исключение. В отличие от `lazy`, момент присваивания выбирает тест. |
| Числа и логические значения | `Int` для позиции, `Long` для ID и числа дней, `Double` для коэффициента, `Float` для угла, `Boolean` для флагов | `6L` — литерал Long, `180f` — Float, `2.5` и `1e-10` — Double. `10_000` использует разделитель разрядов. `0xFFD0BCFF` записывает цвет шестнадцатеричным числом. `true` и `false` — логические литералы. |
| Строки и шаблоны | `"Q$it"`, `"test-${UUID.randomUUID()}.db"` | В строку подставляется имя или значение выражения. `\n` в сообщении теста задаёт перевод строки, `+` соединяет строки. Тройные кавычки в `@Query` сохраняют многострочный SQL. Параметр SQL `:today` связывает Room, это отдельный механизм. |
| `Unit` и `Nothing` | `onSave: () -> Unit`, `LoadState<Nothing>` | `Unit` означает завершение без содержательного результата. У `Nothing` вообще нет экземпляров. Именно поэтому `Loading` может представлять загрузку данных любого типа при ковариантном `LoadState`. |

Примеры свойств и литералов — в [контейнере приложения][app], [редакторе][editorvm], [цветах темы][colors], [тесте Room][dbtest] и [UI-тесте][uitest]. Механизм делегирования описан в [справочнике Kotlin](https://kotlinlang.org/docs/delegated-properties.html).

## 3. Классы, интерфейсы и тип состояния

- **Класс и первичный конструктор.** В `class RoomReviews(private val cards: CardDao, …) : Reviews` параметр с `val` становится свойством. У `ScreenQuery(query: Flow<T>, scope: CoroutineScope)` параметры используются при инициализации без объявления свойств с этими именами. Объект создаётся вызовом `Deck("Английский")`. Блок `init { load() }` запускает начальную загрузку при создании ViewModel. [RoomReviews][reviews] · [ScreenQuery][deckvm] · [ReviewViewModel][reviewvm]
- **Наследование и реализация интерфейса.** Двоеточие перечисляет супертипы. В `MainActivity : ComponentActivity()` скобки вызывают конструктор базового класса. В объявлении класса `RoomReviews` после двоеточия указан интерфейс `Reviews`, который этот класс реализует. `override` обязателен при переопределении. `super.onCreate(savedInstanceState)` передаёт управление базовой реализации. [MainActivity][activity] · [Reviews][reviews]
- **`interface` и `abstract class`.** Интерфейсы `CardDao`, `DeckDao` и `Reviews` задают операции, доступные вызывающему коду. Абстрактный `RecallDatabase` наследует `RoomDatabase` и объявляет `abstract fun cards()` и `decks()` без тела. Реализацию базы и DAO генерирует Room. Реализацию `Reviews` для приложения написал автор, а в тесте её заменяет объект в памяти. [База][db] · [тест ViewModel][vmtest]
- **`data class`.** Для свойств первичного конструктора Kotlin генерирует сравнение по значениям, `hashCode`, `toString`, компоненты для деструктуризации и `copy`. Например, `current.copy(answerVisible = true)` создаёт новое состояние с прежней карточкой и открытым ответом. Копирование поверхностное. [ReviewState.Showing][reviewvm]
- **`enum class`.** У `Grade` ровно четыре значения, каждое хранит общее для перечисления свойство `quality`. `Grade.Good.quality` равно 4. `Grade.entries` позволяет перебрать все оценки для кнопок. Таким же способом перечислены фазы редактора и действия над колодой. [Алгоритм][sm2] · [кнопки оценок][reviewui]
- **`sealed interface` и `data object`.** Закрытая иерархия задаёт известные компилятору варианты. Единственного экземпляра `ReviewState.Empty` достаточно для пустой очереди. У `ReviewState.Finished(reviewed)` есть собственные данные. В `when (state)` компилятор может проверить полноту разбора. [Модель][reviewvm] · [отображение][reviewui]
- **Анонимный объект.** Выражение `object : BroadcastReceiver() { … }` сразу создаёт экземпляр подкласса с реализацией `onReceive`. Выражение `object : Reviews { … }` в тесте реализует интерфейс и обращается к полям теста. [Приёмник даты][app] · [подмена хранилища][vmtest]

### Зачем в LoadState нужны угловые скобки

```kotlin
sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data object Failed : LoadState<Nothing>
    data class Ready<T>(val value: T) : LoadState<T>
}
```

`T` — параметр типа. Экран списка получает `LoadState<List<DeckSummary>>`, экран одной колоды — `LoadState<DeckWithCards?>`. В последнем случае `Ready(null)` означает, что запрос завершился и колода отсутствует. `Loading` означает, что результат ещё ожидается.

`out T` задаёт ковариантность. Если тип A является подтипом B, то и `LoadState<A>` можно использовать там, где нужен `LoadState<B>`. Тип `Nothing` является подтипом любого типа, поэтому один объект `Loading` подходит обоим экранам. Вызов `map<T, LoadState<T>>` явно указывает тип элемента до и после преобразования. Иначе из единственной ветки с `Ready(it)` компилятор мог бы вывести слишком узкий тип для последующего `emit(Loading)`. [ScreenQuery и LoadState][deckvm] · [вариантность в Kotlin](https://kotlinlang.org/docs/generics.html)

## 4. Ветвления, отсутствие значения и обработка ошибок

| Синтаксис | Разбор на примере исходников |
|---|---|
| `if / else if / else` | `val nextRepetitions = if (grade == Grade.Again) 0 else repetitions + 1` выбирает **значение**. В `save()` цепочка ветвей возвращает фазу редактора. Короткое `if (!form.canSave) return` завершает функцию до записи. |
| `when (x)`, `when { … }` | `when (nextRepetitions)` сопоставляет значение с ветвями, `0, 1 -> 1L` объединяет два случая, `else` покрывает остальные. В `RecallTheme` форма без аргумента проверяет условия сверху вниз. Стрелка указывает результат или действие ветви. |
| `is` и умное приведение | В ветви `is ReviewState.Finished` переменная `state` автоматически имеет доступное поле `reviewed`. После проверки `if (onBack != null)` доступный внутри блока обработчик имеет ненулевой тип. |
| `T?`, `null`, `?.` | `cardId: Long?` допускает отсутствие ID при создании карточки. `deck?.id` читает ID только при наличии колоды, иначе результат равен `null`. В `detail?.deck?.name` безопасные вызовы образуют цепочку. |
| `?:` (оператор Элвиса) | В `savedState["answer"] ?: card?.answer.orEmpty()` справа вычисляется запасной ответ только при отсутствии сохранённого. В `val id = cardId ?: return` запасная ветвь завершает всю функцию. `orEmpty()` — библиотечная функция для получения пустой строки вместо `null`. |
| `as`, `as?`, `!!` | `application as RecallApplication` полагается на класс из манифеста. Ошибочное приведение через `as` выбросит исключение. В `_state.value as? ReviewState.Showing ?: return` несовпадение типа безопасно завершает обработчик. В тесте базы `get(deck, id)!!` проверяет предположение о наличии строки и падает при `null`. |
| Операторы | `==` и `!=` сравнивают значения. `!`, `&&`, `\|\|` выражают отрицание, «и», «или», причём у последних двух правый операнд вычисляется только при необходимости. В коде есть сравнения `>=`, `<`, арифметика `+`, `-`, `*`, `/`, присваивание `=` и увеличение `reviewed++`. `position.toFloat() / total` даёт дробную долю прогресса. |
| `try`, `catch`, `throw` | При ошибке записи ViewModel показывает состояние с возможностью повтора. Отдельный первый `catch (e: CancellationException) { throw e }` сохраняет отмену корутины. Следующий обработчик ловит прочие `Exception`. В UI-тесте `throw AssertionError(…, e)` добавляет дерево экрана к исходному тайм-ауту. |

Посмотреть ветви выбора и обработки ошибок можно в [редакторе][editorvm], [экране повторения][reviewui], [теме][theme] и [UI-тесте][uitest].

## 5. Функции как значения

| Как записано | Что передаётся или выполняется |
|---|---|
| `onRate: (Long, Grade) -> Unit` | Тип функции с двумя параметрами. Экран передаёт в обработчик ID показанной карточки и выбранную оценку. Скобки в `onBack: (() -> Unit)?` делают необязательной всю функцию. |
| `{ id -> … }`, `{ it.id }`, `{ _, _ -> }`, `{}` | Лямбда может назвать параметры, использовать неявное имя `it` для единственного параметра, отбросить ненужные параметры через `_` или иметь пустое тело. Последнее выражение лямбды задаёт её результат. В превью пустые обработчики позволяют показать экран с образцом данных. |
| `RoomReviews(db.cards()) { today }` | Если последний аргумент — функция, лямбду можно вынести за скобки. Тест передаёт источник фиксированной даты. Такая лямбда **захватывает** переменную из окружения. При единственной лямбде скобки вызова можно опустить, например `viewModelScope.launch { … }`. |
| `vm::rate`, `decks::summaries`, `LocalDate::now` | Ссылка на уже объявленную функцию. В первых двух случаях объект-получатель уже привязан. В последнем ссылка на статический метод Java подходит к типу `() -> LocalDate`. Без `()` функция передаётся для последующего вызова. |
| Функции высшего порядка | `write(operation: suspend () -> EditorPhase)` получает операцию, организует общее состояние записи и вызывает `operation()`. Слово `suspend` разрешает приостановку внутри функции либо лямбды и требует соответствующего контекста вызова. Запуск и отмену обеспечивают корутины. |
| Функции области видимости | `cardId?.let { cards.get(deckId, it) }` выполняет блок для имеющегося ID и возвращает результат блока. `IntentFilter().apply { addAction(…) }` настраивает объект через неявный `this` и возвращает фильтр. `ReviewViewModel(…).also { dispatcher.scheduler.runCurrent() }` выполняет побочное действие и возвращает исходную модель. |
| Лямбда с получателем, DSL | В `graphicsLayer { rotationY = … }` свойства доступны через неявный объект слоя. В `LazyColumn { items(…) { row -> … } }` внешний блок работает в области построителя списка, внутренний получает элемент. Gradle использует тот же синтаксис в `android { defaultConfig { … } }`. DSL — предметный интерфейс из обычных функций и свойств Kotlin. |
| Цепочка вызовов, расширения-свойства | `Modifier.fillMaxSize().padding(…)` последовательно строит модификатор. `16.dp` и `16.sp` обращаются к свойствам-расширениям чисел, предоставленным Compose. |

Примеры — в [навигации][nav], [экране колод][deckui], [редакторе][editorvm], [тесте Room][dbtest] и [скрипте сборки][build].

## 6. Циклы, коллекции и стандартная библиотека

- **Перебор и диапазон.** `for (grade in row)` обходит элементы, `for (id in 1L..2L)` перебирает оба конца замкнутого диапазона. Отдельно выражение `name in setOf(…)` проверяет принадлежность. `repeat(3) { … }` в тесте — вызов функции стандартной библиотеки. [Кнопки оценок][reviewui] · [тест ViewModel][vmtest] · [тест алгоритма][sm2test]
- **Индексирование.** `queue[index]` вызывает получение элемента по индексу с нуля. `pending[0] = …` заменяет элемент изменяемого списка. `savedState["openCard"] = id` использует тот же синтаксис операторов `get` и `set` с ключом-строкой. В `savedState.get<Long>("openCard")` тип явно передан методу. [Модель повторения][reviewvm] · [тест ViewModel][vmtest]
- **Коллекции и операции.** `listOf`, `emptyList<Card>()`, `List(2) { … }`, `setOf` и `mapOf` создают соответствующие коллекции. У `List<Card>` доступны операции чтения. `toMutableList()` создаёт изменяемую копию для `remove`, `removeAt`, `clear`. `toList()` в тестовом хранилище позволяет вернуть снимок очереди. `size`, `isEmpty`, `isNotEmpty`, `first`, `single` дают размер, проверку или выбранный элемент. `single()` требует ровно одного элемента. [Тест ViewModel][vmtest] · [тест базы][dbtest]
- **Преобразование данных.** `map { it.id }` превращает карточки в список ID, `filter` отбирает элементы, `forEach` выполняет действие, `count { it }` считает истинные результаты. `associateBy { it.deck.id }` строит словарь, затем `getValue(first)` ищет сводку по ID. `sortedBy { it.id }` возвращает отсортированный список. `Grade.entries.chunked(2)` разбивает оценки на пары. Вызов `first()` у списка читает его первый элемент, а `Flow.first()` собирает поток до первого результата. [Тест базы][dbtest] · [экраны колод][deckui] · [экран повторения][reviewui]
- **Инфиксный вызов и деструктуризация.** `today to listOf(…)` вызывает функцию `to` и создаёт `Pair`. В цикле `for ((date, expected) in …)` две переменные получают компоненты пары. В UI-тесте инфиксная функция `and` объединяет два условия поиска элемента. В Gradle так же читаются `id(…) version "1.0.0"` и `alias(…) apply false`. [Тест Room][dbtest] · [UI-тест][uitest] · [настройки сборки][settings]
- **Строки и числа.** `trim()` убирает крайние пробелы, `isNotBlank()` исключает пустой и полностью пробельный ввод, `take(8)` берёт префикс строки. `ceil` округляет интервал вверх, `toLong()` преобразует число к типу хранимого интервала, `coerceAtLeast(1.3)` задаёт нижнюю границу коэффициента. [Редактор][editorvm] · [расчёт интервала][sm2] · [UI-тест][uitest]

## 7. Аннотации, литералы классов и связь с Java

| Запись | Кто её использует |
|---|---|
| `@Entity(…)`, `@Database(entities = [Deck::class, Card::class], version = 1)` | Аннотации передают Room метаданные схемы. Квадратные скобки здесь задают массив в аргументе аннотации. Аналогично `indices = [Index(…)]` описывает составной индекс. Полный набор аннотаций Room — в [разделе о хранении](TECHNOLOGIES.md#room). |
| `Deck::class`, `RecallDatabase::class.java` | Первая форма даёт ссылку на Kotlin-класс (`KClass`), вторая получает Java-представление (`Class`) для `Room.databaseBuilder`. Это другой смысл `::`, чем в ссылке на метод `vm::rate`. |
| `@Composable`, `content: @Composable () -> Unit`, `@Preview` | Аннотацию можно поставить над функцией или у её типа. Здесь компилятор Compose обрабатывает функции интерфейса, а Android Studio показывает превью с заданными параметрами, например с `locale = "ru"`. |
| `@Serializable`, `@OptIn(ExperimentalCoroutinesApi::class)` | Первая включает генерацию сериализатора маршрута. Вторая отмечает осознанное использование экспериментального API, например `flatMapLatest`. Аналогичный opt-in у `ScreenLayout` относится к Material 3. |
| `@RunWith(AndroidJUnit4::class)`, `@Before`, `@After`, `@Test`, `@get:Rule` | JUnit выбирает исполнитель, подготовку, очистку и методы-проверки. Префикс `get:` направляет аннотацию на сгенерированный геттер свойства `ui`, чтобы правило увидел JUnit. |
| Java API из Kotlin | `LocalDate.of` и `UUID.randomUUID()` вызывают статические методы, `Bundle?` приходит из Android SDK. Синтаксис Kotlin-свойства, например `file("schemas").absolutePath`, может обращаться к Java-геттеру. |

Примеры — в [схеме Room][db], [общей разметке][layout], [навигации][nav], [UI-тесте][uitest] и [сборке][build].

## Проверка перед защитой

1. **Почему `val state` обновляется?** Ссылка на поток постоянна. ViewModel записывает новое значение в `_state.value`, а подписчик получает его через `asStateFlow()`.
2. **Как вывести на экран новое состояние без изменения прежнего объекта?** Вызвать `copy` с изменившимся полем, например `current.copy(saving = true)`, и присвоить результат `_state.value`.
3. **Чем полезна передача `today: () -> LocalDate`?** Приложение получает местную дату в момент вызова, а тест подставляет фиксированную. Один и тот же расчёт можно проверить на границе дней.
4. **Где проходит граница языка и библиотеки?** В `viewModelScope.launch { … }` фигурные скобки выражают Kotlin-лямбду, область жизни даёт AndroidX Lifecycle, а функцию запуска предоставляет kotlinx.coroutines. [Подробный разбор технологий](TECHNOLOGIES.md)

[sm2]: ../app/src/main/java/com/orangetee/recall/study/Sm2.kt
[deckvm]: ../app/src/main/java/com/orangetee/recall/ui/DeckViewModels.kt
[editorvm]: ../app/src/main/java/com/orangetee/recall/ui/CardEditorViewModel.kt
[reviewvm]: ../app/src/main/java/com/orangetee/recall/ui/ReviewViewModel.kt
[deckui]: ../app/src/main/java/com/orangetee/recall/ui/DeckScreens.kt
[reviewui]: ../app/src/main/java/com/orangetee/recall/ui/ReviewScreen.kt
[nav]: ../app/src/main/java/com/orangetee/recall/ui/RecallNavHost.kt
[layout]: ../app/src/main/java/com/orangetee/recall/ui/ScreenLayout.kt
[theme]: ../app/src/main/java/com/orangetee/recall/ui/theme/Theme.kt
[colors]: ../app/src/main/java/com/orangetee/recall/ui/theme/Color.kt
[app]: ../app/src/main/java/com/orangetee/recall/RecallApplication.kt
[activity]: ../app/src/main/java/com/orangetee/recall/MainActivity.kt
[db]: ../app/src/main/java/com/orangetee/recall/data/RecallDatabase.kt
[reviews]: ../app/src/main/java/com/orangetee/recall/data/Reviews.kt
[dbtest]: ../app/src/androidTest/java/com/orangetee/recall/RecallDatabaseTest.kt
[uitest]: ../app/src/androidTest/java/com/orangetee/recall/RecallFlowTest.kt
[sm2test]: ../app/src/test/java/com/orangetee/recall/Sm2Test.kt
[vmtest]: ../app/src/test/java/com/orangetee/recall/ReviewViewModelTest.kt
[build]: ../app/build.gradle.kts
[settings]: ../settings.gradle.kts
