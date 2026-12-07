package ru.kursovaya.filemanager.app;

import java.io.IOException;
import java.util.Objects;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * JavaFX-приложение «Файловый менеджер»: загружает главное окно из FXML.
 */
public class FileManagerApp extends Application {

    private static final Logger LOGGER = LogManager.getLogger(FileManagerApp.class);
    private static final String VIEW_PATH = "/view/main.fxml";
    private static final String WINDOW_TITLE = "Файловый менеджер";
    private static final double WINDOW_WIDTH = 900;
    private static final double WINDOW_HEIGHT = 600;

    /**
     * Загружает главное окно из FXML и показывает его.
     *
     * @param stage главное окно JavaFX
     * @throws IOException если файл FXML не удалось загрузить
     */
    @Override
    public void start(Stage stage) throws IOException {
        LOGGER.info("Запуск приложения");
        Parent root = FXMLLoader.load(Objects.requireNonNull(getClass().getResource(VIEW_PATH)));
        stage.setTitle(WINDOW_TITLE);
        stage.setScene(new Scene(root, WINDOW_WIDTH, WINDOW_HEIGHT));
        stage.show();
    }
}
