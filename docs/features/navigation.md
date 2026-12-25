# Навигация внутри вкладок

Добавляйте экран в граф той вкладки, в которую пользователь должен вернуться по «Назад».

| Вкладка | Где объявить маршрут | Куда ведёт возврат |
| --- | --- | --- |
| Главная | [Список кнопок](../../app/src/main/java/mrpapermoon/customebutton/navigation/HomeGraph.kt) и [подграф кнопки](../../app/src/main/java/mrpapermoon/customebutton/navigation/ButtonGraph.kt) | Из приглашения в список кнопок. После сохранения приглашение заменяет редактор в стеке. |
| Контакты | [ContactsRoute и contactsGraph](../../app/src/main/java/mrpapermoon/customebutton/navigation/ContactsGraph.kt) | Из приглашения в список «Мои люди». Следующее нажатие «Назад» открывает «Главную». |

## Как добавить вложенный экран

1. Опишите маршрут с `@Serializable` рядом с остальными маршрутами вкладки. Если несколько экранов работают с одной кнопкой, добавьте маршрут в `ButtonRoute` и зарегистрируйте его в `buttonGraph`.
2. Добавьте действие в [NavigationViewModel](../../app/src/main/java/mrpapermoon/customebutton/navigation/NavigationViewModel.kt). Для перехода используйте [NavigationCommand.Open](../../app/src/main/java/mrpapermoon/customebutton/navigation/NavigationCommand.kt). В `replace` можно указать маршрут экрана, который нужно убрать из стека при переходе. Пример есть в `awaitCreation`.
3. Зарегистрируйте `composable` в графе вкладки. Получите общую для всего `MainGraph` навигационную ViewModel через `controller.navigationViewModel(entry)` и передайте экрану обработчики действий. Для возврата используйте `onBack = { navigation.back(entry.id) }`. По идентификатору [исполнитель команды](../../app/src/main/java/mrpapermoon/customebutton/navigation/utils/NavigationExt.kt) проверит, что исходный экран всё ещё активен.
4. Откройте экран, поверните устройство и вернитесь стрелкой или системным жестом. Должен открыться исходный список с нижней панелью. Проверьте и быстрое двойное нажатие на стрелку. Оно должно закрыть только один экран.

## Где создавать ViewModel

Для состояния одного экрана вызывайте `viewModel(factory = factory)` в его `composable`. Пример есть в [графе контактов](../../app/src/main/java/mrpapermoon/customebutton/navigation/ContactsGraph.kt).

Для редактора и приглашения используйте одну [ButtonViewModel](../../app/src/main/java/mrpapermoon/customebutton/ui/button/ButtonViewModel.kt). Ею владеет запись `getBackStackEntry<ButtonGraph>()`. При замене редактора приглашением оставьте подграф в стеке. Возврат в список закроет подграф и освободит ViewModel.

Маршруты редактора и приглашения не требуют аргументов. Источник данных для приглашения выбирает `ButtonViewModel`.

- После создания используйте кнопку, которую вернул [ButtonRepository.add](../../shared/src/commonMain/kotlin/mrpapermoon/customebutton/repository/ButtonRepository.kt). Даже если связь прервётся сразу после сохранения, из этого результата можно собрать ссылку и QR-код.
- При открытии из списка передайте выбранный ID через `NavigationCommand.ShareExistingButton`. [ShareButtonActor](../../shared/src/commonMain/kotlin/mrpapermoon/customebutton/ui/share/ShareButtonActor.kt) заново проверит доступ к кнопке.
- Для восстановления после завершения процесса ViewModel сохраняет в `SavedStateRegistry` подграфа только ID. Восстановленное приглашение проходит ту же проверку доступа. Если ID отсутствует, ViewModel запрашивает возврат в список.

Для новой вкладки добавьте ViewModel её списка в [preloadTabs](../../app/src/main/java/mrpapermoon/customebutton/navigation/TabViewModels.kt) и передайте готовый экземпляр из `MainTabs` в граф. Запускайте загрузку данных при создании ViewModel. После входа `await` дожидается создания обеих ViewModel, а списки загружаются параллельно. Можно пользоваться «Главной», пока загружаются контакты.

Не дублируйте запрос при первом показе вкладки. [Редьюсер контактов](../../shared/src/commonMain/kotlin/mrpapermoon/customebutton/ui/contacts/ContactListEventReducer.kt) обновляет список только при последующих возвратах. При отмене жеста «Назад» дополнительный запрос не нужен. После успешного `connect` [ContactListActor](../../shared/src/commonMain/kotlin/mrpapermoon/customebutton/ui/contacts/ContactListActor.kt) отменяет устаревший запрос и загружает свежие данные, даже если вкладка ещё не открывалась.

## Где задаётся нижняя панель

[Список вкладок](../../app/src/main/java/mrpapermoon/customebutton/navigation/STBBottomNavigationTab.kt) определяет порядок пунктов, подписи, значки и граф каждой вкладки. «Профиль» пока отключён. Если добавляете экран в существующую вкладку, этот список менять не нужно.

[MainTabs](../../app/src/main/java/mrpapermoon/customebutton/navigation/MainTabs.kt) оставляет место для общей панели только на стартовом экране графа вкладки. Вложенный экран занимает всю доступную область. При возврате список и панель остаются неподвижными.
