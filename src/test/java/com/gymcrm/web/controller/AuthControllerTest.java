package com.gymcrm.web.controller;

import com.gymcrm.service.AccountService;
import com.gymcrm.web.error.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AccountService accountService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(accountService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void login_withValidCredentials_returnsOk() throws Exception {
        mockMvc.perform(get("/api/login").param("username", "Juan.Perez").param("password", "abcdefghij"))
                .andExpect(status().isOk());

        verify(accountService).login("Juan.Perez", "abcdefghij");
    }

    @Test
    void login_withBadCredentials_returns401() throws Exception {
        doThrow(new SecurityException("Invalid username or password"))
                .when(accountService).login("Juan.Perez", "bad");

        mockMvc.perform(get("/api/login").param("username", "Juan.Perez").param("password", "bad"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void changePassword_delegatesToTheService() throws Exception {
        mockMvc.perform(put("/api/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"Juan.Perez\",\"oldPassword\":\"old\",\"newPassword\":\"new\"}"))
                .andExpect(status().isOk());

        verify(accountService).changePassword("Juan.Perez", "old", "new");
    }

    @Test
    void changePassword_withAMissingField_returns400() throws Exception {
        mockMvc.perform(put("/api/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"Juan.Perez\",\"oldPassword\":\"old\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(accountService);
    }
}