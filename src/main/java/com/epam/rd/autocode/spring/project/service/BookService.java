package com.epam.rd.autocode.spring.project.service;

import com.epam.rd.autocode.spring.project.dto.BookDTO;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

/**
 * Інтерфейс сервісу книг. Сигнатури методів взято із заготовки завдання,
 * змінювати їх не можна. Реалізація - у BookServiceImpl.
 */
public interface BookService {

    // Усі книги магазину
    List<BookDTO> getAllBooks();

    // Книги з пошуком, сортуванням і пагінацією: search - частина назви або автора
    // (порожній рядок = усі книги), pageable - номер сторінки, розмір і сортування
    Page<BookDTO> getBooks(String search, Pageable pageable);

    // Книга за назвою (NotFoundException, якщо немає)
    BookDTO getBookByName(String name);

    // Оновити книгу за назвою
    BookDTO updateBookByName(String name, BookDTO book);

    // Видалити книгу за назвою
    void deleteBookByName(String name);

    // Додати нову книгу (AlreadyExistException, якщо така назва вже є)
    BookDTO addBook(BookDTO book);
}
