package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.dto.BookDTO;
import com.epam.rd.autocode.spring.project.model.enums.AgeGroup;
import com.epam.rd.autocode.spring.project.model.enums.Language;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Тести BookController: список (пошук, сортування, пагінація), деталі,
 * створення, редагування й видалення книг, а також обробка помилок.
 */
class BookControllerTest {

    private Fakes.FakeBookService bookService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        bookService = new Fakes.FakeBookService();
        mockMvc = MockMvcBuilders.standaloneSetup(new BookController(bookService))
                // GlobalExceptionHandler перетворює NotFoundException на сторінку 404 тощо
                .setControllerAdvice(new GlobalExceptionHandler())
                .setViewResolvers(new InternalResourceViewResolver("/templates/", ".html"))
                .build();
    }

    // Допоміжний метод: створює книгу з усіма полями (порядок як у конструкторі BookDTO)
    private static BookDTO book(String name, String author) {
        return new BookDTO(name, "Fantasy", AgeGroup.ADULT, new BigDecimal("10.00"),
                LocalDate.of(2020, 1, 1), author, 100, "characteristics", "description", Language.ENGLISH);
    }

    // Допоміжний метод: додає в "базу" 7 книг (при розмірі сторінки 5 це 2 сторінки)
    private void putSevenBooks() {
        for (int i = 1; i <= 7; i++) {
            bookService.put(book("Book " + i, "Author " + i));
        }
    }

    // Допоміжний метод: POST-запит із коректними полями книги.
    // uriVars - значення для змінних у шляху (наприклад, {name} в "/books/{name}/edit")
    private MockHttpServletRequestBuilder validBookRequest(String url, String name, Object... uriVars) {
        return bookRequest(url, name, "12.50", uriVars);
    }

    // Те саме, але з довільною ціною. Ціну задаємо ТУТ, а не додатковим .param("price", ...):
    // MockMvc не замінює параметр, а додає друге значення, і Spring візьме перше.
    private MockHttpServletRequestBuilder bookRequest(String url, String name, String price, Object... uriVars) {
        return post(url, uriVars)
                .param("name", name)
                .param("genre", "Fantasy")
                .param("ageGroup", "ADULT")
                .param("price", price)
                .param("publicationDate", "2020-01-01")
                .param("author", "Some Author")
                .param("pages", "200")
                .param("language", "ENGLISH");
    }

    // ------------------------------------------------------------- список

    @Test
    @DisplayName("GET /books returns the first page with default parameters")
    void listShowsFirstPage() throws Exception {
        putSevenBooks();

        MvcResult result = mockMvc.perform(get("/books"))
                .andExpect(status().isOk())
                .andExpect(view().name("books/list"))
                .andExpect(model().attribute("q", ""))
                .andExpect(model().attribute("sort", "name"))
                .andExpect(model().attribute("dir", "asc"))
                .andExpect(model().attribute("size", 5))
                .andReturn();

        Page<?> page = (Page<?>) result.getModelAndView().getModel().get("booksPage");
        assertEquals(7, page.getTotalElements());
        assertEquals(2, page.getTotalPages());
        assertEquals(5, page.getContent().size());
    }

    @Test
    @DisplayName("GET /books?page=1 returns the second page")
    void listShowsSecondPage() throws Exception {
        putSevenBooks();

        MvcResult result = mockMvc.perform(get("/books").param("page", "1"))
                .andExpect(status().isOk())
                .andReturn();

        Page<?> page = (Page<?>) result.getModelAndView().getModel().get("booksPage");
        assertEquals(1, page.getNumber());
        assertEquals(2, page.getContent().size()); // 7 книг: 5 + 2
    }

    @Test
    @DisplayName("GET /books?q=... passes the search text to the service")
    void listSearchesByText() throws Exception {
        putSevenBooks();

        MvcResult result = mockMvc.perform(get("/books").param("q", "  author 3 "))
                .andExpect(status().isOk())
                .andExpect(model().attribute("q", "author 3")) // пробіли по краях обрізано
                .andReturn();

        assertEquals("author 3", bookService.lastSearch);
        Page<?> page = (Page<?>) result.getModelAndView().getModel().get("booksPage");
        assertEquals(1, page.getTotalElements());
    }

    @Test
    @DisplayName("GET /books with an allowed sort field sorts by it")
    void listSortsByAllowedField() throws Exception {
        putSevenBooks();

        mockMvc.perform(get("/books").param("sort", "price").param("dir", "desc").param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("sort", "price"))
                .andExpect(model().attribute("dir", "desc"))
                .andExpect(model().attribute("size", 10));

        Pageable requested = bookService.requestedPages.get(0);
        Sort.Order order = requested.getSort().getOrderFor("price");
        assertNotNull(order);
        assertEquals(Sort.Direction.DESC, order.getDirection());
        assertEquals(10, requested.getPageSize());
    }

    @Test
    @DisplayName("GET /books replaces an unknown sort field and page size with safe defaults")
    void listFallsBackToSafeDefaults() throws Exception {
        putSevenBooks();

        mockMvc.perform(get("/books").param("sort", "hack").param("size", "999").param("page", "-3"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("sort", "name"))
                .andExpect(model().attribute("size", 5));

        Pageable requested = bookService.requestedPages.get(0);
        assertNotNull(requested.getSort().getOrderFor("name"));
        assertNull(requested.getSort().getOrderFor("hack"));
        assertEquals(0, requested.getPageNumber()); // від'ємний номер сторінки -> 0
    }

    @Test
    @DisplayName("GET /books with a page number beyond the end shows the last page")
    void listClampsPageNumberToLastPage() throws Exception {
        putSevenBooks();

        MvcResult result = mockMvc.perform(get("/books").param("page", "99"))
                .andExpect(status().isOk())
                .andReturn();

        // Було два запити: на сторінку 99 (порожню) і повторний - на останню (індекс 1)
        assertEquals(2, bookService.requestedPages.size());
        assertEquals(1, bookService.requestedPages.get(1).getPageNumber());
        Page<?> page = (Page<?>) result.getModelAndView().getModel().get("booksPage");
        assertEquals(2, page.getContent().size());
    }

    @Test
    @DisplayName("GET /books with a search that finds nothing returns an empty page")
    void listWithNoResults() throws Exception {
        putSevenBooks();

        MvcResult result = mockMvc.perform(get("/books").param("q", "nothing-like-this"))
                .andExpect(status().isOk())
                .andReturn();

        Page<?> page = (Page<?>) result.getModelAndView().getModel().get("booksPage");
        assertEquals(0, page.getTotalElements());
        assertTrue(page.getContent().isEmpty());
    }

    // ------------------------------------------------------------- деталі

    @Test
    @DisplayName("GET /books/{name} shows the book details")
    void detailsShowsBook() throws Exception {
        bookService.put(book("Book 1", "Author 1"));

        mockMvc.perform(get("/books/{name}", "Book 1"))
                .andExpect(status().isOk())
                .andExpect(view().name("books/details"))
                .andExpect(model().attributeExists("book"));
    }

    @Test
    @DisplayName("GET /books/{name} for an unknown book returns 404 and the error page")
    void detailsOfUnknownBookReturns404() throws Exception {
        mockMvc.perform(get("/books/{name}", "Missing"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error"))
                .andExpect(model().attribute("status", 404));
    }

    // ------------------------------------------------------------ створення

    @Test
    @DisplayName("GET /books/new shows an empty form in 'new' mode")
    void newFormIsShown() throws Exception {
        mockMvc.perform(get("/books/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("books/form"))
                .andExpect(model().attribute("isNew", true))
                .andExpect(model().attributeExists("book", "ageGroups", "languages"));
    }

    @Test
    @DisplayName("POST /books/new with valid data saves the book and redirects to the list")
    void createSavesBook() throws Exception {
        mockMvc.perform(validBookRequest("/books/new", "Brand New"))
                .andExpect(view().name("redirect:/books"));

        assertNotNull(bookService.added);
        assertEquals("Brand New", bookService.added.getName());
        assertEquals(0, new BigDecimal("12.50").compareTo(bookService.added.getPrice()));
        assertEquals(AgeGroup.ADULT, bookService.added.getAgeGroup());
        assertEquals(LocalDate.of(2020, 1, 1), bookService.added.getPublicationDate());
    }

    @Test
    @DisplayName("POST /books/new with empty data shows validation errors and saves nothing")
    void createWithInvalidDataShowsErrors() throws Exception {
        mockMvc.perform(post("/books/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("books/form"))
                .andExpect(model().attributeHasFieldErrors("book",
                        "name", "genre", "ageGroup", "price", "author", "pages", "language"));

        assertNull(bookService.added);
    }

    @Test
    @DisplayName("POST /books/new with a negative price shows an error on the price field")
    void createWithNegativePrice() throws Exception {
        mockMvc.perform(bookRequest("/books/new", "Cheap", "-1"))
                .andExpect(view().name("books/form"))
                .andExpect(model().attributeHasFieldErrors("book", "price"));

        assertNull(bookService.added);
    }

    @Test
    @DisplayName("POST /books/new with an existing title shows an error on the name field")
    void createDuplicateShowsError() throws Exception {
        bookService.put(book("Dup", "Someone"));

        mockMvc.perform(validBookRequest("/books/new", "Dup"))
                .andExpect(status().isOk())
                .andExpect(view().name("books/form"))
                .andExpect(model().attributeHasFieldErrors("book", "name"));

        assertNull(bookService.added);
    }

    // --------------------------------------------------------- редагування

    @Test
    @DisplayName("GET /books/{name}/edit shows the form filled with the book data")
    void editFormIsShown() throws Exception {
        bookService.put(book("Book 1", "Author 1"));

        mockMvc.perform(get("/books/{name}/edit", "Book 1"))
                .andExpect(status().isOk())
                .andExpect(view().name("books/form"))
                .andExpect(model().attribute("isNew", false))
                .andExpect(model().attribute("originalName", "Book 1"))
                .andExpect(model().attributeExists("book"));
    }

    @Test
    @DisplayName("POST /books/{name}/edit with valid data updates the book")
    void updateSavesChanges() throws Exception {
        bookService.put(book("Book 1", "Author 1"));

        mockMvc.perform(validBookRequest("/books/{name}/edit", "Renamed", "Book 1"))
                .andExpect(view().name("redirect:/books"));

        assertEquals("Book 1", bookService.updatedName);       // шукали за старою назвою
        assertEquals("Renamed", bookService.updatedWith.getName()); // нова назва прийшла з форми
    }

    @Test
    @DisplayName("POST /books/{name}/edit with invalid data shows errors and keeps the edit mode")
    void updateWithInvalidDataShowsErrors() throws Exception {
        bookService.put(book("Book 1", "Author 1"));

        // Поле name надсилаємо ПОРОЖНІМ (як у формі з очищеним полем). Якщо параметра взагалі
        // немає, Spring підставив би name зі шляху ("Book 1") і помилки на цьому полі не було б.
        mockMvc.perform(post("/books/{name}/edit", "Book 1").param("name", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("books/form"))
                .andExpect(model().attribute("isNew", false))
                .andExpect(model().attribute("originalName", "Book 1"))
                .andExpect(model().attributeHasFieldErrors("book", "name", "price"));

        assertNull(bookService.updatedWith);
    }

    @Test
    @DisplayName("POST /books/{name}/edit with a title of another book shows an error")
    void updateToExistingTitleShowsError() throws Exception {
        // Fake-сервіс сам не перевіряє дублікати при оновленні, тому імітуємо помилку власноруч
        Fakes.FakeBookService strict = new Fakes.FakeBookService() {
            @Override
            public BookDTO updateBookByName(String name, BookDTO book) {
                throw new com.epam.rd.autocode.spring.project.exception.AlreadyExistException("exists");
            }
        };
        strict.put(book("Book 1", "Author 1"));
        MockMvc strictMvc = MockMvcBuilders.standaloneSetup(new BookController(strict))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setViewResolvers(new InternalResourceViewResolver("/templates/", ".html"))
                .build();

        strictMvc.perform(validBookRequest("/books/{name}/edit", "Book 2", "Book 1"))
                .andExpect(status().isOk())
                .andExpect(view().name("books/form"))
                .andExpect(model().attributeHasFieldErrors("book", "name"));
    }

    @Test
    @DisplayName("POST /books/{name}/edit for an unknown book returns 404")
    void updateUnknownBookReturns404() throws Exception {
        mockMvc.perform(validBookRequest("/books/{name}/edit", "Whatever", "Missing"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error"));
    }

    // ------------------------------------------------------------ видалення

    @Test
    @DisplayName("POST /books/{name}/delete removes the book and redirects to the list")
    void deleteRemovesBook() throws Exception {
        bookService.put(book("Book 1", "Author 1"));

        mockMvc.perform(post("/books/{name}/delete", "Book 1"))
                .andExpect(view().name("redirect:/books"));

        assertEquals("Book 1", bookService.deletedName);
        assertTrue(bookService.books.isEmpty());
    }

    @Test
    @DisplayName("POST /books/{name}/delete for an unknown book returns 404")
    void deleteUnknownBookReturns404() throws Exception {
        mockMvc.perform(post("/books/{name}/delete", "Missing"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error"));
    }
}
