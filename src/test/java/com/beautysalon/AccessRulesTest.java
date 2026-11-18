package com.beautysalon;

import com.beautysalon.config.SecurityConfig;
import com.beautysalon.controller.SalaryController;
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

import static org.mockito.ArgumentMatchers.anyLong;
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
                .andExpect(redirectedUrl("/"));
        verify(salaryService, never()).pay(anyLong());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCannotDeleteSalary() throws Exception {
        mvc.perform(post("/salaries/1/delete").with(csrf()))
                .andExpect(redirectedUrl("/"));
        verify(salaryService, never()).deleteUnpaid(anyLong());
    }

    @Test
    @WithMockUser(roles = "DIRECTOR")
    void directorCanPaySalary() throws Exception {
        mvc.perform(post("/salaries/1/pay").with(csrf()))
                .andExpect(redirectedUrl("/salaries"));
        verify(salaryService).pay(1L);
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminIsSentAwayFromDirectorPages() throws Exception {
        mvc.perform(get("/reports")).andExpect(redirectedUrl("/"));
        mvc.perform(get("/users")).andExpect(redirectedUrl("/"));
        mvc.perform(get("/tables/clients")).andExpect(redirectedUrl("/"));
        mvc.perform(get("/expenses")).andExpect(redirectedUrl("/"));
        mvc.perform(get("/staff")).andExpect(redirectedUrl("/"));
    }

    @Test
    @WithMockUser(roles = "DIRECTOR")
    void directorIsSentAwayFromAdminCrudPages() throws Exception {
        mvc.perform(get("/clients")).andExpect(redirectedUrl("/"));
        mvc.perform(get("/appointments")).andExpect(redirectedUrl("/"));
        mvc.perform(get("/services")).andExpect(redirectedUrl("/"));
        mvc.perform(get("/masters")).andExpect(redirectedUrl("/"));
    }
}