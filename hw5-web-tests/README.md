# Веб-автотесты UI Testing Playground

Три сценария на Java 21 с Maven, Selenide, Cucumber и Allure.
Тестируемый сайт - [UI Testing Playground](http://uitestingplayground.com/home).

## Сценарии

- **Client Side Delay** - дождаться появления надписи после нажатия
  кнопки, проверить текст и нажать на надпись.
- **Overlapped Element** - прокрутить внутренний блок до поля Name,
  ввести имя и проверить значение поля.
- **File Upload** - выбрать `upload-test.txt` в форме внутри `iframe`
  и проверить имя файла и счётчик `1 file(s) selected`.

Проект использует паттерн Page Object. В пакете `pages` находятся
`HomePage` и классы трёх страниц с локаторами и действиями.
Сценарии Cucumber лежат в `src/test/resources/features`, их Java-шаги -
в пакете `steps`. `BrowserHooks` настраивает и закрывает Chrome,
а при падении сценария прикрепляет скриншот к отчёту.

## Запуск тестов

Понадобятся JDK 21, Maven и доступ к UI Testing Playground.
Chrome запускается в headless-режиме.

Из папки `hw5-web-tests` выполните:

```bash
mvn clean test
```

## Просмотр отчёта Allure

После прогона соберите отчёт и запустите файловый сервер Python 3
из папки `hw5-web-tests`:

```bash
mvn allure:report
python3 -m http.server 8083 --bind 127.0.0.1 \
  --directory target/site/allure-maven-plugin
```

Откройте `http://127.0.0.1:8083/`. После следующего прогона достаточно
снова выполнить `mvn allure:report` и обновить страницу в браузере.

![Итоговый отчёт Allure - три пройденных сценария](allure-report.png)

[Пример вложения при контрольном падении](allure-failure.png)