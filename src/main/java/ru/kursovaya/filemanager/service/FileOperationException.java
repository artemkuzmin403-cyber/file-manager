package ru.kursovaya.filemanager.service;

/**
 * Ошибка файловой операции с понятным пользователю сообщением.
 * Оборачивает низкоуровневые {@link java.io.IOException}.
 */
public class FileOperationException extends Exception {

    /**
     * @param message сообщение, которое можно показать пользователю
     */
    public FileOperationException(String message) {
        super(message);
    }

    /**
     * @param message сообщение, которое можно показать пользователю
     * @param cause   исходная причина ошибки
     */
    public FileOperationException(String message, Throwable cause) {
        super(message, cause);
    }
}
