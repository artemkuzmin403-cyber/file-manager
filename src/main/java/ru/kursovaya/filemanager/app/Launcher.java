package ru.kursovaya.filemanager.app;

import javafx.application.Application;

/**
 * Точка входа приложения. Отдельный класс, не наследующий {@link Application},
 * нужен для запуска собранного jar-файла командой {@code java -jar}.
 */
public final class Launcher {

    private Launcher() {
    }

    /**
     * Запускает JavaFX-приложение.
     *
     * @param args аргументы командной строки
     */
    public static void main(String[] args) {
        Application.launch(FileManagerApp.class, args);
    }
}
