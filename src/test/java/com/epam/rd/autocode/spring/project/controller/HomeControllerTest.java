package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.dto.ClientDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Тести HomeController: головна, вхід, реєстрація.
 *
 * Використовується "standalone" MockMvc: піднімається лише один контролер
 * (без бази даних і без Spring Security), а HTTP-запити імітуються.
 * Перевіряємо: статус відповіді, назву шаблону (view), дані в моделі
 * та те, що контролер викликав сервіс.
 */
class HomeControllerTest {

    private Fakes.FakeClientService clientService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        clientService = new Fakes.FakeClientService();
        mockMvc = MockMvcBuilders.standaloneSetup(new HomeController(clientService))
                // Власний ViewResolver: без нього MockMvc скаржиться на "циклічний шлях",
                // коли назва шаблону збігається з URL (наприклад, /login -> "login")
                .setViewResolvers(new InternalResourceViewResolver("/templates/", ".html"))
                .build();
    }

    @Test
    @DisplayName("GET / shows the home page")
    void indexShowsHomePage() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"));
    }

    @Test
    @DisplayName("GET /login shows the login page")
    void loginShowsLoginPage() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"));
    }

    @Test
    @DisplayName("GET /register shows the form with zero balance")
    void registerFormHasZeroBalance() throws Exception {
        MvcResult result = mockMvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeExists("clientForm"))
                .andReturn();

        ClientDTO form = (ClientDTO) result.getModelAndView().getModel().get("clientForm");
        assertEquals(0, form.getBalance().compareTo(BigDecimal.ZERO));
    }

    @Test
    @DisplayName("POST /register with valid data creates the client and redirects to login")
    void registerCreatesClient() throws Exception {
        mockMvc.perform(post("/register")
                        .param("name", "Ann")
                        .param("email", "ann@example.com")
                        .param("password", "secret1"))
                .andExpect(view().name("redirect:/login?registered"));

        assertNotNull(clientService.added);
        assertEquals("ann@example.com", clientService.added.getEmail());
        assertEquals("Ann", clientService.added.getName());
    }

    @Test
    @DisplayName("POST /register ignores a balance sent by the user")
    void registerIgnoresSubmittedBalance() throws Exception {
        // Користувач намагається "намалювати" собі гроші - контролер має це проігнорувати
        mockMvc.perform(post("/register")
                        .param("name", "Ann")
                        .param("email", "ann@example.com")
                        .param("password", "secret1")
                        .param("balance", "999999"))
                .andExpect(view().name("redirect:/login?registered"));

        assertEquals(0, clientService.added.getBalance().compareTo(BigDecimal.ZERO));
    }

    @Test
    @DisplayName("POST /register with empty fields shows validation errors and saves nothing")
    void registerWithInvalidDataShowsErrors() throws Exception {
        mockMvc.perform(post("/register"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrors("clientForm", "name", "email", "password"));

        assertNull(clientService.added);
    }

    @Test
    @DisplayName("POST /register with a wrong email format shows an error on the email field")
    void registerWithWrongEmailFormat() throws Exception {
        mockMvc.perform(post("/register")
                        .param("name", "Ann")
                        .param("email", "not-an-email")
                        .param("password", "secret1"))
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrors("clientForm", "email"));

        assertNull(clientService.added);
    }

    @Test
    @DisplayName("POST /register with an already used email shows an error on the email field")
    void registerWithExistingEmail() throws Exception {
        clientService.put(new ClientDTO("ann@example.com", "hash", "Old Ann", BigDecimal.TEN));

        mockMvc.perform(post("/register")
                        .param("name", "Ann")
                        .param("email", "ann@example.com")
                        .param("password", "secret1"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrors("clientForm", "email"));

        assertNull(clientService.added);
    }
}
