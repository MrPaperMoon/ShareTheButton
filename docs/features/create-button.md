# Создание кнопки

[Правила и примеры](../requirements.md) · [Нормализация в Kotlin](../../shared/src/commonMain/kotlin/mrpapermoon/customebutton/domain/ButtonText.kt) · [Закрытие вложенных экранов](navigation.md)

## Как создать кнопку

Откройте «Главная» → «+». Введите название, подпись действия и текст уведомления. Измените цвет в палитре. «Далее» и «Создать» используют выбранный цвет. Касание пустого места убирает клавиатуру. «Далее» открывает проверку без сохранения.

Сравните круглую кнопку, её вид в списке и пример уведомления. Касание примеров ничего не отправляет. Стрелка возвращает к заполненной форме. «Создать» сохраняет кнопку и открывает приглашение. Закройте приглашение, чтобы увидеть новую кнопку в списке.

| На форме цвет виден на «Далее» | На проверке можно сравнить все три примера |
| --- | --- |
| ![Три поля, зелёный оттенок и одно действие «Далее»](../images/creator/form.png) | ![Круглая кнопка, строка списка и макет уведомления с тем же текстом](../images/creator/review.png) |

Снимки сделаны на эмуляторе API 36 с демонстрационными данными. Пример уведомления нарисован в Compose. Его заголовок и текст соответствуют [сообщению сервера](../../backend/src/main/kotlin/backend/Firebase.kt).

## Как обрабатывается ввод

Все три поля однострочные. При наборе разрешён один пробел в конце слова, чтобы можно было начать следующее. При выходе из поля крайние пробелы убираются. Проверка и сохранение используют один вариант строки. Непробельные символы, включая `_`, остаются как введены. Проверка длины учитывает итоговый текст.

```text
FUNCTION normalize(text, editing)
    result ← ""
    spacePending ← false
    FOR EACH char IN text DO
        IF char is whitespace THEN
            // П2, П3. Начальные пробелы не дают содержимого.
            spacePending ← length(result) > 0
        ELSE
            IF spacePending THEN
                result ← result + " "
                spacePending ← false
            END IF
            result ← result + char
        END IF
    END FOR
    IF editing AND spacePending THEN
        RETURN result + " "
    END IF
    RETURN result
END FUNCTION
```

## Пример на Kotlin

Вызов из модуля с зависимостью на `shared` проверяет перенос строки, табуляцию, пробелы по краям и введённое подчёркивание.

```kotlin
import mrpapermoon.customebutton.domain.normalizeButtonText

fun main() {
    val result = normalizeButtonText("  See\t\nyou_1  ")
    check(result == "See you_1")
    println(result)
}
```

Результат в консоли — `See you_1`. Для ввода следующего слова `normalizeButtonText("See   ", editing = true)` временно оставит один пробел в конце.

## Что видно до сохранения

```text
FUNCTION preview(draft)
    // П2, П9. Все три примера используют один снимок черновика.
    title ← normalize(draft.title, false)
    label ← normalize(draft.actionText, false)
    message ← normalize(draft.notificationText, false)
    SHOW roundButton(label, draft.color)
    SHOW listRow(title, label, draft.color)
    SHOW notification(title, message)
END FUNCTION
```

Для «Встречи» надпись «Напомнить» появляется в круге и под заголовком строки. В уведомлении заголовок «Встреча», текст «До встречи_1». Пустое значение обозначается прочерком. У системного уведомления отступы и значки зависят от устройства.

## Возврат из проверки

```text
FUNCTION backFromReview(state)
    // П6. Закрытие во время запроса могло бы потерять ответ.
    IF state.saving OR state.savedId ≠ null THEN
        RETURN keepCurrentScreen
    END IF
    // П5. Черновик принадлежит всей операции создания.
    RETURN showFormWithSameDraft
END FUNCTION
```

## Когда сохраняется кнопка

Если текст слишком длинный, после подтверждения появится название поля и его лимит. Вернитесь стрелкой и исправьте текст. Пока сохраняется кнопка, рядом с «Создать» виден индикатор, цвет фона сохраняется.

У формы и проверки один черновик. У каждой новой сессии создания свой ID. Ввод и результаты сохранения обрабатываются последовательно. Только успешный запрос заменяет оба экрана приглашением.

```text
FUNCTION confirm(draft, state, id)
    // П6. Защита действует и до ответа, и после успешной записи.
    IF state.saving OR state.savedId ≠ null THEN
        RETURN state
    END IF
    values ← [draft.title, draft.actionText, draft.notificationText]
    limits ← [24, 24, 200]
    FOR EACH i IN [0, 1, 2] DO
        values[i] ← normalize(values[i], false)
        // П3. Пустое поле видно до запуска операции.
        IF values[i] = "" THEN
            RETURN state with error = Input
        END IF
    END FOR
    state ← state with saving = true, error = null
    PUBLISH state
    // П4. Внутри операции до обращения к серверу проверяется весь показанный текст.
    FOR EACH i IN [0, 1, 2] DO
        IF lengthUTF16(values[i]) > limits[i] OR containsISOControl(values[i]) THEN
            RETURN state with saving = false, error = Input
        END IF
    END FOR
    response ← save(id, draft.color, values)
    IF response failed THEN
        // П6. Тот же ID остаётся у следующей попытки.
        RETURN state with saving = false, error = category(response)
    END IF
    RETURN state with saving = false, savedId = id
END FUNCTION
```

### Сверка примеров

- П2. В `  До\t\n  встречи_1  ` начальные разделители пропускаются. Перед «в» добавляется один пробел. В конце `editing = false`, поэтому результат равен «До встречи_1».
- П3. В строке из пробельных символов содержимое не появляется. Результат пуст, запрос не запускается.
- П4. Две соседние позиции с пробелами занимают в итоге одну. Длина названия равна 22 + 1 + 1 = 24. Ещё одна буква даёт 25, что превышает лимит.
- П6 и П7. После первой команды состояние занято. Вторая команда ничего не отправляет. Отказ разблокирует повтор с тем же ID. Успех оставляет в стеке список и приглашение.

## Связанные операции

- [Обработка текста](../../shared/src/commonMain/kotlin/mrpapermoon/customebutton/domain/ButtonText.kt) и [подготовка черновика](../../shared/src/commonMain/kotlin/mrpapermoon/customebutton/ui/create/CreateButtonExt.kt) дают один результат для предпросмотра и сохранения.
- [Состояние создания](../../shared/src/commonMain/kotlin/mrpapermoon/customebutton/ui/create/CreateButtonViewState.kt) определяет, можно ли исправить поля и повторить запрос.
- [Сохранение в репозитории](../../shared/src/commonMain/kotlin/mrpapermoon/customebutton/repository/ButtonRepository.kt) использует ID из текущего сеанса. [Инструкция для открытия справочника](../../README.md#справочник-kotlin-api) ведёт к описанию входных данных и ошибок.
- На Android использованы [однострочные поля](https://developer.android.com/develop/ui/compose/text/user-input), [обработка жестов](https://developer.android.com/develop/ui/compose/touch-input/pointer-input/understand-gestures) и [кнопки Material 3](https://developer.android.com/develop/ui/compose/components/button). Образец [уведомления](https://developer.android.com/design/ui/mobile/guides/home-screen/notifications) отрисован средствами Compose.
