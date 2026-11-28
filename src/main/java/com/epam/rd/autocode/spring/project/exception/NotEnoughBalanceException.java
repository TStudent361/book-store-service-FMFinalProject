package com.epam.rd.autocode.spring.project.exception;

/**
 * Виняток "недостатньо коштів на балансі клієнта".
 * Кидається при оформленні та при підтвердженні замовлення,
 * якщо сума замовлення більша за баланс клієнта.
 */
public class NotEnoughBalanceException extends RuntimeException {

    public NotEnoughBalanceException() {
        super();
    }

    public NotEnoughBalanceException(String message) {
        super(message);
    }
}
