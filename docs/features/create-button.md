# Создание кнопки

[Правила и примеры](../requirements.md) · [Нормализация в Kotlin](../../shared/src/commonMain/kotlin/mrpapermoon/customebutton/domain/ButtonText.kt) · [Закрытие вложенных экранов](navigation.md)

## Как создать кнопку

Для входа и сохранения нужен [доступ к серверу](../../README.md#запуск). Откройте «Главная» → «+». В поле «Название кнопки» напишите «Мы дома», в поле «Текст уведомления» — «Я уже дома!». Нажмите «Готово» на клавиатуре. Она закроется.

Выберите цвет в палитре или коснитесь кода рядом с образцом и введите шесть знаков, например `58D9AC`. Можно вставить код целиком с решёткой. Нажмите «Далее» под палитрой, чтобы открыть проверку без сохранения.

Сравните круглую кнопку, её вид в списке и пример уведомления. Касание примеров ничего не отправляет. Стрелка возвращает к заполненной форме. «Создать» сохраняет кнопку и открывает приглашение. Нажмите «Назад» в приглашении, чтобы вернуться на «Главную» и увидеть новую кнопку в списке.

Пока идёт сохранение, «Создать» и возврат недоступны. Если сервер не ответил, повторите попытку на экране проверки. Если приложение просит проверить данные, вернитесь к форме и исправьте пустое поле или превышение лимита. Остальные значения сохранятся.

| На форме цвет виден на «Далее» | На проверке можно сравнить все три примера |
| --- | --- |
| ![Два текста, код цвета и палитра](../images/creator/form.png) | ![Круглая кнопка «Мы дома», карточка и уведомление с сообщением «Я уже дома!»](../images/creator/review.png) |

Снимки сделаны на эмуляторе API 36 с демонстрационными данными. Пример уведомления нарисован в Compose. Его заголовок и текст соответствуют [сообщению сервера](../../backend/src/main/kotlin/backend/Firebase.kt).

## Как обрабатывается ввод

Для названия кнопки доступно 24 единицы UTF-16, для уведомления — 200. Пробел после слова виден сразу и учитывается в счётчике. Повторный пробел перезапускает паузу в 1,5 секунды. По её окончании пробел исчезает с экрана и из счётчика. Можно дописать следующее слово, разделитель сохранится. Перемещение курсора и выделение текста паузу не перезапускают.

При потере фокуса поле удаляет пробел в конце. Проверка длины, примеры и сохранение всегда используют текст без пробелов по краям. Непробельные символы, включая `_`, остаются как введены.

<img src="../images/button-text.png" width="300" alt="Ввод текста уведомления. Счётчик виден над клавиатурой.">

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

## Как изменить цвет

Мигающая каретка подсказывает, что код можно изменить. При вводе `#123456` получится тёмно-синий цвет. В палитре можно выбрать оттенок и насыщенность.

Если остановиться на `12`, через 300 мс появится подсказка. Следующий знак её скроет. Можно дописать код, выбрать цвет в палитре или нажать Enter («Готово»), чтобы вернуть прежний код и закрыть клавиатуру.

```text
FUNCTION editColor(previous, source, value)
    IF source = enter THEN
        // П15. Полный код уже применён. Неполный заменяем последним верным.
        closeKeyboard()
        RETURN previous.color, hexRGB(previous.color), allowReview
    END IF
    IF source = palette THEN
        RETURN value, hexRGB(value), allowReview
    END IF
    digits ← uppercase(removeLeadingHash(trim(value)))
    IF length(digits) > 6 OR any digit outside 0–9 and A–F THEN
        RETURN previous
    END IF
    // П13. При изменении кода убираем подсказку и отменяем предыдущий отсчёт.
    IF length(digits) < 6 THEN
        showErrorAfterIdle(300 ms)
        RETURN previous.color, digits, blockReview
    END IF
    // П12. Берём точный RGB, даже когда его яркость ниже яркости палитры.
    RETURN opaqueRGB(digits), digits, allowReview
END FUNCTION
```

## Что видно до сохранения

```text
FUNCTION preview(draft)
    // П2, П9. Все три примера используют один снимок черновика.
    title ← normalize(draft.title, false)
    message ← normalize(draft.notificationText, false)
    SHOW roundButton(title, draft.color)
    subtitle ← IF message is blank THEN none ELSE quoteForLocale(message)
    SHOW listRow(title, subtitle, draft.color)
    SHOW notification(title, message)
END FUNCTION
```

Название «Мы дома» видно на круглой кнопке, в заголовках карточки и уведомления. В карточке на проверке и на «Главной» под названием появится `«Я уже дома!»`. В самом уведомлении останется `Я уже дома!`. Если поле пустое, на его месте нет ни прочерка, ни кавычек. У системного уведомления отступы и значки зависят от устройства.

## Возврат из проверки

```text
FUNCTION backFromReview(state)
    // П6. Закрытие во время запроса могло бы потерять ответ.
    IF NOT state.enabled THEN
        RETURN keepCurrentScreen
    END IF
    // П5. Черновик принадлежит всей операции создания.
    RETURN showFormWithSameDraft
END FUNCTION
```

## Когда сохраняется кнопка

У формы и проверки один черновик. У каждой новой сессии создания свой ID. Ввод и результаты сохранения обрабатываются последовательно. Только успешный запрос заменяет оба экрана приглашением.

```text
FUNCTION confirm(draft, state, id)
    // П6. Защита действует и до ответа, и после успешной записи.
    IF NOT state.enabled THEN
        RETURN state
    END IF
    values ← [draft.title, draft.notificationText]
    limits ← [24, 200]
    FOR EACH i IN [0, 1] DO
        values[i] ← normalize(values[i], false)
        // П3. Пустое поле видно до запуска операции.
        IF values[i] = "" THEN
            RETURN state, ShowError(Input)
        END IF
    END FOR
    state ← state with enabled = false
    PUBLISH state, noEffect
    // П4. Внутри операции до обращения к серверу проверяется весь показанный текст.
    FOR EACH i IN [0, 1] DO
        IF lengthUTF16(values[i]) > limits[i] OR containsISOControl(values[i]) THEN
            RETURN state with enabled = true, ShowError(Input)
        END IF
    END FOR
    // Сервер ожидает и title, и actionText. В оба поля передаём одно название.
    response ← save(id, draft.color, title = values[0], actionText = values[0], notificationText = values[1])
    IF response failed THEN
        // П6. Тот же ID остаётся у следующей попытки.
        RETURN state with enabled = true, ShowError(category(response))
    END IF
    // П7. Проверка открывает приглашение с теми данными, которые вернул сервер.
    RETURN state, OpenInvitation(response.button)
END FUNCTION
```

### Сверка примеров

- П2. В `  Я\t\n  уже дома!  ` начальные разделители пропускаются. Между «Я» и «уже» остаётся один пробел. На проверке и после сохранения в карточке видно `«Я уже дома!»`.
- П3. В строке из пробельных символов содержимое не появляется. Результат пуст, запрос не запускается.
- П4. Две соседние позиции с пробелами занимают в итоге одну. Длина названия равна 22 + 1 + 1 = 24. Ещё одна буква даёт 25, что превышает лимит.
- П6 и П7. После первой команды состояние занято. Вторая команда ничего не отправляет. Отказ разблокирует повтор с тем же ID. Успех оставляет в стеке список и приглашение.
- П10. После паузы на экране «До», в поле ввода `До `. После продолжения ввода на проверку и в запрос попадёт «До встречи_1».
