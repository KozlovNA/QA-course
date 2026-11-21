# Автотесты API Pizza Delivery

Автотесты на Java 21 с Maven, JUnit 5, REST Assured, Cucumber и Allure.
Тестируемое приложение - [TestProject](https://github.com/NZRV-88/TestProject).

## Что проверяется

- `GET /orders` возвращает `200` и JSON-массив.
- `POST /orders` возвращает `201`, ID в формате UUID, статус `CREATED`
  и ссылку на заказ в заголовке `Location`.
- `GET /orders/{id}` возвращает `200`, запрошенный ID и позиции заказа.
- `GET /orders/{id}` возвращает `400` для некорректного ID и `404` для
  отсутствующего заказа. В обоих случаях проверяются поля JSON-ошибки.

Тесты, которым нужен заказ, создают его перед проверкой и удаляют после неё.
API-клиент, конфигурация и тестовые данные находятся в пакетах `client`,
`config` и `data`. Сценарии Cucumber лежат в `src/test/resources/features`,
а их Java-шаги - в пакете `steps`.

## Запуск тестов

Понадобятся Java 21, Maven и Docker Compose. Если TestProject ещё не
клонирован, выполните:

```bash
git clone https://github.com/NZRV-88/TestProject.git ~/TestProject
```

Запустите приложение:

```bash
cd ~/TestProject
docker compose up --build
```

Когда API будет доступен на `http://localhost:8080`, откройте второй
терминал и выполните из папки `hw4-api-tests`:

```bash
mvn clean test
```

Адрес API можно переопределить, например через
`mvn clean test -DbaseUrl=http://localhost:8081`.

## Отчёт Allure

После прогона соберите отчёт и запустите файловый сервер Python 3.
Команды выполняются из папки `hw4-api-tests`:

```bash
mvn allure:report
python3 -m http.server 8081 --bind 127.0.0.1 \
  --directory target/site/allure-maven-plugin
```

Оставьте сервер запущенным и откройте `http://127.0.0.1:8081/` в браузере.
Если команды выполняются в WSL, этот адрес можно открыть в браузере Windows.

Для следующего прогона выполните в другом терминале:

```bash
mvn test
mvn allure:report
```

Обновите страницу в браузере. Python отдаёт файлы из папки, которую
обновляет `mvn allure:report`, поэтому сервер можно оставить запущенным.

`mvn test` добавляет результаты к предыдущим. Более ранние попытки
одного теста видны во вкладке **Retries**. Чтобы собрать отчёт только
по свежему прогону, выполните `mvn clean test`, а затем `mvn allure:report`.

![Отчёт Allure - пять пройденных тестов](allure-report.png)