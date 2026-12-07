package ru.kursovaya.filemanager.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import ru.kursovaya.filemanager.model.FileInfo;

/**
 * Модульные тесты {@link FileService}.
 * Позитивные и негативные сценарии разделены по вложенным классам.
 */
class FileServiceTest {

    @TempDir
    Path tempDir;

    private FileService service;

    @BeforeEach
    void setUp() {
        service = new FileService();
    }

    private Path createFile(Path directory, String name, int sizeBytes) throws IOException {
        return Files.write(directory.resolve(name), new byte[sizeBytes]);
    }

    private Path createDirectory(String name) throws IOException {
        return Files.createDirectory(tempDir.resolve(name));
    }

    private static FileInfo fileInfo(String name, long size, boolean directory) {
        return new FileInfo(Path.of(name), name, size, directory);
    }

    // ---------------------------------------------------------------- listFiles

    @Nested
    @DisplayName("listFiles: чтение каталога")
    class ListFilesTests {

        @Test
        @DisplayName("Возвращает файлы с корректными размерами")
        void returnsFilesWithSizes() throws Exception {
            createFile(tempDir, "a.txt", 10);
            createFile(tempDir, "b.txt", 2048);

            List<FileInfo> result = service.listFiles(tempDir);

            assertEquals(2, result.size());
            assertEquals(10, result.get(0).sizeBytes());
            assertEquals(2048, result.get(1).sizeBytes());
        }

        @Test
        @DisplayName("Каталоги идут первыми и имеют размер 0")
        void directoriesComeFirstWithZeroSize() throws Exception {
            createFile(tempDir, "a.txt", 5);
            createDirectory("zeta");

            List<FileInfo> result = service.listFiles(tempDir);

            assertTrue(result.get(0).directory());
            assertEquals("zeta", result.get(0).name());
            assertEquals(0, result.get(0).sizeBytes());
            assertFalse(result.get(1).directory());
        }

        @Test
        @DisplayName("Сортировка по имени без учёта регистра")
        void sortsNamesCaseInsensitively() throws Exception {
            createFile(tempDir, "banana.txt", 1);
            createFile(tempDir, "Apple.txt", 1);
            createFile(tempDir, "cherry.txt", 1);

            List<String> names = service.listFiles(tempDir).stream().map(FileInfo::name).toList();

            assertEquals(List.of("Apple.txt", "banana.txt", "cherry.txt"), names);
        }

        @Test
        @DisplayName("Пустой каталог даёт пустой список")
        void emptyDirectoryGivesEmptyList() throws Exception {
            assertTrue(service.listFiles(tempDir).isEmpty());
        }

        @Test
        @DisplayName("Несуществующий каталог: FileOperationException")
        void missingDirectoryThrows() {
            Path missing = tempDir.resolve("no-such-dir");

            assertThrows(FileOperationException.class, () -> service.listFiles(missing));
        }

        @Test
        @DisplayName("Путь указывает на файл, а не на каталог: FileOperationException")
        void regularFileInsteadOfDirectoryThrows() throws Exception {
            Path file = createFile(tempDir, "file.txt", 1);

            assertThrows(FileOperationException.class, () -> service.listFiles(file));
        }

        @Test
        @DisplayName("null вместо каталога: FileOperationException")
        void nullDirectoryThrows() {
            assertThrows(FileOperationException.class, () -> service.listFiles(null));
        }
    }

    // ----------------------------------------------------- Stream API: фильтры

    @Nested
    @DisplayName("Stream API: поиск, фильтрация, сортировка, сумма")
    class StreamOperationsTests {

        private final List<FileInfo> sample = List.of(
                fileInfo("Report.docx", 500, false),
                fileInfo("report_final.pdf", 3000, false),
                fileInfo("photo.png", 1500, false),
                fileInfo("Documents", 0, true));

        @Test
        @DisplayName("Поиск по подстроке без учёта регистра")
        void searchIgnoresCase() {
            List<FileInfo> result = service.searchByName(sample, "REPORT");

            assertEquals(2, result.size());
        }

        @Test
        @DisplayName("Пустой запрос возвращает все элементы")
        void emptyQueryReturnsAll() {
            assertEquals(sample.size(), service.searchByName(sample, "").size());
        }

        @Test
        @DisplayName("null-запрос обрабатывается как пустой")
        void nullQueryReturnsAll() {
            assertEquals(sample.size(), service.searchByName(sample, null).size());
        }

        @Test
        @DisplayName("Поиск без совпадений даёт пустой список")
        void searchWithoutMatches() {
            assertTrue(service.searchByName(sample, "xyz").isEmpty());
        }

        @Test
        @DisplayName("Фильтр по размеру: граница включена, каталоги исключены")
        void filterByMinSizeIncludesBoundaryAndSkipsDirectories() {
            List<FileInfo> result = service.filterByMinSize(sample, 1500);

            assertEquals(2, result.size());
            assertTrue(result.stream().noneMatch(FileInfo::directory));
            assertTrue(result.stream().allMatch(file -> file.sizeBytes() >= 1500));
        }

        @Test
        @DisplayName("Сортировка по убыванию размера")
        void sortsBySizeDescending() {
            List<Long> sizes = service.sortBySizeDescending(sample).stream()
                    .map(FileInfo::sizeBytes)
                    .toList();

            assertEquals(List.of(3000L, 1500L, 500L, 0L), sizes);
        }

        @Test
        @DisplayName("Суммарный размер не учитывает каталоги")
        void totalSizeIgnoresDirectories() {
            assertEquals(5000, service.calculateTotalSize(sample));
        }

        @Test
        @DisplayName("Суммарный размер пустого списка равен 0")
        void totalSizeOfEmptyListIsZero() {
            assertEquals(0, service.calculateTotalSize(List.of()));
        }
    }

    // ----------------------------------------------------------------- copyFile

    @Nested
    @DisplayName("copyFile: копирование файла")
    class CopyFileTests {

        @Test
        @DisplayName("Файл копируется, содержимое совпадает, оригинал остаётся")
        void copiesFileWithSameContent() throws Exception {
            Path source = tempDir.resolve("source.bin");
            byte[] content = {1, 2, 3, 4, 5};
            Files.write(source, content);
            Path targetDir = createDirectory("target");

            Path copy = service.copyFile(source, targetDir);

            assertEquals(targetDir.resolve("source.bin"), copy);
            assertArrayEquals(content, Files.readAllBytes(copy));
            assertTrue(Files.exists(source));
        }

        @Test
        @DisplayName("Копия сохраняет имя исходного файла")
        void copyKeepsFileName() throws Exception {
            Path source = createFile(tempDir, "Отчёт.txt", 3);
            Path targetDir = createDirectory("target");

            Path copy = service.copyFile(source, targetDir);

            assertEquals("Отчёт.txt", copy.getFileName().toString());
        }

        @Test
        @DisplayName("Пустой файл копируется")
        void copiesEmptyFile() throws Exception {
            Path source = createFile(tempDir, "empty.txt", 0);
            Path targetDir = createDirectory("target");

            Path copy = service.copyFile(source, targetDir);

            assertEquals(0, Files.size(copy));
        }

        @Test
        @DisplayName("Несуществующий источник: FileOperationException")
        void missingSourceThrows() throws Exception {
            Path targetDir = createDirectory("target");

            assertThrows(FileOperationException.class,
                    () -> service.copyFile(tempDir.resolve("ghost.txt"), targetDir));
        }

        @Test
        @DisplayName("Источник является каталогом: FileOperationException")
        void directorySourceThrows() throws Exception {
            Path sourceDir = createDirectory("source-dir");
            Path targetDir = createDirectory("target");

            assertThrows(FileOperationException.class, () -> service.copyFile(sourceDir, targetDir));
        }

        @Test
        @DisplayName("Каталог назначения не существует: FileOperationException")
        void missingTargetDirectoryThrows() throws Exception {
            Path source = createFile(tempDir, "a.txt", 1);

            assertThrows(FileOperationException.class,
                    () -> service.copyFile(source, tempDir.resolve("no-such-dir")));
        }

        @Test
        @DisplayName("Назначение является файлом, а не каталогом: FileOperationException")
        void targetIsFileThrows() throws Exception {
            Path source = createFile(tempDir, "a.txt", 1);
            Path notDirectory = createFile(tempDir, "b.txt", 1);

            assertThrows(FileOperationException.class, () -> service.copyFile(source, notDirectory));
        }

        @Test
        @DisplayName("Файл уже есть в целевой папке: ошибка, оригинал не перезаписан")
        void existingTargetIsNotOverwritten() throws Exception {
            Path source = Files.write(tempDir.resolve("a.txt"), new byte[]{1, 1, 1});
            Path targetDir = createDirectory("target");
            Path existing = Files.write(targetDir.resolve("a.txt"), new byte[]{9});

            assertThrows(FileOperationException.class, () -> service.copyFile(source, targetDir));
            assertArrayEquals(new byte[]{9}, Files.readAllBytes(existing));
        }

        @Test
        @DisplayName("null вместо источника или назначения: FileOperationException")
        void nullArgumentsThrow() throws Exception {
            Path source = createFile(tempDir, "a.txt", 1);
            Path targetDir = createDirectory("target");

            assertThrows(FileOperationException.class, () -> service.copyFile(null, targetDir));
            assertThrows(FileOperationException.class, () -> service.copyFile(source, null));
        }

        @Test
        @DisplayName("Нет прав на запись в каталог назначения: FileOperationException")
        void readOnlyTargetDirectoryThrows() throws Exception {
            Path source = createFile(tempDir, "a.txt", 1);
            Path targetDir = createDirectory("readonly");
            boolean permissionChanged = targetDir.toFile().setWritable(false);
            try {
                // на Windows и под root запрет записи в папку не действует: тест пропускается
                assumeTrue(permissionChanged && !Files.isWritable(targetDir),
                        "Права записи не ограничиваются в этой среде");

                assertThrows(FileOperationException.class, () -> service.copyFile(source, targetDir));
            } finally {
                targetDir.toFile().setWritable(true);
            }
        }
    }
}
