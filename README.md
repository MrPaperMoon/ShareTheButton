# Share the button

Создайте кнопку с собственным цветом, подписью и сообщением. Отправьте приглашения в контакты и к кнопке. Нажатие на готовую кнопку уведомляет тех из ваших контактов, у кого она тоже есть.

[Как создать кнопку](docs/features/create-button.md) · [Правила ввода и примеры](docs/requirements.md) · [Возврат из приглашений](docs/features/navigation.md) · [Порядок ревью](docs/review.md)

## Первый запуск

1. Откройте проект в Android Studio с Android SDK API 37. Нужен эмулятор или устройство с API 30 и выше. Gradle Wrapper использует [JDK 25](gradle/gradle-daemon-jvm.properties), целевая версия JVM-кода — 17.
2. Выберите `debug`. Для гостевого входа нужны конфигурация Google Services для пакета `mrpapermoon.customebutton.debug`, доступ к Firebase Authentication и работающий API. Параметры сборки описаны [в модуле app](app/build.gradle.kts).
3. В настроенном серверном окружении запустите `./gradlew -p backend run`. По умолчанию сервер слушает `127.0.0.1:8080`, а эмулятор обращается к нему по адресу `http://10.0.2.2:8080`. См. [конфигурацию сервера](backend/src/main/kotlin/backend/ServerConfig.kt).
4. На экране входа нажмите «Пропустить», затем «+» на вкладке «Главная». Заполните форму, выберите цвет и нажмите «Далее». На отдельном экране проверьте три примера и нажмите «Создать». Закройте приглашение, чтобы увидеть кнопку в списке.

На физическом устройстве используйте доступный ему сервер. Свойство Gradle `buttonApiOrigin` задаёт HTTPS-адрес без пути и завершающего слеша для обоих вариантов. У `release` нет адреса по умолчанию. Без него APK собирается, но войти и сохранить кнопку через API нельзя. На экране входа доступны гостевая сессия и повтор после ошибки. Кнопки Google и Apple отключены.

## Как устроено приложение

- [Android](app/src/main/java/mrpapermoon/customebutton/) содержит Compose-экраны, нативные ViewModel, навигацию, ZXing и системную отправку ссылок. [Граф Metro](app/src/main/java/mrpapermoon/customebutton/di/STBAndroidGraph.kt) подключает репозитории HTTP API в обеих сборках.
- [Общая часть](shared/src/commonMain/kotlin/mrpapermoon/customebutton/) содержит модели, обработчики событий, редьюсеры и репозитории. ViewModel владеет состоянием. Редьюсер последовательно применяет события, Actor выполняет операции с данными. Форма и проверка используют одну ViewModel графа создания.
- [Сервер](backend/src/main/kotlin/backend/) на Ktor проверяет пользователя, хранит кнопки и контакты в SQLite и отправляет уведомления через FCM. В приложении DataStore хранит признак регистрации для текущего UID. Загруженные кнопки кэшируются в памяти с привязкой к аккаунту. В проекте остались адаптеры Room и Firestore, они не подключены к текущему Android-графу.
- [Приглашения и получатели](SHARING.md) описывают обе ссылки, совместное использование и правила отправки. Отсканировать QR-код можно внешним приложением.

В `shared` настроены Android, JVM, iOS ARM64 и iOS Simulator ARM64. Хост приложения реализован для Android. Интерфейс переведён на английский, русский, испанский, португальский, турецкий и китайский.

## Сборка и проверки

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :shared:jvmTest :app:lintDebug
./gradlew -p backend test
```

В Windows используйте `.\gradlew.bat`. Набор критических тестов охватывает привязку к аккаунту, проверку приглашений, права на кнопки, повтор сохранения, выбор получателей и защиту от повторного нажатия. Сценарии интерфейса для ручной проверки есть в [руководстве](docs/features/create-button.md) и [описании навигации](docs/features/navigation.md).

## Справочник Kotlin API

```bash
./gradlew :shared:apiDocs
```

Задача использует [Dokka](https://kotlinlang.org/docs/dokka-gradle.html) для генерации справочника из KDoc и упаковывает HTML в `shared/build/distributions/api-docs.zip`. Распакуйте архив. Запустите из его корня `python -m http.server 18566 --bind 127.0.0.1` и откройте `http://127.0.0.1:18566/index.html`.

В пакете `mrpapermoon.customebutton.domain` откройте `normalizeButtonText` и сравните [пример и результат](docs/features/create-button.md#пример-на-kotlin). В `mrpapermoon.customebutton.repository` откройте `ButtonRepository` → `add` → `SharedButton`, чтобы проверить поведение при повторной попытке и структуру сохраняемых данных.
