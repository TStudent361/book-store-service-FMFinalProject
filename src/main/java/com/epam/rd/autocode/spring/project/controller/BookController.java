package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.dto.BookDTO;
import com.epam.rd.autocode.spring.project.exception.AlreadyExistException;
import com.epam.rd.autocode.spring.project.model.enums.AgeGroup;
import com.epam.rd.autocode.spring.project.model.enums.Language;
import com.epam.rd.autocode.spring.project.service.BookService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Set;

/**
 * Сторінки книг.
 *  Для будь-якого користувача: список і деталі.
 *  Тільки для працівника (правила в SecurityConfig): додати, редагувати, видалити.
 */
@Controller
@RequestMapping("/books")
@RequiredArgsConstructor
public class BookController {

    private final BookService bookService;

    // Поля, за якими дозволено сортувати. Список ЗАКРИТИЙ навмисно: якщо приймати
    // будь-яку назву з URL, на неіснуючому полі застосунок впаде з помилкою.
    private static final Set<String> SORT_FIELDS =
            Set.of("name", "author", "genre", "price", "publicationDate");

    // Дозволені розміри сторінки (скільки книг показувати за раз)
    private static final List<Integer> PAGE_SIZES = List.of(5, 10, 20);

    /**
     * GET /books - список книг з пошуком, сортуванням і пагінацією.
     * Приклад: /books?q=magic&sort=price&dir=desc&size=10&page=1
     *
     * @param q    пошуковий текст (у назві або авторі), необов'язковий
     * @param page номер сторінки, починається з 0
     * @param size скільки книг на сторінці
     * @param sort поле сортування (name, author, genre, price, publicationDate)
     * @param dir  напрям: asc (за зростанням) або desc (за спаданням)
     */
    @GetMapping
    public String list(@RequestParam(required = false) String q,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "5") int size,
                       @RequestParam(defaultValue = "name") String sort,
                       @RequestParam(defaultValue = "asc") String dir,
                       Model model) {
        // 1. Перевіряємо й "очищуємо" параметри: некоректні замінюємо на безпечні значення
        String search = q == null ? "" : q.trim();
        String sortField = SORT_FIELDS.contains(sort) ? sort : "name";
        Sort.Direction direction = "desc".equalsIgnoreCase(dir) ? Sort.Direction.DESC : Sort.Direction.ASC;
        int pageSize = PAGE_SIZES.contains(size) ? size : 5;
        int pageIndex = Math.max(0, page);

        // 2. Сортування: головне поле (без різниці регістру) + id, щоб порядок був стабільним
        Sort sorting = Sort.by(new Sort.Order(direction, sortField).ignoreCase())
                .and(Sort.by(Sort.Direction.ASC, "id"));

        Page<BookDTO> result = bookService.getBooks(search, PageRequest.of(pageIndex, pageSize, sorting));

        // 3. Якщо попросили сторінку, якої немає (наприклад, після пошуку), показуємо останню
        if (result.getTotalPages() > 0 && pageIndex >= result.getTotalPages()) {
            result = bookService.getBooks(search,
                    PageRequest.of(result.getTotalPages() - 1, pageSize, sorting));
        }

        // 4. Передаємо шаблону дані і поточні параметри (щоб форма й посилання їх пам'ятали)
        model.addAttribute("booksPage", result);
        model.addAttribute("books", result.getContent());
        model.addAttribute("q", search);
        model.addAttribute("sort", sortField);
        model.addAttribute("dir", direction == Sort.Direction.DESC ? "desc" : "asc");
        model.addAttribute("size", pageSize);
        model.addAttribute("sizes", PAGE_SIZES);
        return "books/list";
    }

    // GET /books/{name} - деталі однієї книги
    @GetMapping("/{name}")
    public String details(@PathVariable String name, Model model) {
        model.addAttribute("book", bookService.getBookByName(name)); // NotFoundException -> 404
        return "books/details";
    }

    // GET /books/new - порожня форма для нової книги
    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("book", new BookDTO());
        fillFormData(model, true, null);
        return "books/form";
    }

    // POST /books/new - збереження нової книги
    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("book") BookDTO book, BindingResult result, Model model) {
        if (result.hasErrors()) {
            fillFormData(model, true, null);
            return "books/form";
        }
        try {
            bookService.addBook(book);
        } catch (AlreadyExistException e) {
            result.rejectValue("name", "books.exists", "A book with this title already exists");
            fillFormData(model, true, null);
            return "books/form";
        }
        return "redirect:/books";
    }

    // GET /books/{name}/edit - форма редагування, заповнена поточними даними
    @GetMapping("/{name}/edit")
    public String editForm(@PathVariable String name, Model model) {
        model.addAttribute("book", bookService.getBookByName(name));
        fillFormData(model, false, name);
        return "books/form";
    }

    // POST /books/{name}/edit - збереження змін
    @PostMapping("/{name}/edit")
    public String update(@PathVariable String name,
                         @Valid @ModelAttribute("book") BookDTO book,
                         BindingResult result, Model model) {
        if (result.hasErrors()) {
            fillFormData(model, false, name);
            return "books/form";
        }
        try {
            bookService.updateBookByName(name, book);
        } catch (AlreadyExistException e) {
            result.rejectValue("name", "books.exists", "A book with this title already exists");
            fillFormData(model, false, name);
            return "books/form";
        }
        return "redirect:/books";
    }

    // POST /books/{name}/delete - видалення книги
    @PostMapping("/{name}/delete")
    public String delete(@PathVariable String name) {
        bookService.deleteBookByName(name);
        return "redirect:/books";
    }

    // Дані, потрібні шаблону форми: режим (нова/редагування) і списки для <select>
    private void fillFormData(Model model, boolean isNew, String originalName) {
        model.addAttribute("isNew", isNew);
        model.addAttribute("originalName", originalName);
        model.addAttribute("ageGroups", AgeGroup.values());
        model.addAttribute("languages", Language.values());
    }
}
