package ru.kursovaya.filemanager.util;

import java.util.Locale;

/**
 * Преобразует размер в байтах в удобочитаемую строку, например {@code 1536 -> "1,5 КБ"}.
 */
public final class SizeFormatter {

    private static final String[] UNITS = {"Б", "КБ", "МБ", "ГБ", "ТБ"};
    private static final double STEP = 1024.0;
    private static final Locale RUSSIAN = new Locale("ru", "RU");

    private SizeFormatter() {
    }

    /**
     * Форматирует размер файла.
     *
     * @param bytes размер в байтах, не может быть отрицательным
     * @return строка вида {@code "512 Б"} или {@code "1,5 КБ"}
     * @throws IllegalArgumentException если размер отрицательный
     */
    public static String format(long bytes) {
        if (bytes < 0) {
            throw new IllegalArgumentException("Размер не может быть отрицательным: " + bytes);
        }
        double value = bytes;
        int unitIndex = 0;
        while (roundsToNextUnit(value) && unitIndex < UNITS.length - 1) {
            value /= STEP;
            unitIndex++;
        }
        return unitIndex == 0
                ? bytes + " " + UNITS[0]
                : String.format(RUSSIAN, "%.1f %s", value, UNITS[unitIndex]);
    }

    private static boolean roundsToNextUnit(double value) {
        return Math.round(value * 10) / 10.0 >= STEP;
    }
}
