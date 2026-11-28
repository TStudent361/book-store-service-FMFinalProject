package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.dto.ClientDTO;
import com.epam.rd.autocode.spring.project.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.view.InternalResourceViewResolver;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Тести ClientController: список клієнтів і блокування (для працівника),
 * профіль, поповнення балансу та видалення акаунта (для клієнта).
 *
 * "Користувача, що увійшов" імітуємо через .principal(...): контролер отримує
 * його як параметр Principal, так само як у справжньому застосунку.
 */
class ClientControllerTest {

    private static final String EMAIL = "client@example.com";
    // Клієнт, що увійшов у систему
    private static final Authentication CLIENT = new UsernamePasswordAuthenticationToken(
            EMAIL, "pw", List.of(new SimpleGrantedAuthority("ROLE_CLIENT")));

    private Fakes.FakeClientService clientService;
    private Fakes.FakeBlockedClientService blockedService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        clientService = new Fakes.FakeClientService();
        // У "базі" є один клієнт із хешем пароля і балансом 20.00
        clientService.put(new ClientDTO(EMAIL, "hashed-password", "Client Name", new BigDecimal("20.00")));
        blockedService = new Fakes.FakeBlockedClientService();
        JwtService jwtService = new JwtService("test-secret-key-test-secret-key-1234", 60);

        mockMvc = MockMvcBuilders
                .standaloneSetup(new ClientController(clientService, blockedService, jwtService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setViewResolvers(new InternalResourceViewResolver("/templates/", ".html"))
                .build();
    }

    // ----------------------------------------------- для працівника

    @Test
    @DisplayName("GET /clients shows clients together with the set of blocked emails")
    void listShowsClientsAndBlocked() throws Exception {
        blockedService.block(EMAIL);

        MvcResult result = mockMvc.perform(get("/clients"))
                .andExpect(status().isOk())
                .andExpect(view().name("clients/list"))
                .andExpect(model().attributeExists("clients", "blocked"))
                .andReturn();

        Set<?> blocked = (Set<?>) result.getModelAndView().getModel().get("blocked");
        assertTrue(blocked.contains(EMAIL));
        List<?> clients = (List<?>) result.getModelAndView().getModel().get("clients");
        assertEquals(1, clients.size());
    }

    @Test
    @DisplayName("POST /clients/block blocks the client and redirects to the list")
    void blockBlocksClient() throws Exception {
        mockMvc.perform(post("/clients/block").param("email", EMAIL))
                .andExpect(view().name("redirect:/clients"));

        assertTrue(blockedService.isBlocked(EMAIL));
    }

    @Test
    @DisplayName("POST /clients/unblock unblocks the client and redirects to the list")
    void unblockUnblocksClient() throws Exception {
        blockedService.block(EMAIL);

        mockMvc.perform(post("/clients/unblock").param("email", EMAIL))
                .andExpect(view().name("redirect:/clients"));

        assertTrue(!blockedService.isBlocked(EMAIL));
    }

    // ----------------------------------------------- профіль клієнта

    @Test
    @DisplayName("GET /client/profile shows the profile without the password hash")
    void profileHidesPasswordHash() throws Exception {
        MvcResult result = mockMvc.perform(get("/client/profile").principal(CLIENT))
                .andExpect(status().isOk())
                .andExpect(view().name("profile/client"))
                .andExpect(model().attribute("email", EMAIL))
                .andReturn();

        ClientDTO profile = (ClientDTO) result.getModelAndView().getModel().get("profile");
        assertEquals("Client Name", profile.getName());
        assertEquals("", profile.getPassword()); // хеш пароля у форму не потрапляє
    }

    @Test
    @DisplayName("POST /client/profile updates only the name when the password is empty")
    void updateProfileKeepsPasswordWhenEmpty() throws Exception {
        mockMvc.perform(post("/client/profile").principal(CLIENT)
                        .param("name", "New Name")
                        .param("password", ""))
                .andExpect(view().name("redirect:/client/profile?saved"));

        assertEquals(EMAIL, clientService.updatedEmail);
        assertEquals("New Name", clientService.updatedWith.getName());
        assertNull(clientService.updatedWith.getPassword()); // null = "пароль не змінювати"
        assertNull(clientService.updatedWith.getEmail());    // email змінювати не можна
        assertNull(clientService.updatedWith.getBalance());  // баланс змінювати не можна
    }

    @Test
    @DisplayName("POST /client/profile passes a new password to the service")
    void updateProfileChangesPassword() throws Exception {
        mockMvc.perform(post("/client/profile").principal(CLIENT)
                        .param("name", "New Name")
                        .param("password", "newSecret"))
                .andExpect(view().name("redirect:/client/profile?saved"));

        assertEquals("newSecret", clientService.updatedWith.getPassword());
    }

    @Test
    @DisplayName("POST /client/profile cannot change the balance or email")
    void updateProfileIgnoresBalanceAndEmail() throws Exception {
        mockMvc.perform(post("/client/profile").principal(CLIENT)
                        .param("name", "New Name")
                        .param("balance", "1000000")
                        .param("email", "hacker@example.com"))
                .andExpect(view().name("redirect:/client/profile?saved"));

        assertNull(clientService.updatedWith.getBalance());
        assertNull(clientService.updatedWith.getEmail());
    }

    @Test
    @DisplayName("POST /client/profile with an empty name shows an error and saves nothing")
    void updateProfileWithEmptyNameShowsError() throws Exception {
        mockMvc.perform(post("/client/profile").principal(CLIENT).param("name", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("profile/client"))
                .andExpect(model().attributeHasFieldErrors("profile", "name"))
                .andExpect(model().attribute("email", EMAIL));

        assertNull(clientService.updatedWith);
    }

    // ----------------------------------------------- поповнення балансу

    @Test
    @DisplayName("POST /client/topup with a valid amount tops up the balance")
    void topUpWithValidAmount() throws Exception {
        mockMvc.perform(post("/client/topup").principal(CLIENT).param("amount", "50.25"))
                .andExpect(view().name("redirect:/client/profile?toppedUp"));

        assertEquals(EMAIL, clientService.toppedUpEmail);
        assertEquals(0, new BigDecimal("50.25").compareTo(clientService.toppedUpAmount));
    }

    @Test
    @DisplayName("POST /client/topup rejects zero, negative, too large and missing amounts")
    void topUpWithInvalidAmountIsRejected() throws Exception {
        for (String amount : new String[]{"0", "-5", "100001"}) {
            mockMvc.perform(post("/client/topup").principal(CLIENT).param("amount", amount))
                    .andExpect(view().name("redirect:/client/profile?topupError"));
        }
        // параметр взагалі не передано
        mockMvc.perform(post("/client/topup").principal(CLIENT))
                .andExpect(view().name("redirect:/client/profile?topupError"));

        assertNull(clientService.toppedUpAmount); // жодного разу сервіс не викликано
    }

    @Test
    @DisplayName("POST /client/topup accepts the maximum allowed amount")
    void topUpAcceptsMaximumAmount() throws Exception {
        mockMvc.perform(post("/client/topup").principal(CLIENT).param("amount", "100000"))
                .andExpect(view().name("redirect:/client/profile?toppedUp"));

        assertNotNull(clientService.toppedUpAmount);
    }

    // ----------------------------------------------- видалення акаунта

    @Test
    @DisplayName("POST /client/delete deletes the account and clears the JWT cookie")
    void deleteAccountClearsJwtCookie() throws Exception {
        mockMvc.perform(post("/client/delete").principal(CLIENT))
                .andExpect(view().name("redirect:/?deleted"))
                .andExpect(cookie().exists("JWT"))
                .andExpect(cookie().maxAge("JWT", 0)); // Max-Age=0 = браузер видаляє cookie

        assertEquals(EMAIL, clientService.deletedEmail);
        assertTrue(clientService.clients.isEmpty());
    }
}
