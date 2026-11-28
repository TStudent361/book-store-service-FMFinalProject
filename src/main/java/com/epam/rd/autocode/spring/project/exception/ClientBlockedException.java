package com.epam.rd.autocode.spring.project.exception;

/**
 * Виняток "клієнта заблоковано".
 * Кидається, коли заблокований клієнт намагається оформити замовлення
 * або працівник намагається підтвердити замовлення заблокованого клієнта.
 */
public class ClientBlockedException extends RuntimeException {

    public ClientBlockedException() {
        super();
    }

    public ClientBlockedException(String message) {
        super(message);
    }
}
