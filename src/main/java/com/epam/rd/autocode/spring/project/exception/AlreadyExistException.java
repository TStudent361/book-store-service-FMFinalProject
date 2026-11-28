package com.epam.rd.autocode.spring.project.exception;

/*
 Виняток "такий запис уже існує" (наприклад, книга з такою назвою
 або користувач з таким email уже є в базі).
 Як і NotFoundException, напряму наслідує RuntimeException - цього вимагає тест.
 */
public class AlreadyExistException extends RuntimeException {

    public AlreadyExistException() {
        super();
    }

    public AlreadyExistException(String message) {
        super(message);
    }
}
