# Файловый менеджер

Курсовая работа по дисциплине «Разработка защищенных сетевых приложений», тема №8 «Разработка файлового менеджера».

Приложение на Java с графическим интерфейсом JavaFX:

- показывает содержимое папки и занимаемый объём каждого файла (в Б, КБ, МБ, ГБ, ТБ);
- ищет файлы по части имени без учёта регистра;
- копирует выбранный файл в другую папку, не перезаписывая существующие файлы;
- не падает при ошибках (нет папки, нет прав, файл уже существует): показывает понятное сообщение;
- пишет журнал в консоль и в файл `logs/file-manager.log` (log4j).

## Что нужно для сборки

| Что | Требование |
|-----|------------|
| JDK | версии **от 16 до 24** (код собирается под Java 16) |
| Интернет | нужен при первой сборке: Gradle и библиотеки скачиваются автоматически |
| Gradle | устанавливать не нужно, в проекте есть Gradle Wrapper (`gradlew`) |

Проверить версию Java можно командой `java -version`.

## Быстрый старт

Откройте терминал в папке проекта (там, где лежит файл `build.gradle`).

**Windows (PowerShell):**

```
.\gradlew build
java -jar build\libs\file-manager.jar
```

**Linux / macOS:**

```
./gradlew build
java -jar build/libs/file-manager.jar
```

Команда `build` запускает тесты и собирает исполняемый файл `build/libs/file-manager.jar`.
Первая сборка занимает 1–3 минуты, потому что скачиваются зависимости.

## Основные команды

| Команда | Что делает |
|---------|------------|
| `gradlew test` | запускает модульные тесты JUnit (отчёт: `build/reports/tests/test/index.html`) |
| `gradlew run` | запускает приложение без сборки jar |
| `gradlew build` | тесты и сборка `build/libs/file-manager.jar` |
| `gradlew javadoc` | генерирует документацию (`build/docs/javadoc/index.html`) |

В Windows PowerShell перед `gradlew` ставьте `.\`, в Linux и macOS – `./`.

## Как пользоваться программой

1. При запуске открывается домашняя папка пользователя.
2. Кнопка **«Обзор...»** выбирает другую папку, **«Вверх»** переходит на уровень выше, двойной щелчок по папке открывает её.
3. В таблице видны имя, размер и тип. Под таблицей – число файлов и общий размер.
4. Поле **«Поиск по имени»** оставляет в таблице только подходящие элементы.
5. Чтобы скопировать файл, выберите его в таблице, нажмите **«Копировать в...»** и укажите папку назначения.

## Если сборка не запускается

| Сообщение об ошибке | Причина и решение |
|---------------------|-------------------|
| `Unsupported class file major version 69` (или другой номер) | Установлена слишком новая Java (Gradle в проекте поддерживает до Java 24). Запустите сборку на JDK 16–24, см. ниже |
| `release version 16 not supported` | Установлена Java старее 16. Нужна JDK 16 или новее |
| `Could not resolve ...` / ошибки загрузки | Нет доступа в интернет или к `repo.maven.apache.org`. Проверьте сеть, VPN и прокси |
| `Permission denied` при `./gradlew` (Linux, macOS) | Выполните `chmod +x gradlew` или запустите `sh gradlew build` |

**Как указать нужную JDK для одного запуска.**

Windows (PowerShell):

```
$env:JAVA_HOME="C:\Program Files\Java\jdk-16.0.2"
.\gradlew build
```

Linux / macOS:

```
export JAVA_HOME=/путь/к/jdk-16
./gradlew build
```

Путь замените на тот, где установлена ваша JDK.

## Запуск из IntelliJ IDEA

1. `File → Open` и выберите папку проекта (IDEA распознает его как Gradle-проект).
2. В `File → Project Structure → Project` выберите JDK 16 или новее (до 24).
3. В панели Gradle справа: `Tasks → application → run` – запуск, `Tasks → build → build` – сборка jar.

## Примечания

- Предупреждения вида `WARNING: A restricted method in java.lang.System has been called` при запуске jar на новой Java безобидны.
- В jar входит JavaFX для той операционной системы, на которой он собирался: jar, собранный в Windows, предназначен для Windows. На другой системе соберите его заново командой `gradlew build`.
- Журнал работы пишется в папку `logs` рядом с местом запуска. В репозиторий она не входит.
- Один модульный тест (запрет записи в папку) пропускается в Windows, потому что Windows не ограничивает запись в папку через атрибуты. В Linux и macOS он выполняется.

## Структура проекта

```
src/main/java/ru/kursovaya/filemanager/
├── app/      Launcher, FileManagerApp: запуск JavaFX
├── model/    FileInfo: описание файла или папки
├── service/  FileService, FileOperationException: логика
├── ui/       FileManagerController: окно
└── util/     SizeFormatter: преобразование 1536 в «1,5 КБ»
src/main/resources/   log4j2.xml, view/main.fxml
src/test/java/        модульные тесты JUnit 5
```

## Технологии

Java 16, Gradle, JavaFX 17, Apache log4j 2, JUnit 5, Stream API, JavaDoc.
