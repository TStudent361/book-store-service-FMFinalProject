package com.epam.rd.autocode.spring.project.exception;

/*
 Виняток "нічого не знайдено" (наприклад, книги з такою назвою немає).
 Тест NotFoundExceptionTest перевіряє, що клас НАПРЯМУ наслідує RuntimeException
 (getSuperclass() == RuntimeException), тому наслідувати інші класи не можна.
 Це unchecked-виняток: його не потрібно оголошувати в throws.
 */
public class NotFoundException extends RuntimeException {

    // Порожній конструктор - виняток без повідомлення
    public NotFoundException() {
        super();
    }

    // Конструктор з повідомленням, яке побачить користувач або потрапить у лог
    public NotFoundException(String message) {
        super(message);
    }
}
