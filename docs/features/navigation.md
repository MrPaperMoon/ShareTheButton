# Навигация внутри вкладок

Добавляйте экран в граф той вкладки, в которую пользователь должен вернуться по «Назад».

| Вкладка | Где объявить маршрут | Куда ведёт возврат |
| --- | --- | --- |
| Главная | [HomeRoute и homeGraph](../../app/src/main/java/mrpapermoon/customebutton/navigation/HomeGraph.kt) | Из приглашения в список кнопок. После сохранения приглашение заменяет редактор в стеке. |
| Контакты | [ContactsRoute и contactsGraph](../../app/src/main/java/mrpapermoon/customebutton/navigation/ContactsGraph.kt) | Из приглашения в список «Мои люди». Следующее нажатие «Назад» открывает «Главную». |

## Как добавить вложенный экран

1. Опишите маршрут с `@Serializable` рядом с остальными маршрутами вкладки. В аргументах передавайте идентификатор, как в `HomeRoute.ShareButton(buttonId)`. Его читает [фабрика ViewModel](../../app/src/main/java/mrpapermoon/customebutton/di/ViewModelFactory.kt) через `toRoute`.
2. Добавьте действие в [NavigationViewModel](../../app/src/main/java/mrpapermoon/customebutton/navigation/NavigationViewModel.kt). Для перехода используйте `Open`. В `replace` можно указать маршрут экрана, который нужно убрать из стека при переходе. Пример есть в `awaitCreation`.
3. Зарегистрируйте `composable` в графе вкладки. Получите общую для всего `MainGraph` навигационную ViewModel через `controller.navigationViewModel(entry)` и передайте экрану обработчики действий. Для возврата используйте `onBack = { navigation.back(entry.id) }`. По идентификатору [исполнитель команды](../../app/src/main/java/mrpapermoon/customebutton/navigation/utils/NavigationExt.kt) проверит, что исходный экран всё ещё активен.
4. Откройте экран, поверните устройство и вернитесь стрелкой или системным жестом. Должен открыться исходный список с нижней панелью. Проверьте и быстрое двойное нажатие на стрелку. Оно должно закрыть только один экран.

## Где создавать ViewModel

Для нового вложенного экрана вызывайте `viewModel(factory = factory)` в его `composable`. При закрытии экрана Android освободит эту ViewModel.

Для новой вкладки добавьте ViewModel её списка в [preloadTabs](../../app/src/main/java/mrpapermoon/customebutton/navigation/TabViewModels.kt) и передайте готовый экземпляр из `MainTabs` в граф. После входа `await` дожидается создания обеих ViewModel. «Главная» начинает загрузку сразу. «Контакты» запрашивают актуальный список при `ON_RESUME`, в том числе после приглашения по ссылке. Обе ViewModel живут до выхода из учётной записи.

## Где задаётся нижняя панель

[Список вкладок](../../app/src/main/java/mrpapermoon/customebutton/navigation/STBBottomNavigationTab.kt) определяет порядок пунктов, подписи, значки и граф каждой вкладки. «Профиль» пока отключён. Если добавляете экран в существующую вкладку, этот список менять не нужно.

[MainTabs](../../app/src/main/java/mrpapermoon/customebutton/navigation/MainTabs.kt) оставляет место для общей панели только на стартовом экране графа вкладки. Вложенный экран занимает всю доступную область. При возврате список и панель остаются неподвижными.
