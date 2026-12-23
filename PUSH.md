# Уведомления о нажатиях

[Запуск и сборка](README.md#запуск) · [Сервер](README.md#сервер)

## Как проходит нажатие

1. При создании кнопки [редьюсер черновика](shared/src/commonMain/kotlin/mrpapermoon/customebutton/ui/create/draft/DraftButtonEventReducer.kt) сохраняет выбор значка. [Мастер](shared/src/commonMain/kotlin/mrpapermoon/customebutton/ui/create/CreateButtonActor.kt) передаёт его в [модель кнопки](shared/src/commonMain/kotlin/mrpapermoon/customebutton/entity/SharedButton.kt) через репозиторий.
2. После входа [Android](app/src/main/java/mrpapermoon/customebutton/push/NotificationPermission.kt) объясняет, зачем нужны уведомления. Системный запрос появляется только после согласия, если требуется разрешение. При старте, смене пользователя, разрешения или токена [воркер](app/src/main/java/mrpapermoon/customebutton/push/SyncPushTokenWorker.kt) сверяет [регистрацию установки](shared/src/commonMain/kotlin/mrpapermoon/customebutton/usecase/SyncPushTokenUseCase.kt) с текущей сессией.
3. При нажатии [API](backend/src/main/kotlin/backend/ButtonApi.kt) выбирает [устройства контактов с общей кнопкой](backend/src/main/kotlin/backend/Store.kt). Один идентификатор и время относятся ко всей рассылке. Данные разных получателей разделены. FCM получает высокий приоритет и TTL 0. При отсутствии немедленной доставки сообщение не хранится.
4. [Android](app/src/main/java/mrpapermoon/customebutton/push/ButtonNotifications.kt) проверяет [снимок](shared/src/commonMain/kotlin/mrpapermoon/customebutton/domain/ButtonPress.kt) и адресата перед публикацией. Нажатие на системное уведомление передаёт снимок в [навигацию](app/src/main/java/mrpapermoon/customebutton/STBNavigation.kt). В маршруте нет текста сообщения.
5. [Экран уведомления](app/src/main/java/mrpapermoon/customebutton/ui/notification/ButtonNotificationScreen.kt) показывает имя, заголовок, значок и исходный текст поверх карточки. Назад возвращает на предыдущий экран.

## Примеры приёмки

| Дано | Когда | Тогда |
| --- | --- | --- |
| Установка без разрешения на Android 13+ | Пропускаю объяснение | Системного запроса нет, приложение доступно, повторный запуск не навязывает запрос |
| Рабочая кнопка | Открываю её уведомление | В шторке и карточке портфель, без сердец |
| Имя ` Guest 123456789abc ` | Открываю уведомление на узком экране | Вижу полное имя без пробелов по краям. Если текст не помещается в круг, имя переходит в карточку |
| Старая кнопка без значка | Получаю нажатие | Нейтральная иконка сообщения |
| Два нажатия | Открываю второе поверх первого | Виден второй снимок, Назад не показывает первый |
| Активная анимация | Ухожу в фон и возвращаюсь | Продолжается оставшаяся часть |
| Открыто уведомление | Поворачиваю устройство | Снимок сохраняется, анимация начинается заново |
| Смена аккаунта | Открываю уведомление прежнего пользователя | Чужой текст не показывается |
| Обрыв соединения | Клиент не получил ответ | Безопасное чтение может повториться. Нажатие повторно не отправляется |

## Совместимость

Значок передаётся строкой `icon` со значением `message`, `heart` или `work`.
Время `sentAt` задано в миллисекундах Unix. У старых сообщений время отправления неизвестно.
Сначала обновите сервер. Перед миграцией сохраните резервную копию базы SQLite.
Существующие клиенты могут получить уведомление без отображения нового значка.

## Проверки

- [API](backend/src/test/kotlin/backend/ButtonRoutesTest.kt) и [рассылка](backend/src/test/kotlin/backend/FirebaseTest.kt) проверяют общий лимит запроса и содержимое запроса к FCM.
- [Контракт снимка](shared/src/commonTest/kotlin/mrpapermoon/customebutton/domain/ButtonPressTest.kt) проверяет совместимость со старыми сообщениями, значок, время и недопустимые поля.
- На эмуляторе [IncomingButtonTest](app/src/androidTest/kotlin/mrpapermoon/customebutton/IncomingButtonTest.kt) передаёт тестовые данные вместо FCM и открывает настоящее системное уведомление. [TabNavigationTest](app/src/androidTest/kotlin/mrpapermoon/customebutton/TabNavigationTest.kt) проверяет восстановление экрана, смену аккаунта, анимацию и возврат в черновик.
