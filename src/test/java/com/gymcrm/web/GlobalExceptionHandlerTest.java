package com.gymcrm.web.error;

import com.gymcrm.exception.EntityNotFoundException;
import com.gymcrm.exception.ProfileConflictException;
import com.gymcrm.service.AccountService;
import com.gymcrm.web.controller.AuthController;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class GlobalExceptionHandlerTest {

    @Mock
    private AccountService accountService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(accountService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private String loginFailingWith(RuntimeException exception, int expectedStatus) throws Exception {
        doThrow(exception).when(accountService).login("u", "p");
        return mockMvc.perform(get("/api/login").param("username", "u").param("password", "p"))
                .andExpect(status().is(expectedStatus))
                .andReturn().getResponse().getContentAsString();
    }

    @Test
    void entityNotFound_isMappedTo404() throws Exception {
        String body = loginFailingWith(new EntityNotFoundException("nothing here"), 404);

        assertTrue(body.contains("\"status\":404"));
        assertTrue(body.contains("nothing here"));
    }

    @Test
    void profileConflict_isMappedTo409() throws Exception {
        String body = loginFailingWith(new ProfileConflictException("conflict"), 409);

        assertTrue(body.contains("\"status\":409"));
    }

    @Test
    void securityException_isMappedTo401WithAChallenge() throws Exception {
        doThrow(new SecurityException("nope")).when(accountService).login("u", "p");

        mockMvc.perform(get("/api/login").param("username", "u").param("password", "p"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("WWW-Authenticate", "Basic realm=\"gym-crm\""));
    }

    @Test
    void illegalArgument_isMappedTo400() throws Exception {
        String body = loginFailingWith(new IllegalArgumentException("bad input"), 400);

        assertTrue(body.contains("bad input"));
    }

    @Test
    void unexpectedError_isMappedTo500WithoutRevealingDetails() throws Exception {
        String body = loginFailingWith(new IllegalStateException("boom"), 500);

        assertTrue(body.contains("Unexpected error"));
        assertFalse(body.contains("boom"));
    }

    @Test
    void validationErrors_listEachInvalidField() throws Exception {
        String body = mockMvc.perform(put("/api/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"\",\"oldPassword\":\"x\"}"))
                .andExpect(status().isBadRequest())
                .andReturn().getResponse().getContentAsString();

        assertTrue(body.contains("Validation failed"));
        assertTrue(body.contains("username: "));
        assertTrue(body.contains("newPassword: "));
    }

    @Test
    void malformedJson_isMappedTo400() throws Exception {
        String body = mockMvc.perform(put("/api/login").contentType(MediaType.APPLICATION_JSON).content("{bad"))
                .andExpect(status().isBadRequest())
                .andReturn().getResponse().getContentAsString();

        assertTrue(body.contains("\"status\":400"));
    }

    @Test
    void missingRequestParameter_isMappedTo400() throws Exception {
        mockMvc.perform(get("/api/login").param("username", "u")).andExpect(status().isBadRequest());
    }

    @Test
    void unsupportedMethod_isMappedTo405() throws Exception {
        String body = mockMvc.perform(post("/api/login"))
                .andExpect(status().isMethodNotAllowed())
                .andReturn().getResponse().getContentAsString();

        assertTrue(body.contains("\"status\":405"));
    }
}