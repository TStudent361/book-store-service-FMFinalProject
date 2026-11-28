package com.epam.rd.autocode.spring.project.service.impl;

import com.epam.rd.autocode.spring.project.dto.BookDTO;
import com.epam.rd.autocode.spring.project.exception.AlreadyExistException;
import com.epam.rd.autocode.spring.project.exception.NotFoundException;
import com.epam.rd.autocode.spring.project.model.Book;
import com.epam.rd.autocode.spring.project.repo.BookRepository;
import com.epam.rd.autocode.spring.project.service.BookService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Бізнес-логіка роботи з книгами.
 *
 * @Service              - Spring створює цей клас сам і дає його контролерам
 * @RequiredArgsConstructor - Lombok створює конструктор для final-полів;
 *                         через нього Spring підставляє репозиторій і ModelMapper
 * @Slf4j                - дає змінну log для логування (вимога "було б добре")
 * @Transactional        - методи виконуються в одній транзакції бази даних
 *                         (readOnly = true для методів, що тільки читають)
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BookServiceImpl implements BookService {

    private final BookRepository bookRepository; // доступ до таблиці BOOKS
    private final ModelMapper modelMapper;       // перетворення Book <-> BookDTO

    @Override
    @Transactional(readOnly = true)
    public List<BookDTO> getAllBooks() {
        // Беремо всі книги, кожну перетворюємо в DTO і збираємо в список
        return bookRepository.findAll().stream()
                .map(book -> modelMapper.map(book, BookDTO.class))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<BookDTO> getBooks(String search, Pageable pageable) {
        // Без пошукового запиту - просто всі книги, але вже по сторінках
        Page<Book> page;
        if (search == null || search.isBlank()) {
            page = bookRepository.findAll(pageable);
        } else {
            String text = search.trim();
            // шукаємо збіг у назві або в авторі
            page = bookRepository.findByNameContainingIgnoreCaseOrAuthorContainingIgnoreCase(text, text, pageable);
        }
        // Page.map перетворює кожну сутність у DTO, зберігаючи дані про сторінки
        return page.map(book -> modelMapper.map(book, BookDTO.class));
    }

    @Override
    @Transactional(readOnly = true)
    public BookDTO getBookByName(String name) {
        return modelMapper.map(findByName(name), BookDTO.class);
    }

    @Override
    @Transactional
    public BookDTO updateBookByName(String name, BookDTO dto) {
        Book book = findByName(name); // якщо немає - NotFoundException

        // Якщо назву змінюють, нова назва не повинна вже існувати
        if (dto.getName() != null && !dto.getName().equals(name)
                && bookRepository.existsByName(dto.getName())) {
            throw new AlreadyExistException("Book already exists: " + dto.getName());
        }

        // Копіюємо поля з DTO в існуючу сутність (null-значення пропускаються)
        modelMapper.map(dto, book);
        log.info("Updating book '{}'", name);
        return modelMapper.map(bookRepository.save(book), BookDTO.class);
    }

    @Override
    @Transactional
    public void deleteBookByName(String name) {
        Book book = findByName(name);
        log.info("Deleting book '{}'", name);
        bookRepository.delete(book);
    }

    @Override
    @Transactional
    public BookDTO addBook(BookDTO dto) {
        // Не дозволяємо дублікати за назвою
        if (bookRepository.existsByName(dto.getName())) {
            throw new AlreadyExistException("Book already exists: " + dto.getName());
        }
        Book book = modelMapper.map(dto, Book.class); // DTO -> сутність
        log.info("Adding book '{}'", dto.getName());
        return modelMapper.map(bookRepository.save(book), BookDTO.class);
    }

    // Допоміжний метод: знайти книгу або кинути NotFoundException
    private Book findByName(String name) {
        return bookRepository.findByName(name)
                .orElseThrow(() -> new NotFoundException("Book not found: " + name));
    }
}
