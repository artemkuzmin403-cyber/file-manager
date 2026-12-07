package ru.kursovaya.filemanager.model;

import java.nio.file.Path;

/**
 * Неизменяемое описание элемента файловой системы.
 *
 * @param path      полный путь к элементу
 * @param name      имя файла или каталога
 * @param sizeBytes размер в байтах (для каталогов всегда 0)
 * @param directory {@code true}, если элемент является каталогом
 */
public record FileInfo(Path path, String name, long sizeBytes, boolean directory) {
}
