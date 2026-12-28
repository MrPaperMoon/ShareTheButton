# Как добавить экран во вкладку

Выберите граф по тому, куда пользователь должен вернуться при нажатии «Назад». В [модуле навигации](../../navigation/build.gradle.kts) находятся маршруты и переходы. Экраны и фабрики ViewModel находятся в `:app`. Редьюсеры в `:shared` переводят результаты операций в состояние и эффекты.

| Сценарий | Маршрут | Граф | Куда ведёт «Назад» |
| --- | --- | --- | --- |
| Список кнопок | [HomeRoute](../../navigation/src/main/java/mrpapermoon/customebutton/navigation/HomeRoute.kt) | [HomeGraph](../../navigation/src/main/java/mrpapermoon/customebutton/navigation/HomeGraph.kt) | Из корня «Главной» возвратом управляет Android |
| Форма, проверка и приглашение кнопки | [ButtonRoute](../../navigation/src/main/java/mrpapermoon/customebutton/navigation/ButtonRoute.kt) | [ButtonGraph](../../navigation/src/main/java/mrpapermoon/customebutton/navigation/ButtonGraph.kt) внутри `HomeGraph` | С проверки в форму, из приглашения сразу в список кнопок |
| Список людей и приглашение контакта | [ContactsRoute](../../navigation/src/main/java/mrpapermoon/customebutton/navigation/ContactsRoute.kt) | [ContactsGraph](../../navigation/src/main/java/mrpapermoon/customebutton/navigation/ContactsGraph.kt) | Из приглашения в «Мои люди», затем на «Главную» |

## Где переключаются вход и вкладки

После регистрации профиля [SignInUseCase](../../shared/src/commonMain/kotlin/mrpapermoon/customebutton/usecase/SignInUseCase.kt) вызывает `markRegistered`. [SessionRepositoryImpl](../../shared/src/commonMain/kotlin/mrpapermoon/customebutton/data/SessionRepositoryImpl.kt) выдаёт активный UID, когда текущая учётная запись совпадает с зарегистрированной в DataStore. [STBActor](../../shared/src/commonMain/kotlin/mrpapermoon/customebutton/STBActor.kt) передаёт изменение сессии в [STBEventReducer](../../shared/src/commonMain/kotlin/mrpapermoon/customebutton/STBEventReducer.kt), который обновляет `isLoggedIn`.

[STBActivity](../../app/src/main/java/mrpapermoon/customebutton/STBActivity.kt) наблюдает за состоянием. Пока оно неизвестно, видна заставка. Затем [STBContent](../../app/src/main/java/mrpapermoon/customebutton/STBContent.kt) показывает `WelcomeScreen` без активной сессии или создаёт `MainTabs` после входа. При смене ветки меняется и владелец ViewModel. Навигатор существует только внутри вкладок, поэтому экран входа не отправляет команду перехода и не попадает в стек «Назад».

## Как проверить вход и обе вкладки

При [первом запуске](../../README.md#запуск) выберите «Пропустить». На время входа надпись сменится на «Входим…», повторное нажатие будет недоступно. После входа откроется «Главная». В новой учётной записи списки пусты. На снимках показана учётная запись с двумя кнопками и одним контактом.

| Вход | Главная | Контакты |
| --- | --- | --- |
| ![Гостевой вход](../images/tabs/welcome.png) | ![Кнопки с текстом уведомления в кавычках](../images/tabs/home.png) | ![Карточка контакта с именем](../images/tabs/contacts.png) |

На «Главной» откройте карточку «Обнять» или другую [созданную кнопку](create-button.md). Появится приглашение к этой кнопке. Вернитесь назад и нажмите «+» в «Контактах». Здесь откроется приглашение добавить друг друга в контакты.

В низком окне потяните шапку вверх, чтобы освободить место для списка. В обеих вкладках прокрутите длинный список до конца. Последняя карточка должна оказаться над «+», а в низком окне — рядом с ним.

Перейдите из «Контактов» на «Главную» и сразу потяните список вниз. Вернитесь в «Контакты». Список должен сохранить позицию. Чтобы обновить его, потяните вниз в самих «Контактах». При ошибке рядом с сообщением останется «Повторить».

## Подключить экран

1. Опишите маршрут с `@Serializable` в группе маршрутов своей вкладки. Для вызова из `:app` нужен публичный тип. Например, на «Главной» `HomeRoute` доступен только внутри `:navigation`, а для вложенных экранов кнопки объявлен публичный `ButtonRoute`, который наследует `TabRoute`.
2. Добавьте метод в [TabScreens](../../navigation/src/main/java/mrpapermoon/customebutton/navigation/TabScreens.kt) и зарегистрируйте `composable` в графе. Передайте ему `controller.navigator(entry)`. Аргументы маршрута прочитайте из той же записи через `entry.toRoute<T>()`.
3. Реализуйте метод в [AppTabScreens](../../app/src/main/java/mrpapermoon/customebutton/AppTabScreens.kt). Для модели одного экрана используйте `viewModel(factory = factory)`. Если новая модель получает все зависимости из Metro, зарегистрируйте её через свойство в [STBGraph](../../app/src/main/java/mrpapermoon/customebutton/di/STBGraph.kt) и `initializer` в [ViewModelFactory](../../app/src/main/java/mrpapermoon/customebutton/di/ViewModelFactory.kt). Передайте ViewModel и [Navigator](../../navigation/src/main/java/mrpapermoon/customebutton/navigation/Navigator.kt) в Compose-перегрузку экрана.
4. Свяжите события с переходами в этой перегрузке. Например, [список контактов](../../app/src/main/java/mrpapermoon/customebutton/ui/contacts/ContactListScreen.kt) открывает приглашение через `navigation.open(ContactsRoute.Invite)`. Кнопку возврата свяжите с `navigation::back`. Если переход зависит от результата операции, обработайте эффект редьюсера, когда запись экрана перейдёт в `RESUMED`.
5. Проверьте возврат стрелкой, системным жестом и отмену жеста. Поверните устройство и повторите проверку с прокрученным списком. Двойное нажатие должно закрыть только один экран.

Каждый `Navigator` привязан к конкретной записи. [NavigationViewModel](../../navigation/src/main/java/mrpapermoon/customebutton/navigation/NavigationViewModel.kt) принадлежит корню `MainGraph`. [Исполнитель](../../navigation/src/main/java/mrpapermoon/customebutton/navigation/utils/NavigationExt.kt) применяет команду только от текущей записи в состоянии `RESUMED`. Это исключает переходы с уже закрытого экрана. Нижняя панель вызывает `selectTab(entry.id, target)` у этой же модели. При нажатии создавать ещё один `Navigator` не требуется.

## Открыть приглашение по ID

Оба пути используют `ButtonRoute.Share(buttonId: String)`. Для входа из списка достаточно `navigation.open(ButtonRoute.Share(id))`. После успешного создания передайте `replace = ButtonRoute.Create`, чтобы удалить из стека форму и проверку. Тогда «Назад» сразу вернёт пользователя в список.

[CreateButtonViewModel](../../app/src/main/java/mrpapermoon/customebutton/ui/create/CreateButtonViewModel.kt) принадлежит записи `ButtonRoute.Create`. Открывайте `ButtonRoute.Review` из этой формы. Граф передаёт проверке запись формы, чтобы она получила ту же модель с текстом и цветом в `draftState`. [ShareButtonViewModel](../../app/src/main/java/mrpapermoon/customebutton/ui/share/ShareButtonViewModel.kt) принадлежит записи `ButtonGraph` и доступна по ID из маршрута. Для отрисовки подписывайтесь на `viewState`, для сообщений и переходов — на отдельный поток `effect`.

- При успешном сохранении [редьюсер](../../shared/src/commonMain/kotlin/mrpapermoon/customebutton/ui/create/CreateButtonEventReducer.kt) публикует `OpenInvitation` с ответом PUT. Если приложение в фоне, [экран проверки](../../app/src/main/java/mrpapermoon/customebutton/ui/create/ButtonReviewScreen.kt) выполнит переход при `ON_RESUME`. После удаления формы её ViewModel освобождается.
- Перед заменой редактора [AppTabScreens](../../app/src/main/java/mrpapermoon/customebutton/AppTabScreens.kt) создаёт модель приглашения по ключу `route.buttonId`. Фабрика Metro передаёт [ShareButtonActor](../../shared/src/commonMain/kotlin/mrpapermoon/customebutton/ui/share/ShareButtonActor.kt) ID и ответ PUT. При совпадении ID актор строит ссылку без GET. Экран приглашения получает ту же модель, в том числе при повороте. Возврат в список освобождает весь `ButtonGraph`.
- При входе из списка или восстановлении маршрута в новом процессе приглашение проверяет доступ через GET. При отказе доступен ручной повтор. Если ID пустой, актор сообщает об ошибке через `logNonFatal`, а [редьюсер](../../shared/src/commonMain/kotlin/mrpapermoon/customebutton/ui/share/ShareButtonEventReducer.kt) запрашивает закрытие без обращения к серверу.

## Добавить вкладку

Укажите граф и порядок вкладки в [STBBottomNavigationTab](../../navigation/src/main/java/mrpapermoon/customebutton/navigation/STBBottomNavigationTab.kt), а подпись и значок в [STBBottomNavigationBar](../../app/src/main/java/mrpapermoon/customebutton/widget/STBBottomNavigationBar.kt). Подключите граф в [MainTabs](../../navigation/src/main/java/mrpapermoon/customebutton/navigation/MainTabs.kt). Корневому списку передайте `listModifier.blockGesturesOnExit(navigation)`, как в [ContactsGraph](../../navigation/src/main/java/mrpapermoon/customebutton/navigation/ContactsGraph.kt). Он применяет отступы `Scaffold` и прекращает обработку жестов при уходе с вкладки. Вложенный экран занимает всю область и при закрытии открывает неподвижные список и панель.

Добавьте `Deferred` для модели списка в [TabViewModels](../../app/src/main/java/mrpapermoon/customebutton/di/TabViewModels.kt) и запустите его в `preload()`. Каждая модель сразу начинает загрузку данных. В [AppTabScreens](../../app/src/main/java/mrpapermoon/customebutton/AppTabScreens.kt) используйте `WithViewModel` в корневом экране новой вкладки. Он ждёт только её модель через `await()`.

[Список контактов](../../app/src/main/java/mrpapermoon/customebutton/ui/contacts/ContactListScreen.kt) использует результат предзагрузки при каждом возврате. Жест обновления и кнопка повтора вызывают один обработчик. Перед отправкой `Refresh` он проверяет `navigation.isCurrent`, поскольку жест может завершиться уже после перехода на «Главную». [Редьюсер](../../shared/src/commonMain/kotlin/mrpapermoon/customebutton/ui/contacts/ContactListEventReducer.kt) игнорирует повторный запрос во время загрузки. Успешный `connect` отдельно обновляет список через репозиторий.
