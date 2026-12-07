package ru.kursovaya.filemanager.service;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import ru.kursovaya.filemanager.model.FileInfo;

/**
 * Сервис файлового менеджера: чтение каталога, поиск и фильтрация
 * файлов (Stream API) и копирование файла в другую директорию.
 *
 * <p>Все ошибки файловой системы (нет каталога, нет прав, файл уже существует)
 * преобразуются в {@link FileOperationException}, поэтому приложение
 * не падает, а UI может показать понятное сообщение.</p>
 */
public class FileService {

    private static final Logger LOGGER = LogManager.getLogger(FileService.class);

    /** Сначала каталоги, затем файлы; внутри группы по имени без учёта регистра. */
    private static final Comparator<FileInfo> DEFAULT_ORDER =
            Comparator.comparing(FileInfo::directory, Comparator.reverseOrder())
                    .thenComparing(FileInfo::name, String.CASE_INSENSITIVE_ORDER);

    /**
     * Возвращает содержимое каталога вместе с размером каждого файла.
     *
     * @param directory путь к каталогу
     * @return отсортированный список элементов каталога
     * @throws FileOperationException если каталог не существует, не является
     *                                каталогом или недоступен для чтения
     */
    public List<FileInfo> listFiles(Path directory) throws FileOperationException {
        validateReadableDirectory(directory);
        LOGGER.info("Чтение каталога: {}", directory);
        try (Stream<Path> paths = Files.list(directory)) {
            List<FileInfo> files = paths
                    .map(this::readFileInfo)
                    .flatMap(Optional::stream)
                    .sorted(DEFAULT_ORDER)
                    .toList();
            LOGGER.info("Найдено элементов: {}", files.size());
            return files;
        } catch (IOException | UncheckedIOException e) {
            LOGGER.error("Ошибка чтения каталога {}", directory, e);
            throw new FileOperationException("Не удалось прочитать каталог: " + directory, e);
        }
    }

    /**
     * Ищет элементы, в имени которых содержится подстрока (без учёта регистра).
     *
     * @param files список элементов
     * @param query искомая подстрока; пустая строка возвращает все элементы
     * @return элементы с подходящими именами
     */
    public List<FileInfo> searchByName(List<FileInfo> files, String query) {
        String normalizedQuery = normalize(query);
        LOGGER.debug("Поиск по имени: '{}'", normalizedQuery);
        return files.stream()
                .filter(file -> normalize(file.name()).contains(normalizedQuery))
                .toList();
    }

    /**
     * Оставляет только файлы (не каталоги) размером не меньше заданного.
     *
     * @param files    список элементов
     * @param minBytes минимальный размер в байтах
     * @return файлы, удовлетворяющие условию
     */
    public List<FileInfo> filterByMinSize(List<FileInfo> files, long minBytes) {
        LOGGER.debug("Фильтр по размеру: >= {} байт", minBytes);
        return files.stream()
                .filter(file -> !file.directory())
                .filter(file -> file.sizeBytes() >= minBytes)
                .toList();
    }

    /**
     * Сортирует элементы по убыванию размера.
     *
     * @param files список элементов
     * @return новый отсортированный список
     */
    public List<FileInfo> sortBySizeDescending(List<FileInfo> files) {
        return files.stream()
                .sorted(Comparator.comparingLong(FileInfo::sizeBytes).reversed())
                .toList();
    }

    /**
     * Считает суммарный размер файлов (каталоги не учитываются).
     *
     * @param files список элементов
     * @return суммарный размер в байтах
     */
    public long calculateTotalSize(List<FileInfo> files) {
        return files.stream()
                .filter(file -> !file.directory())
                .mapToLong(FileInfo::sizeBytes)
                .sum();
    }

    /**
     * Копирует файл в другую директорию под тем же именем.
     * Существующий файл не перезаписывается.
     *
     * @param source          копируемый файл
     * @param targetDirectory каталог назначения
     * @return путь к созданной копии
     * @throws FileOperationException если источник или каталог назначения некорректны,
     *                                нет прав, либо файл с таким именем уже существует
     */
    public Path copyFile(Path source, Path targetDirectory) throws FileOperationException {
        validateRegularFile(source);
        validateWritableDirectory(targetDirectory);
        Path target = targetDirectory.resolve(source.getFileName());
        return performCopy(source, target);
    }

    /**
     * Копирует файл и переводит ошибки ввода-вывода в {@link FileOperationException}.
     *
     * @param source исходный файл
     * @param target путь создаваемой копии
     * @return путь к созданной копии
     * @throws FileOperationException если копирование не удалось
     */
    private Path performCopy(Path source, Path target) throws FileOperationException {
        LOGGER.info("Копирование: {} -> {}", source, target);
        try {
            Files.copy(source, target);
            LOGGER.info("Файл успешно скопирован: {}", target);
            return target;
        } catch (FileAlreadyExistsException e) {
            throw logAndWrap("Файл уже существует в целевой папке: " + target, e);
        } catch (AccessDeniedException e) {
            throw logAndWrap("Недостаточно прав для копирования: " + target, e);
        } catch (IOException e) {
            throw logAndWrap("Ошибка при копировании файла: " + source, e);
        }
    }

    /**
     * Читает атрибуты элемента файловой системы.
     *
     * @param path путь к элементу
     * @return описание элемента или пустой {@link Optional}, если элемент недоступен
     */
    private Optional<FileInfo> readFileInfo(Path path) {
        try {
            BasicFileAttributes attributes = Files.readAttributes(path, BasicFileAttributes.class);
            boolean isDirectory = attributes.isDirectory();
            long size = isDirectory ? 0 : attributes.size();
            return Optional.of(new FileInfo(path, path.getFileName().toString(), size, isDirectory));
        } catch (IOException e) {
            LOGGER.warn("Пропущен недоступный элемент {}: {}", path, e.getMessage());
            return Optional.empty();
        }
    }

    /**
     * Проверяет, что каталог существует и доступен для чтения.
     *
     * @param directory проверяемый каталог
     * @throws FileOperationException если проверка не пройдена
     */
    private void validateReadableDirectory(Path directory) throws FileOperationException {
        validateDirectoryExists(directory);
        if (!Files.isReadable(directory)) {
            throw logAndWrap("Нет прав на чтение каталога: " + directory, null);
        }
    }

    /**
     * Проверяет, что каталог существует и доступен для записи.
     *
     * @param directory проверяемый каталог
     * @throws FileOperationException если проверка не пройдена
     */
    private void validateWritableDirectory(Path directory) throws FileOperationException {
        validateDirectoryExists(directory);
        if (!Files.isWritable(directory)) {
            throw logAndWrap("Нет прав на запись в каталог: " + directory, null);
        }
    }

    /**
     * Проверяет, что путь задан, существует и является каталогом.
     *
     * @param directory проверяемый путь
     * @throws FileOperationException если проверка не пройдена
     */
    private void validateDirectoryExists(Path directory) throws FileOperationException {
        if (Objects.isNull(directory) || !Files.exists(directory)) {
            throw logAndWrap("Каталог не существует: " + directory, null);
        }
        if (!Files.isDirectory(directory)) {
            throw logAndWrap("Указанный путь не является каталогом: " + directory, null);
        }
    }

    /**
     * Проверяет, что путь указывает на существующий читаемый обычный файл.
     *
     * @param file проверяемый путь
     * @throws FileOperationException если проверка не пройдена
     */
    private void validateRegularFile(Path file) throws FileOperationException {
        if (Objects.isNull(file) || !Files.exists(file)) {
            throw logAndWrap("Файл не существует: " + file, null);
        }
        if (!Files.isRegularFile(file)) {
            throw logAndWrap("Копировать можно только файлы, не каталоги: " + file, null);
        }
        if (!Files.isReadable(file)) {
            throw logAndWrap("Нет прав на чтение файла: " + file, null);
        }
    }

    /**
     * Записывает ошибку в журнал и создаёт исключение с тем же сообщением.
     *
     * @param message сообщение об ошибке
     * @param cause   исходная причина или {@code null}
     * @return готовое исключение, которое нужно выбросить
     */
    private FileOperationException logAndWrap(String message, Throwable cause) {
        LOGGER.error(message, cause);
        return cause == null
                ? new FileOperationException(message)
                : new FileOperationException(message, cause);
    }

    /**
     * Приводит текст к нижнему регистру и убирает пробелы по краям.
     *
     * @param text исходный текст, может быть {@code null}
     * @return нормализованная строка; для {@code null} возвращается пустая строка
     */
    private String normalize(String text) {
        return text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
    }
}
