# Как добавить экран во вкладку

Выберите граф по тому, куда пользователь должен вернуться при нажатии «Назад». В [модуле навигации](../../navigation/build.gradle.kts) находятся маршруты и переходы. Реализация экранов, создание ViewModel и решения по результатам операций остаются в `:app`.

| Сценарий | Маршрут | Граф | Куда ведёт «Назад» |
| --- | --- | --- | --- |
| Список кнопок | [HomeRoute](../../navigation/src/main/java/mrpapermoon/customebutton/navigation/HomeRoute.kt) | [HomeGraph](../../navigation/src/main/java/mrpapermoon/customebutton/navigation/HomeGraph.kt) | Из корня «Главной» возвратом управляет Android |
| Редактор и приглашение кнопки | [ButtonRoute](../../navigation/src/main/java/mrpapermoon/customebutton/navigation/ButtonRoute.kt) | [ButtonGraph](../../navigation/src/main/java/mrpapermoon/customebutton/navigation/ButtonGraph.kt) внутри `HomeGraph` | Из приглашения сразу в список кнопок |
| Список людей и приглашение контакта | [ContactsRoute](../../navigation/src/main/java/mrpapermoon/customebutton/navigation/ContactsRoute.kt) | [ContactsGraph](../../navigation/src/main/java/mrpapermoon/customebutton/navigation/ContactsGraph.kt) | Из приглашения в «Мои люди», затем на «Главную» |

## Подключить экран

1. Опишите маршрут с `@Serializable` в группе маршрутов своей вкладки. Для вызова из `:app` нужен публичный тип. Например, на «Главной» `HomeRoute` доступен только внутри `:navigation`, а для вложенных экранов кнопки объявлен публичный `ButtonRoute`, который наследует `TabRoute`.
2. Добавьте метод в [TabScreens](../../navigation/src/main/java/mrpapermoon/customebutton/navigation/TabScreens.kt) и зарегистрируйте `composable` в графе. Передайте ему `controller.navigator(entry)`. Для общей ViewModel передайте также запись родительского графа.
3. Реализуйте метод в [AppTabScreens](../../app/src/main/java/mrpapermoon/customebutton/AppTabScreens.kt). Для модели одного экрана используйте `viewModel(factory = factory)`. Если новая модель получает все зависимости из Metro, зарегистрируйте её через свойство в [STBGraph](../../app/src/main/java/mrpapermoon/customebutton/di/STBGraph.kt) и `initializer` в [ViewModelFactory](../../app/src/main/java/mrpapermoon/customebutton/di/ViewModelFactory.kt). Для общей ViewModel укажите `viewModelStoreOwner = owner`. Передайте ViewModel и [Navigator](../../navigation/src/main/java/mrpapermoon/customebutton/navigation/Navigator.kt) в Compose-перегрузку экрана.
4. Свяжите события с переходами в этой перегрузке. Например, [список контактов](../../app/src/main/java/mrpapermoon/customebutton/ui/contacts/ContactListScreen.kt) открывает приглашение через `navigation.open(ContactsRoute.Invite)`. Кнопку возврата свяжите с `navigation::back`. Если переход зависит от результата сохранения, решение принимает ViewModel фичи.
5. Проверьте возврат стрелкой, системным жестом и отмену жеста. Поверните устройство и повторите проверку с прокрученным списком. Двойное нажатие должно закрыть только один экран.

Каждый `Navigator` привязан к конкретной записи. [NavigationViewModel](../../navigation/src/main/java/mrpapermoon/customebutton/navigation/NavigationViewModel.kt) принадлежит корню `MainGraph`. [Исполнитель](../../navigation/src/main/java/mrpapermoon/customebutton/navigation/utils/NavigationExt.kt) применяет команду только от текущей записи в состоянии `RESUMED`. Это исключает переходы с уже закрытого экрана.

## Разделить состояние между редактором и приглашением

Оба экрана используют одну [ButtonViewModel](../../app/src/main/java/mrpapermoon/customebutton/ui/button/ButtonViewModel.kt) записи `ButtonGraph`. Возврат в список освобождает её. Новый вход создаёт новую модель.

- При открытии из списка `ButtonRoute.Share(id)` задаёт начальный выбор. При первом создании модели фабрика Metro передаёт его в конструктор через `@Assisted`.
- После сохранения `ButtonViewModel` вызывает `navigation.open(ButtonRoute.Share(), replace = ButtonRoute.Create)`. В стеке остаётся подграф. Приглашение строится из результата [ButtonRepository.add](../../shared/src/commonMain/kotlin/mrpapermoon/customebutton/repository/ButtonRepository.kt) без повторного запроса кнопки.
- Для восстановления после завершения процесса ViewModel сохраняет в `SavedStateRegistry` подграфа только ID. [ShareButtonActor](../../shared/src/commonMain/kotlin/mrpapermoon/customebutton/ui/share/ShareButtonActor.kt) проверяет доступ при восстановлении и при входе из списка. Без ID восстановленное приглашение закрывается.

## Добавить вкладку

Укажите граф и порядок вкладки в [STBBottomNavigationTab](../../navigation/src/main/java/mrpapermoon/customebutton/navigation/STBBottomNavigationTab.kt), а подпись и значок в [STBBottomNavigationBar](../../app/src/main/java/mrpapermoon/customebutton/widget/STBBottomNavigationBar.kt). Подключите граф в [MainTabs](../../navigation/src/main/java/mrpapermoon/customebutton/navigation/MainTabs.kt). Только корневому списку передайте `listModifier` с отступами `Scaffold`. Вложенный экран занимает всю область и при закрытии открывает неподвижные список и панель.

Добавьте модель списка в [preloadTabs](../../app/src/main/java/mrpapermoon/customebutton/di/TabViewModels.kt). После входа `await` дожидается создания моделей. Каждая сразу запускает загрузку данных. Первый показ списка использует уже начатый запрос. Пример повторного обновления при возврате есть в [ContactListEventReducer](../../shared/src/commonMain/kotlin/mrpapermoon/customebutton/ui/contacts/ContactListEventReducer.kt).
