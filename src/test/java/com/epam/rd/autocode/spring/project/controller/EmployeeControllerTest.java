package com.epam.rd.autocode.spring.project.controller;

import com.epam.rd.autocode.spring.project.dto.EmployeeDTO;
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

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Тести EmployeeController: перегляд і редагування профілю працівника.
 */
class EmployeeControllerTest {

    private static final String EMAIL = "john@example.com";
    private static final Authentication EMPLOYEE = new UsernamePasswordAuthenticationToken(
            EMAIL, "pw", List.of(new SimpleGrantedAuthority("ROLE_EMPLOYEE")));

    private Fakes.FakeEmployeeService employeeService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        employeeService = new Fakes.FakeEmployeeService();
        employeeService.put(new EmployeeDTO(EMAIL, "hashed-password", "John", "555-1111", LocalDate.of(1990, 1, 1)));

        mockMvc = MockMvcBuilders.standaloneSetup(new EmployeeController(employeeService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setViewResolvers(new InternalResourceViewResolver("/templates/", ".html"))
                .build();
    }

    @Test
    @DisplayName("GET /employee/profile shows the profile without the password hash")
    void profileHidesPasswordHash() throws Exception {
        MvcResult result = mockMvc.perform(get("/employee/profile").principal(EMPLOYEE))
                .andExpect(status().isOk())
                .andExpect(view().name("profile/employee"))
                .andExpect(model().attribute("email", EMAIL))
                .andReturn();

        EmployeeDTO profile = (EmployeeDTO) result.getModelAndView().getModel().get("profile");
        assertEquals("John", profile.getName());
        assertEquals("555-1111", profile.getPhone());
        assertEquals("", profile.getPassword());
    }

    @Test
    @DisplayName("POST /employee/profile updates name, phone and birth date")
    void updateProfileSavesChanges() throws Exception {
        mockMvc.perform(post("/employee/profile").principal(EMPLOYEE)
                        .param("name", "John Smith")
                        .param("phone", "555-2222")
                        .param("birthDate", "1991-02-03"))
                .andExpect(view().name("redirect:/employee/profile?saved"));

        assertEquals(EMAIL, employeeService.updatedEmail);
        assertEquals("John Smith", employeeService.updatedWith.getName());
        assertEquals("555-2222", employeeService.updatedWith.getPhone());
        assertEquals(LocalDate.of(1991, 2, 3), employeeService.updatedWith.getBirthDate());
        assertNull(employeeService.updatedWith.getPassword()); // пароль не змінювали
        assertNull(employeeService.updatedWith.getEmail());    // email змінювати не можна
    }

    @Test
    @DisplayName("POST /employee/profile passes a new password to the service")
    void updateProfileChangesPassword() throws Exception {
        mockMvc.perform(post("/employee/profile").principal(EMPLOYEE)
                        .param("name", "John")
                        .param("password", "newSecret"))
                .andExpect(view().name("redirect:/employee/profile?saved"));

        assertEquals("newSecret", employeeService.updatedWith.getPassword());
    }

    @Test
    @DisplayName("POST /employee/profile with an empty name shows an error and saves nothing")
    void updateProfileWithEmptyNameShowsError() throws Exception {
        mockMvc.perform(post("/employee/profile").principal(EMPLOYEE).param("name", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("profile/employee"))
                .andExpect(model().attributeHasFieldErrors("profile", "name"))
                .andExpect(model().attribute("email", EMAIL));

        assertNull(employeeService.updatedWith);
    }

    @Test
    @DisplayName("POST /employee/profile with a birth date in the future shows an error")
    void updateProfileWithFutureBirthDateShowsError() throws Exception {
        mockMvc.perform(post("/employee/profile").principal(EMPLOYEE)
                        .param("name", "John")
                        .param("birthDate", "2999-01-01"))
                .andExpect(view().name("profile/employee"))
                .andExpect(model().attributeHasFieldErrors("profile", "birthDate"));

        assertNull(employeeService.updatedWith);
    }
}
