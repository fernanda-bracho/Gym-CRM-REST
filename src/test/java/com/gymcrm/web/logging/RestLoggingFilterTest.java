package com.gymcrm.web.logging;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.gymcrm.service.AccountService;
import com.gymcrm.web.controller.AuthController;
import com.gymcrm.web.error.GlobalExceptionHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class RestLoggingFilterTest {

    @Mock
    private AccountService accountService;

    private MockMvc mockMvc;
    private Logger filterLogger;
    private ListAppender<ILoggingEvent> appender;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(accountService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .addFilters(new RestLoggingFilter())
                .build();
        filterLogger = (Logger) LoggerFactory.getLogger(RestLoggingFilter.class);
        appender = new ListAppender<>();
        appender.start();
        filterLogger.addAppender(appender);
    }

    @AfterEach
    void tearDown() {
        filterLogger.detachAppender(appender);
    }

    @Test
    void successfulCall_isLoggedAtInfoWithTheQueryPasswordMasked() throws Exception {
        mockMvc.perform(get("/api/login?username=Juan.Perez&password=secret99"))
                .andExpect(status().isOk());

        assertEquals(1, appender.list.size());
        ILoggingEvent event = appender.list.get(0);
        assertEquals(Level.INFO, event.getLevel());
        assertTrue(event.getFormattedMessage().contains("GET /api/login?username=Juan.Perez&password=***"));
        assertTrue(event.getFormattedMessage().contains("status=200"));
        assertFalse(event.getFormattedMessage().contains("secret99"));
    }

    @Test
    void everyCall_getsATransactionIdHeaderAndTheMdcIsCleaned() throws Exception {
        String transactionId = mockMvc.perform(get("/api/login").param("username", "u").param("password", "p"))
                .andExpect(header().exists(RestLoggingFilter.TRANSACTION_ID_HEADER))
                .andReturn().getResponse().getHeader(RestLoggingFilter.TRANSACTION_ID_HEADER);

        assertNotNull(transactionId);
        assertFalse(transactionId.isBlank());
        assertNull(MDC.get(RestLoggingFilter.TRANSACTION_ID_KEY));
    }

    @Test
    void clientError_isLoggedAtWarnWithTheErrorMessage() throws Exception {
        doThrow(new SecurityException("Invalid username or password")).when(accountService).login("u", "bad");

        mockMvc.perform(get("/api/login").param("username", "u").param("password", "bad"))
                .andExpect(status().isUnauthorized());

        ILoggingEvent event = appender.list.get(0);
        assertEquals(Level.WARN, event.getLevel());
        assertTrue(event.getFormattedMessage().contains("status=401"));
        assertTrue(event.getFormattedMessage().contains("Invalid username or password"));
    }

    @Test
    void serverError_isLoggedAtError() throws Exception {
        doThrow(new IllegalStateException("boom")).when(accountService).login("u", "p");

        mockMvc.perform(get("/api/login").param("username", "u").param("password", "p"))
                .andExpect(status().isInternalServerError());

        ILoggingEvent event = appender.list.get(0);
        assertEquals(Level.ERROR, event.getLevel());
        assertTrue(event.getFormattedMessage().contains("status=500"));
    }

    @Test
    void requestBody_isLoggedWithPasswordsMasked() throws Exception {
        mockMvc.perform(put("/api/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"u\",\"oldPassword\":\"old123\",\"newPassword\":\"new456\"}"))
                .andExpect(status().isOk());

        String message = appender.list.get(0).getFormattedMessage();
        assertTrue(message.contains("\"oldPassword\":\"***\""));
        assertTrue(message.contains("\"newPassword\":\"***\""));
        assertFalse(message.contains("old123"));
        assertFalse(message.contains("new456"));
    }

    @Test
    void longBodies_areTruncated() throws Exception {
        String longName = "a".repeat(3000);

        mockMvc.perform(put("/api/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + longName + "\",\"oldPassword\":\"o\",\"newPassword\":\"n\"}"));

        assertTrue(appender.list.get(0).getFormattedMessage().contains("...(truncated)"));
    }
}