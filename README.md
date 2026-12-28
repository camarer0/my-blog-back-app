# Бэкенд блога

REST API для публикации постов в Markdown, поиска по заголовкам и тегам, загрузки изображений, лайков и комментариев. Приложение использует Java 21, Spring Boot 3.5.16, Spring MVC и Spring Data JDBC. Gradle собирает исполняемый JAR со встроенным Tomcat. Данные хранятся в PostgreSQL 17.

- [Лента постов в браузере](http://localhost/) доступна при отдельном запуске фронтенда.
- [REST API ленты](http://localhost:8080/api/posts?search=&pageNumber=1&pageSize=5) возвращает JSON.

## Сборка и тесты

В репозитории есть Gradle Wrapper 8.14.3. Для сборки нужен JDK 21, а при первом запуске — доступ к репозиториям зависимостей. Команды выполняются из корня проекта.

| Задача | Windows PowerShell | Linux и macOS |
| --- | --- | --- |
| Собрать приложение и запустить тесты | `.\gradlew.bat clean build` | `./gradlew clean build` |
| Только тесты | `.\gradlew.bat test` | `./gradlew test` |
| Только исполняемый JAR | `.\gradlew.bat bootJar` | `./gradlew bootJar` |
| Запуск из исходников | `.\gradlew.bat bootRun` | `./gradlew bootRun` |

Результат сборки — `build/libs/my-blog-back-app.jar`. Отчёт о тестах доступен в `build/reports/tests/test/index.html`.

Для запуска тестов достаточно JDK 21 и Gradle Wrapper. Тестовый профиль использует H2, поэтому PostgreSQL и пароль от рабочей базы для сборки не требуются.

## Настройка PostgreSQL 17

Для новой локальной базы подключитесь к PostgreSQL через `psql -U postgres -d postgres` и выполните команды ниже. При использовании существующей базы блога переходите сразу к настройке подключения.

~~~sql
CREATE ROLE blog LOGIN;
\password blog
CREATE DATABASE blog OWNER blog;
~~~

Настройки подключения читаются из окружения процесса Java. При запуске Spring Boot выполняет [schema.sql](src/main/resources/schema.sql) и создаёт отсутствующие таблицы и индексы. Потребуются права на создание объектов в схеме.

| Переменная | Значение по умолчанию |
| --- | --- |
| `BLOG_DB_URL` | `jdbc:postgresql://localhost:5432/blog` |
| `BLOG_DB_USER` | `blog` |
| `BLOG_DB_PASSWORD` | Обязательная переменная |
| `BLOG_DB_DRIVER` | `org.postgresql.Driver` |
| `SERVER_PORT` | `8080` |

## Запуск из исходников

**Windows PowerShell**

~~~powershell
$secret = Read-Host 'Пароль PostgreSQL' -AsSecureString
$env:BLOG_DB_PASSWORD = [System.Net.NetworkCredential]::new('', $secret).Password
.\gradlew.bat bootRun
~~~

**Bash**

~~~bash
read -rsp 'Пароль PostgreSQL: ' BLOG_DB_PASSWORD
export BLOG_DB_PASSWORD
./gradlew bootRun
~~~

В IntelliJ IDEA откройте корень проекта как Gradle-проект и выберите JDK 21 для Gradle JVM. Для запуска через **Run → Edit Configurations** создайте конфигурацию Gradle с задачей `bootRun`. Укажите `BLOG_DB_PASSWORD` в поле **Environment variables** этой конфигурации. Переменные, заданные в терминале, действуют только в нём и запущенных из него процессах.

## Запуск собранного JAR

После `clean build` или `bootJar` выполните команду в терминале с настроенными переменными подключения к PostgreSQL.

~~~sh
java -jar build/libs/my-blog-back-app.jar
~~~

Выберите один способ запуска. По умолчанию оба используют порт 8080. Остановить приложение в терминале можно сочетанием `Ctrl+C`.

## Проверка API

После запуска откройте [первую страницу ленты](http://localhost:8080/api/posts?search=&pageNumber=1&pageSize=5) или выполните запрос из другого терминала. В Windows используйте `curl.exe`.

~~~sh
curl -fsS "http://localhost:8080/api/posts?search=&pageNumber=1&pageSize=5"
~~~

В пустой базе сервер вернёт такой JSON.

~~~json
{"posts":[],"hasPrev":false,"hasNext":false,"lastPage":1}
~~~

## REST API

| Метод | Путь | Назначение |
| --- | --- | --- |
| GET | `/api/posts` | Получить ленту. Параметры `search`, `pageNumber` и `pageSize` обязательны |
| GET | `/api/posts/{id}` | Получить пост с полным текстом |
| POST | `/api/posts` | Создать пост. Тело запроса содержит `title`, `text`, `tags` |
| PUT | `/api/posts/{id}` | Обновить пост. Тело запроса также содержит `id` |
| DELETE | `/api/posts/{id}` | Удалить пост и связанные комментарии |
| POST | `/api/posts/{id}/likes` | Добавить лайк и получить обновлённый счётчик |
| PUT | `/api/posts/{id}/image` | Загрузить изображение в multipart-поле `image` |
| GET | `/api/posts/{id}/image` | Получить изображение |
| GET | `/api/posts/{postId}/comments` | Получить список комментариев |
| POST | `/api/posts/{postId}/comments` | Добавить комментарий. Тело запроса содержит `text` и `postId` |
| GET | `/api/posts/{postId}/comments/{id}` | Получить комментарий |
| PUT | `/api/posts/{postId}/comments/{id}` | Обновить комментарий. Тело запроса содержит `id`, `text` и `postId` |
| DELETE | `/api/posts/{postId}/comments/{id}` | Удалить комментарий |

В ленте новые посты идут первыми. Нумерация страниц начинается с 1. Пустая строка `search` возвращает ленту без фильтра. В запросе `Java #spring 21 #jdbc` пост должен содержать подстроку `Java 21` в заголовке и оба тега. Поиск по заголовку регистронезависимый, теги сравниваются целиком с учётом регистра. В ленте длинный текст обрезается до 128 символов с добавлением многоточия. Лимит загрузки изображения составляет 10 МиБ.

## Структура и тесты

Юнит-тесты на JUnit 5 проверяют разбор поискового запроса и правила формирования ленты. Интеграционные тесты наследуют общую конфигурацию `@SpringBootTest` и `@AutoConfigureMockMvc`. Профиль `test` использует H2 в режиме PostgreSQL. Spring переиспользует контекст между тестовыми классами и откатывает транзакцию после каждого сценария.

| Пакет | Назначение |
| --- | --- |
| `blog.controller` | REST-контроллеры и обработка ошибок |
| `blog.service` | Правила приложения и границы транзакций |
| `blog.repository` | SQL-запросы к постам и репозиторий комментариев |
| `blog.entity` | Сущности постов, комментариев, изображений и результатов поиска |
| `blog.config` | Настройка CORS|

[BlogApplication](src/main/java/blog/BlogApplication.java) запускает встроенный сервер. Настройки базы и лимиты загрузки файлов находятся в [application.properties](src/main/resources/application.properties).
