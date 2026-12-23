# Сборки Android

| Вариант | Application ID | Конфигурация Firebase |
| --- | --- | --- |
| debug | `mrpapermoon.customebutton.debug` | `app/src/debug/google-services.json` |
| release | `mrpapermoon.customebutton` | `app/google-services.json` |

Перед первой отладочной сборкой скачайте в настройках проекта Firebase
`google-services.json` для Android-приложения `mrpapermoon.customebutton.debug`.
Сохраните его в `app/src/debug/`. Git игнорирует этот файл. Если в конфигурации
нет клиента с таким идентификатором, задача `:app:processDebugGoogleServices`
завершится с ошибкой `No matching client found`.

Для ограничения Android-ключа в Google Cloud используйте пару из Application ID
и SHA-1 сертификата, которым подписана установленная сборка. Проверить локальный
сертификат можно командой `./gradlew :app:signingReport`. Для установки через
Google Play используйте сертификат подписи приложения из Play Console.
