package com.epam.rd.autocode.spring.project.repo;

import com.epam.rd.autocode.spring.project.model.Book;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Репозиторій для роботи з таблицею BOOKS.
 *
 * JpaRepository<Book, Long> дає готові методи без жодного коду:
 * findAll(), save(), delete(), findById() тощо (Long - тип id).
 *
 * Методи нижче Spring Data JPA реалізує САМ за назвою методу:
 * "findByName" -> "знайти книгу, де name = ?".
 */
@Repository
public interface BookRepository extends JpaRepository<Book, Long> {

    // Знайти книгу за назвою. Optional - бо книги може не бути.
    Optional<Book> findByName(String name);

    // Чи існує книга з такою назвою (використовуємо для перевірки дублікатів)
    boolean existsByName(String name);

    /**
     * Пошук за частиною назви АБО автора без урахування регістру.
     * Containing = "містить" (LIKE %текст%), IgnoreCase = без різниці великі/малі літери.
     * Pageable задає сторінку, її розмір і сортування, тому результат - Page (частина списку).
     */
    Page<Book> findByNameContainingIgnoreCaseOrAuthorContainingIgnoreCase(
            String name, String author, Pageable pageable);
}
