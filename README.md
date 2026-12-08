# Бэкенд блога

REST API для публикации постов в Markdown. Поддерживает комментарии, лайки, загрузку изображений, поиск по заголовкам и тегам и постраничную выдачу ленты.

Приложение использует **Java 21**, **Spring Framework 6.2** и **Spring Data JDBC**. Maven собирает WAR для **Tomcat 11**. Данные хранятся в **PostgreSQL 17**, интеграционные тесты используют **H2**.

## Сборка

Для сборки требуются JDK 21 и Maven. Команды выполняются из корня клонированного репозитория.

~~~sh
mvn clean verify
~~~

Команда запускает тесты и создаёт `target/ROOT.war`. Отдельный запуск тестов выполняется командой `mvn test`. Tomcat и PostgreSQL нужны для запуска приложения.

## Настройка PostgreSQL

Для новой локальной базы подключитесь к PostgreSQL через `psql` с правами администратора. Команда `\password blog` запросит пароль интерактивно.

~~~sql
CREATE ROLE blog LOGIN;
\password blog
CREATE DATABASE blog OWNER blog;
~~~

Настройки передаются через окружение процесса Tomcat.

| Переменная | Значение по умолчанию |
| --- | --- |
| `BLOG_DB_URL` | `jdbc:postgresql://localhost:5432/blog` |
| `BLOG_DB_USER` | `blog` |
| `BLOG_DB_PASSWORD` | Обязательная переменная |
| `BLOG_DB_DRIVER` | `org.postgresql.Driver` |

При запуске Spring выполняет [schema.sql](src/main/resources/schema.sql) и создаёт отсутствующие таблицы и индексы. У пользователя базы должны быть права на создание объектов в её схеме.

## Развёртывание в Tomcat

1. Установите Tomcat 11 и настройте его запуск под JDK 21.
2. Скопируйте `target/ROOT.war` в папку `webapps` экземпляра Tomcat. Имя `ROOT.war` даёт приложению корневой контекст, поэтому в URL API нет имени приложения. Если контекст `ROOT` уже занят, остановите Tomcat и вынесите ранее развёрнутое приложение за пределы `webapps`.
3. Задайте `BLOG_DB_PASSWORD` в окружении и запустите Tomcat. Если Tomcat работает как служба, переменные должны быть доступны процессу службы.

Пример запуска на Windows из PowerShell. Замените путь к Tomcat на путь своей установки.

~~~powershell
$env:CATALINA_HOME = 'C:\Dev\apache-tomcat-11'
$secret = Read-Host 'Пароль PostgreSQL' -AsSecureString
$env:BLOG_DB_PASSWORD = [System.Net.NetworkCredential]::new('', $secret).Password
& "$env:CATALINA_HOME\bin\catalina.bat" run
~~~

В Linux и macOS при заданных `CATALINA_HOME` и `BLOG_DB_PASSWORD` команда запуска выглядит так.

~~~sh
"$CATALINA_HOME/bin/catalina.sh" run
~~~

При стандартном HTTP-порте Tomcat запрос ниже возвращает статус `200 OK`. В Windows можно использовать `curl.exe`.

~~~sh
curl -fsS "http://localhost:8080/api/posts?search=&pageNumber=1&pageSize=5"
~~~

В пустой базе ожидается такой ответ.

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

| Пакет | Назначение |
| --- | --- |
| `blog.controller` | REST-контроллеры и обработка ошибок |
| `blog.service` | Правила приложения и границы транзакций |
| `blog.repository` | SQL-запросы к постам и репозиторий комментариев |
| `blog.entity` | Сущности постов, комментариев, изображений и результатов поиска |
| `blog.config` | Конфигурация Spring MVC, подключения к БД и транзакций |

Тесты на JUnit 5 проверяют разбор поискового запроса, REST-эндпоинты через MockMvc и работу с данными в H2. Интеграционные тесты используют общий кешируемый Spring TestContext и откатывают транзакцию после каждого сценария.
