package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.cart.Cart;
import com.epam.rd.autocode.spring.project.cart.CartLineView;
import com.epam.rd.autocode.spring.project.dto.BookDTO;
import com.epam.rd.autocode.spring.project.dto.ClientDTO;
import com.epam.rd.autocode.spring.project.exception.AlreadyExistException;
import com.epam.rd.autocode.spring.project.exception.ClientBlockedException;
import com.epam.rd.autocode.spring.project.exception.NotEnoughBalanceException;
import com.epam.rd.autocode.spring.project.exception.NotFoundException;
import com.epam.rd.autocode.spring.project.model.enums.AgeGroup;
import com.epam.rd.autocode.spring.project.model.enums.Language;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Тести OrderController: кошик (він зберігається в cookie), оформлення,
 * скасування й підтвердження замовлень.
 *
 * Кошик у cookie тестуємо "по ланцюжку": відповідь на один запит містить cookie CART,
 * яку ми передаємо в наступному запиті - так само робить браузер.
 */
class OrderControllerTest {

    private static final String EMAIL = "client@example.com";
    private static final Authentication CLIENT = auth(EMAIL, "ROLE_CLIENT");
    private static final Authentication EMPLOYEE = auth("john@example.com", "ROLE_EMPLOYEE");

    private Fakes.FakeOrderService orderService;
    private Fakes.FakeOrderConfirmationService confirmationService;
    private Fakes.FakeBookService bookService;
    private Fakes.FakeClientService clientService;
    private Fakes.FakeBlockedClientService blockedService;
    private MockMvc mockMvc;

    private static Authentication auth(String name, String role) {
        return new UsernamePasswordAuthenticationToken(name, "pw", List.of(new SimpleGrantedAuthority(role)));
    }

    private static BookDTO book(String name, String price) {
        return new BookDTO(name, "Fantasy", AgeGroup.ADULT, new BigDecimal(price),
                LocalDate.of(2020, 1, 1), "Author", 100, "ch", "desc", Language.ENGLISH);
    }

    @BeforeEach
    void setUp() {
        orderService = new Fakes.FakeOrderService();
        confirmationService = new Fakes.FakeOrderConfirmationService();
        bookService = new Fakes.FakeBookService();
        clientService = new Fakes.FakeClientService();
        blockedService = new Fakes.FakeBlockedClientService();

        bookService.put(book("Book 1", "10.00"));
        bookService.put(book("Book 2", "5.50"));
        clientService.put(new ClientDTO(EMAIL, "hash", "Client", new BigDecimal("100.00")));
        clientService.put(new ClientDTO("other@example.com", "hash", "Other", BigDecimal.ZERO));

        mockMvc = MockMvcBuilders
                .standaloneSetup(new OrderController(orderService, confirmationService, bookService,
                        clientService, blockedService, new Cart()))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setViewResolvers(new InternalResourceViewResolver("/templates/", ".html"))
                .build();
    }

    // ------------------------------------------------ допоміжні методи

    // Додає книгу в кошик і повертає cookie CART з відповіді (existing - cookie з попереднього кроку)
    private Cookie addToCart(String bookName, int quantity, Cookie existing, Authentication who) throws Exception {
        MockHttpServletRequestBuilder request = post("/cart/add").principal(who)
                .param("bookName", bookName)
                .param("quantity", String.valueOf(quantity));
        if (existing != null) {
            request.cookie(existing);
        }
        return mockMvc.perform(request).andReturn().getResponse().getCookie("CART");
    }

    // Рядки кошика, які контролер передав у шаблон
    @SuppressWarnings("unchecked")
    private List<CartLineView> cartLines(MvcResult result) {
        return (List<CartLineView>) result.getModelAndView().getModel().get("lines");
    }

    // ------------------------------------------------ кошик

    @Test
    @DisplayName("GET /cart without a cart cookie shows an empty cart and the client balance")
    void emptyCartIsShown() throws Exception {
        MvcResult result = mockMvc.perform(get("/cart").principal(CLIENT))
                .andExpect(status().isOk())
                .andExpect(view().name("cart"))
                .andReturn();

        Map<String, Object> model = result.getModelAndView().getModel();
        assertEquals(0, cartLines(result).size());
        assertEquals(0, BigDecimal.ZERO.compareTo((BigDecimal) model.get("total")));
        assertEquals(0, new BigDecimal("100.00").compareTo((BigDecimal) model.get("balance")));
    }

    @Test
    @DisplayName("POST /cart/add puts a book into the cart cookie")
    void addToCartSetsCookie() throws Exception {
        mockMvc.perform(post("/cart/add").principal(CLIENT).param("bookName", "Book 1").param("quantity", "2"))
                .andExpect(view().name("redirect:/books?added"))
                .andExpect(cookie().exists("CART"));
    }

    @Test
    @DisplayName("GET /cart shows the added books, subtotals and the total")
    void cartShowsAddedBooksAndTotal() throws Exception {
        Cookie cart = addToCart("Book 1", 2, null, CLIENT);          // 2 x 10.00 = 20.00
        cart = addToCart("Book 2", 1, cart, CLIENT);                 // 1 x  5.50 =  5.50

        MvcResult result = mockMvc.perform(get("/cart").principal(CLIENT).cookie(cart))
                .andExpect(status().isOk())
                .andReturn();

        assertEquals(2, cartLines(result).size());
        BigDecimal total = (BigDecimal) result.getModelAndView().getModel().get("total");
        assertEquals(0, new BigDecimal("25.50").compareTo(total));
    }

    @Test
    @DisplayName("Adding the same book twice sums the quantities")
    void addingSameBookSumsQuantity() throws Exception {
        Cookie cart = addToCart("Book 1", 2, null, CLIENT);
        cart = addToCart("Book 1", 3, cart, CLIENT);

        MvcResult result = mockMvc.perform(get("/cart").principal(CLIENT).cookie(cart)).andReturn();

        assertEquals(1, cartLines(result).size());
        assertEquals(5, cartLines(result).get(0).getQuantity());
    }

    @Test
    @DisplayName("Quantity is limited to the range 1..1000")
    void quantityIsClamped() throws Exception {
        Cookie tooMany = addToCart("Book 1", 5000, null, CLIENT);
        Cookie tooFew = addToCart("Book 2", -4, null, CLIENT);

        MvcResult many = mockMvc.perform(get("/cart").principal(CLIENT).cookie(tooMany)).andReturn();
        MvcResult few = mockMvc.perform(get("/cart").principal(CLIENT).cookie(tooFew)).andReturn();

        assertEquals(Cart.MAX_QUANTITY, cartLines(many).get(0).getQuantity());
        assertEquals(1, cartLines(few).get(0).getQuantity());
    }

    @Test
    @DisplayName("POST /cart/add for an unknown book returns 404 and sets no cookie")
    void addUnknownBookReturns404() throws Exception {
        mockMvc.perform(post("/cart/add").principal(CLIENT).param("bookName", "Missing"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error"))
                .andExpect(cookie().doesNotExist("CART"));
    }

    @Test
    @DisplayName("A cart cookie of another user is not shown (the cart is empty)")
    void cartOfAnotherUserIsNotShown() throws Exception {
        Cookie cart = addToCart("Book 1", 2, null, CLIENT);

        MvcResult result = mockMvc.perform(get("/cart")
                        .principal(auth("other@example.com", "ROLE_CLIENT")).cookie(cart))
                .andExpect(status().isOk())
                .andReturn();

        assertEquals(0, cartLines(result).size());
    }

    @Test
    @DisplayName("A broken cart cookie is ignored (the cart is empty)")
    void brokenCartCookieIsIgnored() throws Exception {
        MvcResult result = mockMvc.perform(get("/cart").principal(CLIENT)
                        .cookie(new Cookie("CART", "!!!not-base64!!!")))
                .andExpect(status().isOk())
                .andReturn();

        assertEquals(0, cartLines(result).size());
    }

    @Test
    @DisplayName("The cart is limited to " + Cart.MAX_DISTINCT_ITEMS + " different books")
    void cartSizeIsLimited() throws Exception {
        Cookie cart = null;
        for (int i = 1; i <= Cart.MAX_DISTINCT_ITEMS; i++) {
            bookService.put(book("Extra " + i, "1.00"));
            cart = addToCart("Extra " + i, 1, cart, CLIENT);
        }
        bookService.put(book("One More", "1.00"));

        mockMvc.perform(post("/cart/add").principal(CLIENT).cookie(cart)
                        .param("bookName", "One More").param("quantity", "1"))
                .andExpect(view().name("redirect:/books?cartFull"));
    }

    @Test
    @DisplayName("POST /cart/remove removes a book from the cart")
    void removeTakesBookOutOfCart() throws Exception {
        Cookie cart = addToCart("Book 1", 1, null, CLIENT);
        cart = addToCart("Book 2", 1, cart, CLIENT);

        Cookie updated = mockMvc.perform(post("/cart/remove").principal(CLIENT).cookie(cart)
                        .param("bookName", "Book 1"))
                .andExpect(view().name("redirect:/cart"))
                .andReturn().getResponse().getCookie("CART");

        MvcResult result = mockMvc.perform(get("/cart").principal(CLIENT).cookie(updated)).andReturn();
        assertEquals(1, cartLines(result).size());
        assertEquals("Book 2", cartLines(result).get(0).getBook().getName());
    }

    @Test
    @DisplayName("Removing the last book deletes the cart cookie")
    void removingLastBookDeletesCookie() throws Exception {
        Cookie cart = addToCart("Book 1", 1, null, CLIENT);

        mockMvc.perform(post("/cart/remove").principal(CLIENT).cookie(cart).param("bookName", "Book 1"))
                .andExpect(view().name("redirect:/cart"))
                .andExpect(cookie().maxAge("CART", 0));
    }

    // ------------------------------------------------ оформлення замовлення

    @Test
    @DisplayName("POST /cart/checkout creates the order for the logged-in client and clears the cart")
    void checkoutCreatesOrderAndClearsCart() throws Exception {
        Cookie cart = addToCart("Book 1", 2, null, CLIENT);

        mockMvc.perform(post("/cart/checkout").principal(CLIENT).cookie(cart))
                .andExpect(view().name("redirect:/orders?ordered"))
                .andExpect(cookie().maxAge("CART", 0));

        assertNotNull(orderService.added);
        assertEquals(EMAIL, orderService.added.getClientEmail()); // email береться з автентифікації
        assertNull(orderService.added.getEmployeeEmail());         // працівника ще немає
        assertEquals(1, orderService.added.getBookItems().size());
        assertEquals("Book 1", orderService.added.getBookItems().get(0).getBookName());
        assertEquals(2, orderService.added.getBookItems().get(0).getQuantity());
    }

    @Test
    @DisplayName("POST /cart/checkout with an empty cart does nothing")
    void checkoutWithEmptyCart() throws Exception {
        mockMvc.perform(post("/cart/checkout").principal(CLIENT))
                .andExpect(view().name("redirect:/cart"));

        assertNull(orderService.added);
    }

    @Test
    @DisplayName("POST /cart/checkout with not enough money keeps the cart")
    void checkoutWithInsufficientBalance() throws Exception {
        Cookie cart = addToCart("Book 1", 2, null, CLIENT);
        orderService.addOrderFailure = new NotEnoughBalanceException("not enough");

        mockMvc.perform(post("/cart/checkout").principal(CLIENT).cookie(cart))
                .andExpect(view().name("redirect:/cart?insufficient"))
                .andExpect(cookie().doesNotExist("CART")); // cookie кошика не чіпали
    }

    @Test
    @DisplayName("POST /cart/checkout by a blocked client is rejected")
    void checkoutByBlockedClient() throws Exception {
        Cookie cart = addToCart("Book 1", 1, null, CLIENT);
        orderService.addOrderFailure = new ClientBlockedException("blocked");

        mockMvc.perform(post("/cart/checkout").principal(CLIENT).cookie(cart))
                .andExpect(view().name("redirect:/cart?blocked"))
                .andExpect(cookie().doesNotExist("CART"));
    }

    // ------------------------------------------------ перегляд замовлень

    @Test
    @DisplayName("GET /orders shows the orders of the client")
    void clientSeesOwnOrders() throws Exception {
        mockMvc.perform(get("/orders").principal(CLIENT))
                .andExpect(status().isOk())
                .andExpect(view().name("orders/list"))
                .andExpect(model().attributeExists("orders"));
    }

    @Test
    @DisplayName("GET /orders redirects an employee to the order management page")
    void employeeIsRedirectedToManagePage() throws Exception {
        mockMvc.perform(get("/orders").principal(EMPLOYEE))
                .andExpect(view().name("redirect:/orders/manage"));
    }

    // ------------------------------------------------ скасування (клієнт)

    @Test
    @DisplayName("POST /orders/{id}/cancel cancels the order of the logged-in client")
    void cancelOrder() throws Exception {
        mockMvc.perform(post("/orders/{id}/cancel", 7).principal(CLIENT))
                .andExpect(view().name("redirect:/orders?cancelled"));

        assertEquals(7L, confirmationService.cancelledId);
        assertEquals(EMAIL, confirmationService.cancelledBy);
    }

    @Test
    @DisplayName("POST /orders/{id}/cancel for a confirmed order shows a message")
    void cancelConfirmedOrder() throws Exception {
        confirmationService.failure = new AlreadyExistException("already confirmed");

        mockMvc.perform(post("/orders/{id}/cancel", 7).principal(CLIENT))
                .andExpect(view().name("redirect:/orders?notCancellable"));
    }

    @Test
    @DisplayName("POST /orders/{id}/cancel for a missing order returns 404")
    void cancelMissingOrder() throws Exception {
        confirmationService.failure = new NotFoundException("Order not found: 7");

        mockMvc.perform(post("/orders/{id}/cancel", 7).principal(CLIENT))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error"));
    }

    // ------------------------------------------------ керування (працівник)

    @Test
    @DisplayName("GET /orders/manage shows pending orders, confirmed orders and blocked clients")
    void managePageShowsOrders() throws Exception {
        blockedService.block("bad@example.com");

        mockMvc.perform(get("/orders/manage").principal(EMPLOYEE))
                .andExpect(status().isOk())
                .andExpect(view().name("orders/manage"))
                .andExpect(model().attributeExists("pending", "confirmed", "blocked"));
    }

    @Test
    @DisplayName("POST /orders/{id}/confirm confirms the order on behalf of the employee")
    void confirmOrder() throws Exception {
        mockMvc.perform(post("/orders/{id}/confirm", 5).principal(EMPLOYEE))
                .andExpect(view().name("redirect:/orders/manage?confirmed"));

        assertEquals(5L, confirmationService.confirmedId);
        assertEquals("john@example.com", confirmationService.confirmedBy);
    }

    @Test
    @DisplayName("POST /orders/{id}/confirm when the client has not enough money shows a message")
    void confirmWithInsufficientBalance() throws Exception {
        confirmationService.failure = new NotEnoughBalanceException("not enough");

        mockMvc.perform(post("/orders/{id}/confirm", 5).principal(EMPLOYEE))
                .andExpect(view().name("redirect:/orders/manage?insufficient"));
    }

    @Test
    @DisplayName("POST /orders/{id}/confirm for a blocked client shows a message")
    void confirmForBlockedClient() throws Exception {
        confirmationService.failure = new ClientBlockedException("blocked");

        mockMvc.perform(post("/orders/{id}/confirm", 5).principal(EMPLOYEE))
                .andExpect(view().name("redirect:/orders/manage?blocked"));
    }

    @Test
    @DisplayName("POST /orders/{id}/confirm for an already confirmed order returns 409")
    void confirmAlreadyConfirmedOrder() throws Exception {
        confirmationService.failure = new AlreadyExistException("already confirmed");

        // це виняток не ловить контролер - його перетворює на сторінку помилки GlobalExceptionHandler
        mockMvc.perform(post("/orders/{id}/confirm", 5).principal(EMPLOYEE))
                .andExpect(status().isConflict())
                .andExpect(view().name("error"))
                .andExpect(model().attribute("status", 409));
    }

    @Test
    @DisplayName("POST /orders/{id}/confirm for a missing order returns 404")
    void confirmMissingOrder() throws Exception {
        confirmationService.failure = new NotFoundException("Order not found: 5");

        mockMvc.perform(post("/orders/{id}/confirm", 5).principal(EMPLOYEE))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error"));
    }
}
