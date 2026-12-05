# Beauty Salon

Курсовой проект: учёт клиентов, записей, оплат, зарплат и расходов салона красоты.
Приложение на Spring Boot 4.1, Thymeleaf, MySQL 8.4, аутентификация через OpenLDAP с запасным входом по MySQL.

## Зависимости

Для запуска через Docker (рекомендуется):
- Docker Desktop с Docker Compose.

Для запуска без Docker:
- JDK 21;
- MySQL 8.4.

Gradle отдельно устанавливать не нужно: проект использует обёртку `gradlew` (`gradlew.bat` в Windows), которая сама скачает Gradle 9.8.1.

## Структура базы данных

Используется MySQL 8.4, база `beauty_salon`. Структура и тестовые данные лежат в `db/init/01-schema.sql`. При первом запуске контейнера MySQL этот файл выполняется автоматически, если том `mysql-data` пуст.

## Учётные записи

| Роль          | Логин      | Пароль  |
|---------------|------------|---------|
| Директор      | `director` | `hash1` |
| Администратор | `admin`    | `hash2` |

Пароли хранятся в двух местах: в OpenLDAP (`ldap/users.ldif`) и в таблице `users` MySQL (bcrypt). Вход сначала проверяется через LDAP, при его недоступности — через MySQL. Если меняете пароль, меняйте его в обоих местах.

## Запуск через Docker Compose

1. Клонируйте репозиторий и перейдите в папку проекта:
   ```bash
   git clone https://github.com/nastya-d/beauty-salon.git
   cd beauty-salon
   ```

2. Создайте файл `.env` на основе шаблона и задайте пароль для MySQL:
   ```bash
   cp .env.example .env          # Linux / macOS
   copy .env.example .env        # Windows
   ```
   В `.env` укажите `DB_ROOT_PASSWORD=ваш_пароль`. Переменная `LDAP_ADMIN_PASSWORD` необязательна: если её нет, используется `admin_password`.

3. Запустите контейнеры:
   ```bash
   docker compose up --build
   ```

4. Откройте http://localhost:8080 и войдите под одной из учётных записей из таблицы выше.

Открываемые порты на вашем компьютере:
- 8080 — приложение;
- 3307 — MySQL (например, для подключения через DBeaver; пользователь `root`, пароль из `.env`);
- 389 — OpenLDAP.

### Перезагрузка LDAP-пользователей

OpenLDAP загружает `users.ldif` только при первом запуске с пустым томом. Чтобы применить изменения в `users.ldif`, удалите только LDAP-тома и пересоберите контейнер. MySQL при этом не затрагивается:

```bash
docker compose rm -sf openldap
docker volume rm beauty-salon_ldap-data beauty-salon_ldap-config
docker compose up -d --build openldap
```

Не используйте `docker compose down -v`: флаг `-v` удаляет также том MySQL, то есть все данные салона (мастера, услуги, клиенты, записи, оплаты). Если нужно полностью пересоздать базу, сначала сохраните её командой:

```bash
docker compose exec mysql mysqldump -uroot -p"ваш_пароль" beauty_salon > backup.sql
```

## Запуск без Docker

1. Запустите MySQL 8.4 на `localhost:3306`, создайте базу `beauty_salon` и загрузите в неё `db/init/01-schema.sql`.

2. Задайте переменные окружения:
   - `DB_PASSWORD` — пароль пользователя MySQL (`root` по умолчанию).

3. Запустите приложение:
   ```bash
   ./gradlew bootRun           # Linux / macOS
   gradlew.bat bootRun         # Windows
   ```

4. Откройте http://localhost:8080.

Без Docker OpenLDAP не запущен, поэтому в логе появляется строка `LDAP недоступен`. Это ожидаемо: приложение проверяет логин и пароль по таблице `users` в MySQL.

Сборка исполняемого jar:
```bash
./gradlew bootJar
java -jar build/libs/beauty-salon-0.0.1-SNAPSHOT.jar
```

## Запуск тестов

```bash
./gradlew test              # Linux / macOS
gradlew.bat test            # Windows
```

## Устранение неполадок

- **Порт 8080 или 389 занят.** Остановите приложение, запущенное в IntelliJ, или другой контейнер на этом порту.
- **Приложение не видит LDAP в Docker.** Проверьте `docker compose ps`: все три сервиса должны быть в статусе `Up`. В логах приложения не должно быть строки `LDAP недоступен`.
- **Вход по паролю из `users.ldif` не работает.** Пересоздайте LDAP по инструкции выше: LDAP загружает файл только при пустом томе.