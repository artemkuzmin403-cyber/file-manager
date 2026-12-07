package ru.kursovaya.filemanager.ui;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.input.MouseEvent;
import javafx.stage.DirectoryChooser;
import javafx.stage.Window;

import ru.kursovaya.filemanager.model.FileInfo;
import ru.kursovaya.filemanager.service.FileOperationException;
import ru.kursovaya.filemanager.service.FileService;
import ru.kursovaya.filemanager.util.SizeFormatter;

/**
 * Контроллер главного окна: показывает содержимое папки, размеры файлов,
 * поиск по имени и копирование выбранного файла в другую папку.
 * Вся файловая логика делегируется {@link FileService}.
 */
public class FileManagerController {

    private static final Logger LOGGER = LogManager.getLogger(FileManagerController.class);

    private final FileService fileService = new FileService();
    private Path currentDirectory;
    private List<FileInfo> loadedFiles = List.of();

    @FXML private TextField currentPathField;
    @FXML private TextField searchField;
    @FXML private TableView<FileInfo> filesTable;
    @FXML private TableColumn<FileInfo, String> nameColumn;
    @FXML private TableColumn<FileInfo, FileInfo> sizeColumn;
    @FXML private TableColumn<FileInfo, String> typeColumn;
    @FXML private Label totalLabel;
    @FXML private Label statusLabel;
    @FXML private Button copyButton;

    /**
     * Настраивает таблицу, поиск и кнопку копирования, затем открывает домашнюю папку пользователя.
     */
    @FXML
    private void initialize() {
        configureColumns();
        bindCopyButton();
        searchField.textProperty().addListener((observable, oldText, newText) -> applyFilter());
        loadDirectory(Path.of(System.getProperty("user.home")));
    }

    /**
     * Обработчик кнопки «Обзор...»: открывает папку, выбранную пользователем.
     */
    @FXML
    private void onBrowse() {
        chooseDirectory("Выберите папку").ifPresent(this::loadDirectory);
    }

    /**
     * Обработчик кнопки «Вверх»: переходит в родительскую папку.
     */
    @FXML
    private void onUp() {
        if (currentDirectory != null && currentDirectory.getParent() != null) {
            loadDirectory(currentDirectory.getParent());
        }
    }

    /**
     * Обработчик щелчка по таблице: двойной щелчок по папке открывает её.
     *
     * @param event событие мыши
     */
    @FXML
    private void onTableClicked(MouseEvent event) {
        FileInfo selected = filesTable.getSelectionModel().getSelectedItem();
        boolean doubleClick = event.getClickCount() == 2;
        if (doubleClick && selected != null && selected.directory()) {
            loadDirectory(selected.path());
        }
    }

    /**
     * Обработчик кнопки «Копировать в...»: копирует выбранный файл в папку, которую выберет пользователь.
     */
    @FXML
    private void onCopy() {
        FileInfo selected = filesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            return;
        }
        chooseDirectory("Выберите папку назначения")
                .ifPresent(target -> copySelectedFile(selected, target));
    }

    /**
     * Копирует файл через {@link FileService} и сообщает пользователю о результате.
     *
     * @param file            копируемый файл
     * @param targetDirectory папка назначения
     */
    private void copySelectedFile(FileInfo file, Path targetDirectory) {
        try {
            Path copy = fileService.copyFile(file.path(), targetDirectory);
            setStatus("Скопировано: " + copy);
            showInfo("Файл скопирован:\n" + copy);
            loadDirectory(currentDirectory);
        } catch (FileOperationException e) {
            LOGGER.warn("Копирование не выполнено: {}", e.getMessage());
            showError(e.getMessage());
        }
    }

    /**
     * Читает содержимое папки и показывает его в таблице; при ошибке показывает сообщение.
     *
     * @param directory открываемая папка
     */
    private void loadDirectory(Path directory) {
        try {
            loadedFiles = fileService.listFiles(directory);
            currentDirectory = directory;
            currentPathField.setText(directory.toString());
            searchField.clear();
            applyFilter();
            setStatus("Открыта папка: " + directory);
        } catch (FileOperationException e) {
            showError(e.getMessage());
        }
    }

    /**
     * Применяет строку поиска к загруженному списку и обновляет таблицу и итоговую строку.
     */
    private void applyFilter() {
        List<FileInfo> shown = fileService.searchByName(loadedFiles, searchField.getText());
        filesTable.setItems(FXCollections.observableArrayList(shown));
        totalLabel.setText(buildTotalText(shown));
    }

    /**
     * Формирует итоговую строку с числом файлов и их суммарным размером.
     *
     * @param shown список элементов, показанных в таблице
     * @return текст для подписи под таблицей
     */
    private String buildTotalText(List<FileInfo> shown) {
        long filesCount = shown.stream().filter(file -> !file.directory()).count();
        String totalSize = SizeFormatter.format(fileService.calculateTotalSize(shown));
        return String.format("Файлов: %d, общий размер: %s", filesCount, totalSize);
    }

    /**
     * Задаёт, какие данные показывает каждый столбец таблицы, и сортировку по размеру.
     */
    private void configureColumns() {
        nameColumn.setCellValueFactory(data -> new ReadOnlyStringWrapper(data.getValue().name()));
        typeColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper(data.getValue().directory() ? "Папка" : "Файл"));
        sizeColumn.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue()));
        sizeColumn.setCellFactory(column -> new SizeCell());
        sizeColumn.setComparator(Comparator.comparingLong(FileInfo::sizeBytes));
    }

    /**
     * Делает кнопку копирования доступной только при выбранном файле (не папке).
     */
    private void bindCopyButton() {
        var selection = filesTable.getSelectionModel();
        copyButton.disableProperty().bind(Bindings.createBooleanBinding(() -> {
            FileInfo selected = selection.getSelectedItem();
            return selected == null || selected.directory();
        }, selection.selectedItemProperty()));
    }

    /**
     * Открывает диалог выбора папки.
     *
     * @param title заголовок диалога
     * @return выбранная папка или пустой {@link Optional}, если пользователь отменил выбор
     */
    private Optional<Path> chooseDirectory(String title) {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle(title);
        if (currentDirectory != null && Files.isDirectory(currentDirectory)) {
            chooser.setInitialDirectory(currentDirectory.toFile());
        }
        Window window = filesTable.getScene().getWindow();
        File selected = chooser.showDialog(window);
        return Optional.ofNullable(selected).map(File::toPath);
    }

    /**
     * Показывает сообщение в строке состояния.
     *
     * @param message текст сообщения
     */
    private void setStatus(String message) {
        statusLabel.setText(message);
    }

    /**
     * Показывает ошибку в строке состояния и в диалоговом окне.
     *
     * @param message текст ошибки
     */
    private void showError(String message) {
        setStatus(message);
        showAlert(Alert.AlertType.ERROR, message);
    }

    /**
     * Показывает информационное окно.
     *
     * @param message текст сообщения
     */
    private void showInfo(String message) {
        showAlert(Alert.AlertType.INFORMATION, message);
    }

    /**
     * Показывает диалоговое окно с одной кнопкой «OK».
     *
     * @param type    тип окна
     * @param message текст сообщения
     */
    private void showAlert(Alert.AlertType type, String message) {
        Alert alert = new Alert(type, message, ButtonType.OK);
        alert.setHeaderText(null);
        alert.showAndWait();
    }

    /** Ячейка столбца «Размер»: файлы показывают размер, каталоги остаются пустыми. */
    private static class SizeCell extends TableCell<FileInfo, FileInfo> {
        /**
         * Показывает размер файла в читаемом виде; для папок и пустых строк текст не выводится.
         *
         * @param item  описание элемента строки таблицы
         * @param empty {@code true}, если строка пустая
         */
        @Override
        protected void updateItem(FileInfo item, boolean empty) {
            super.updateItem(item, empty);
            boolean showSize = !empty && item != null && !item.directory();
            setText(showSize ? SizeFormatter.format(item.sizeBytes()) : null);
        }
    }
}
