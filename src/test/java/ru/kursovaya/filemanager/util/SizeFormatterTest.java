package ru.kursovaya.filemanager.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Модульные тесты {@link SizeFormatter}.
 */
class SizeFormatterTest {

    @ParameterizedTest(name = "{0} байт -> {1}")
    @DisplayName("Форматирование размеров в разных единицах")
    @CsvSource(delimiter = ';', value = {
            "0;0 Б",
            "1;1 Б",
            "1023;1023 Б",
            "1024;1,0 КБ",
            "1536;1,5 КБ",
            "1000000;976,6 КБ",
            "1048576;1,0 МБ",
            "5368709120;5,0 ГБ",
            "1099511627776;1,0 ТБ"
    })
    void formatsSizes(long bytes, String expected) {
        assertEquals(expected, SizeFormatter.format(bytes));
    }

    @Test
    @DisplayName("Значение чуть меньше МБ округляется до 1,0 МБ, а не до 1024,0 КБ")
    void roundsUpToNextUnit() {
        assertEquals("1,0 МБ", SizeFormatter.format(1_048_575));
    }

    @Test
    @DisplayName("Отрицательный размер: IllegalArgumentException")
    void negativeSizeThrows() {
        assertThrows(IllegalArgumentException.class, () -> SizeFormatter.format(-1));
    }
}
