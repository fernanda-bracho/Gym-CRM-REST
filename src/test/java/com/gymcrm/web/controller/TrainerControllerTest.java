package com.gymcrm.web.controller;

import com.gymcrm.TestData;
import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.TrainingType;
import com.gymcrm.service.TrainerService;
import com.gymcrm.web.WebTestSupport;
import com.gymcrm.web.error.GlobalExceptionHandler;
import com.gymcrm.web.mapper.ApiMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TrainerControllerTest {

    private static final String USER = "Ana.Lopez";
    private static final String PASS = WebTestSupport.PASSWORD;
    private static final TrainingType YOGA = new TrainingType(1L, "Yoga");

    @Mock
    private TrainerService trainerService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new TrainerController(trainerService, new ApiMapper()))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private String auth() {
        return WebTestSupport.basic(USER, PASS);
    }

    @Test
    void register_returnsTheGeneratedCredentials() throws Exception {
        ArgumentCaptor<Trainer> captor = ArgumentCaptor.forClass(Trainer.class);
        when(trainerService.create(captor.capture())).thenReturn(TestData.trainer("Ana", "Lopez", YOGA));

        String body = mockMvc.perform(post("/api/trainers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Ana\",\"lastName\":\"Lopez\",\"specializationId\":1}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertEquals(1L, captor.getValue().getSpecialization().getId());
        assertTrue(body.contains("\"username\":\"Ana.Lopez\""));
        assertTrue(body.contains("\"password\":\"abcdefghij\""));
    }

    @Test
    void register_withoutSpecialization_returns400() throws Exception {
        mockMvc.perform(post("/api/trainers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Ana\",\"lastName\":\"Lopez\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(trainerService);
    }

    @Test
    void register_whenTheServiceRejectsTheSpecialization_returns400() throws Exception {
        when(trainerService.create(any(Trainer.class))).thenThrow(new IllegalArgumentException("Unknown specialization"));

        mockMvc.perform(post("/api/trainers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Ana\",\"lastName\":\"Lopez\",\"specializationId\":99}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getProfile_returnsTheProfileWithItsTrainees() throws Exception {
        Trainee juan = TestData.trainee("Juan", "Perez");
        when(trainerService.getByUsername(USER, PASS)).thenReturn(TestData.trainer("Ana", "Lopez", YOGA));
        when(trainerService.getAssignedTrainees(USER, PASS)).thenReturn(List.of(juan));

        String body = mockMvc.perform(get("/api/trainers/" + USER).header(HttpHeaders.AUTHORIZATION, auth()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertTrue(body.contains("\"name\":\"Yoga\""));
        assertTrue(body.contains("\"username\":\"Juan.Perez\""));
    }

    @Test
    void getProfile_withoutAuthorization_returns401() throws Exception {
        mockMvc.perform(get("/api/trainers/" + USER)).andExpect(status().isUnauthorized());

        verifyNoInteractions(trainerService);
    }

    @Test
    void updateProfile_changesTheNamesAndReturnsTheProfile() throws Exception {
        Trainer updated = TestData.trainer("Ana", "Lopez", YOGA);
        updated.getUser().setFirstName("Anita");
        ArgumentCaptor<Trainer> captor = ArgumentCaptor.forClass(Trainer.class);
        when(trainerService.update(eq(USER), eq(PASS), captor.capture())).thenReturn(updated);
        when(trainerService.getAssignedTrainees(USER, PASS)).thenReturn(List.of());

        String body = mockMvc.perform(put("/api/trainers/" + USER).header(HttpHeaders.AUTHORIZATION, auth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Anita\",\"lastName\":\"Lopez\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertEquals("Anita", captor.getValue().getUser().getFirstName());
        assertNull(captor.getValue().getSpecialization());
        assertTrue(body.contains("\"firstName\":\"Anita\""));
    }

    @Test
    void updateProfile_withBlankName_returns400() throws Exception {
        mockMvc.perform(put("/api/trainers/" + USER).header(HttpHeaders.AUTHORIZATION, auth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"\",\"lastName\":\"Lopez\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(trainerService);
    }

    @Test
    void setActive_passesTheRequestedState() throws Exception {
        mockMvc.perform(patch("/api/trainers/" + USER + "/active").header(HttpHeaders.AUTHORIZATION, auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":true}"))
                .andExpect(status().isOk());

        verify(trainerService).setActive(USER, PASS, true);
    }
}