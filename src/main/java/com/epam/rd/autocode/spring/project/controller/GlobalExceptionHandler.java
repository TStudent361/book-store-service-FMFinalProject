package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.exception.AlreadyExistException;
import com.epam.rd.autocode.spring.project.exception.ClientBlockedException;
import com.epam.rd.autocode.spring.project.exception.NotEnoughBalanceException;
import com.epam.rd.autocode.spring.project.exception.NotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Глобальна обробка помилок для всіх контролерів (вимога "Error handling").
 * Замість "некрасивої" сторінки з трасуванням стека користувач бачить
 * сторінку error.html з кодом і повідомленням.
 */
@Slf4j
@ControllerAdvice
public class GlobalExceptionHandler {

    // Нічого не знайдено -> 404
    @ExceptionHandler(NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleNotFound(NotFoundException ex, Model model) {
        log.warn("Not found: {}", ex.getMessage());
        model.addAttribute("status", 404);
        model.addAttribute("message", ex.getMessage());
        return "error";
    }

    // Запис уже існує -> 409
    @ExceptionHandler(AlreadyExistException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String handleAlreadyExist(AlreadyExistException ex, Model model) {
        log.warn("Already exists: {}", ex.getMessage());
        model.addAttribute("status", 409);
        model.addAttribute("message", ex.getMessage());
        return "error";
    }

    // Порушення цілісності бази (наприклад, видалення книги, що є в замовленнях) -> 409
    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String handleIntegrity(DataIntegrityViolationException ex, Model model) {
        log.warn("Data integrity violation: {}", ex.getMessage());
        model.addAttribute("status", 409);
        model.addAttribute("message", "The operation conflicts with existing data (the record is in use).");
        return "error";
    }

    // Недостатньо коштів на балансі -> 409 (запасний обробник; контролери зазвичай ловлять цей виняток самі)
    @ExceptionHandler(NotEnoughBalanceException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String handleNotEnoughBalance(NotEnoughBalanceException ex, Model model) {
        log.warn("Not enough balance: {}", ex.getMessage());
        model.addAttribute("status", 409);
        model.addAttribute("message", ex.getMessage());
        return "error";
    }

    // Клієнта заблоковано -> 409 (запасний обробник)
    @ExceptionHandler(ClientBlockedException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String handleClientBlocked(ClientBlockedException ex, Model model) {
        log.warn("Client blocked: {}", ex.getMessage());
        model.addAttribute("status", 409);
        model.addAttribute("message", ex.getMessage());
        return "error";
    }
}
