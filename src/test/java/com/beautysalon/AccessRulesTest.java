package com.beautysalon;

import com.beautysalon.config.SecurityConfig;
import com.beautysalon.controller.SalaryController;
import com.beautysalon.entity.Salary;
import com.beautysalon.repository.MasterRepository;
import com.beautysalon.repository.SalaryRepository;
import com.beautysalon.repository.StaffRepository;
import com.beautysalon.repository.UserRepository;
import com.beautysalon.service.SalaryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = SalaryController.class)
@Import(SecurityConfig.class)
class AccessRulesTest {

    @Autowired WebApplicationContext context;

    @MockitoBean UserRepository userRepository;
    @MockitoBean SalaryRepository salaryRepository;
    @MockitoBean MasterRepository masterRepository;
    @MockitoBean StaffRepository staffRepository;
    @MockitoBean SalaryService salaryService;

    MockMvc mvc;

    // собираем MockMvc вручную и явно подключаем фильтр Spring Security
    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(SecurityMockMvcConfigurers.springSecurity())
                .build();
    }

    @Test
    void anonymousUserIsSentToLogin() throws Exception {
        mvc.perform(get("/salaries"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCannotPaySalary() throws Exception {
        mvc.perform(post("/salaries/1/pay").with(csrf()))
                .andExpect(redirectedUrl("/clients"));
        verify(salaryRepository, never()).save(any());
    }

    @Test
    @WithMockUser(roles = "DIRECTOR")
    void directorCanPaySalary() throws Exception {
        Salary s = new Salary();
        when(salaryRepository.findById(1L)).thenReturn(Optional.of(s));

        mvc.perform(post("/salaries/1/pay").with(csrf()))
                .andExpect(redirectedUrl("/salaries"));
        verify(salaryRepository).save(s);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminIsSentAwayFromReports() throws Exception {
        mvc.perform(get("/reports"))
                .andExpect(redirectedUrl("/clients"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminIsSentAwayFromUsers() throws Exception {
        mvc.perform(get("/users"))
                .andExpect(redirectedUrl("/clients"));
    }
}