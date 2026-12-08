package com.gymcrm.web.controller;

import com.gymcrm.model.TrainingType;
import com.gymcrm.service.AccountService;
import com.gymcrm.service.TrainingTypeService;
import com.gymcrm.web.WebTestSupport;
import com.gymcrm.web.error.GlobalExceptionHandler;
import com.gymcrm.web.mapper.ApiMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TrainingTypeControllerTest {

    @Mock
    private TrainingTypeService trainingTypeService;
    @Mock
    private AccountService accountService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new TrainingTypeController(trainingTypeService, accountService, new ApiMapper()))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void getAll_returnsIdAndNameOfEachType() throws Exception {
        when(trainingTypeService.findAll()).thenReturn(List.of(new TrainingType(1L, "Yoga")));

        String body = mockMvc.perform(get("/api/training-types")
                        .header(HttpHeaders.AUTHORIZATION, WebTestSupport.basic("Juan.Perez", "abcdefghij")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertEquals("[{\"id\":1,\"name\":\"Yoga\"}]", body);
        verify(accountService).login("Juan.Perez", "abcdefghij");
    }

    @Test
    void getAll_withBadCredentials_returns401AndNeverReadsTheTypes() throws Exception {
        doThrow(new SecurityException("Invalid username or password"))
                .when(accountService).login("Juan.Perez", "bad");

        mockMvc.perform(get("/api/training-types")
                        .header(HttpHeaders.AUTHORIZATION, WebTestSupport.basic("Juan.Perez", "bad")))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(trainingTypeService);
    }

    @Test
    void getAll_withoutAuthorization_returns401() throws Exception {
        mockMvc.perform(get("/api/training-types")).andExpect(status().isUnauthorized());

        verifyNoInteractions(accountService, trainingTypeService);
    }
}