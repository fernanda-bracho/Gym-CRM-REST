package com.gymcrm.web.controller;

import com.gymcrm.TestData;
import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.Training;
import com.gymcrm.model.TrainingType;
import com.gymcrm.service.TrainingService;
import com.gymcrm.web.WebTestSupport;
import com.gymcrm.web.error.GlobalExceptionHandler;
import com.gymcrm.web.mapper.ApiMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TrainingControllerTest {

    private static final String TRAINEE = "Juan.Perez";
    private static final String TRAINER = "Ana.Lopez";
    private static final String PASS = WebTestSupport.PASSWORD;
    private static final TrainingType YOGA = new TrainingType(1L, "Yoga");
    private static final String VALID_BODY = "{\"traineeUsername\":\"Juan.Perez\",\"trainerUsername\":\"Ana.Lopez\","
            + "\"trainingName\":\"Yoga basics\",\"trainingDate\":\"2026-12-07\",\"trainingDuration\":60}";

    @Mock
    private TrainingService trainingService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new TrainingController(trainingService, new ApiMapper()))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private Training sampleTraining() {
        return TestData.training(TestData.trainee("Juan", "Perez"), TestData.trainer("Ana", "Lopez", YOGA),
                YOGA, "Yoga basics", LocalDate.of(2026, 12, 7));
    }

    @Test
    void addTraining_passesTheBodyAndTheCallerCredentials() throws Exception {
        mockMvc.perform(post("/api/trainings")
                        .header(HttpHeaders.AUTHORIZATION, WebTestSupport.basic(TRAINEE, PASS))
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isOk());

        verify(trainingService).addTraining(TRAINEE, PASS, TRAINEE, TRAINER, "Yoga basics",
                LocalDate.of(2026, 12, 7), 60);
    }

    @Test
    void addTraining_withoutAuthorization_returns401() throws Exception {
        mockMvc.perform(post("/api/trainings").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(trainingService);
    }

    @Test
    void addTraining_whenTheCallerIsNotAParticipant_returns401() throws Exception {
        when(trainingService.addTraining(anyString(), anyString(), anyString(), anyString(), anyString(),
                any(LocalDate.class), anyInt()))
                .thenThrow(new SecurityException("Invalid credentials or caller is not part of the training"));

        mockMvc.perform(post("/api/trainings")
                        .header(HttpHeaders.AUTHORIZATION, WebTestSupport.basic("Carlos.Bracho", PASS))
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void addTraining_withZeroDuration_returns400() throws Exception {
        String body = VALID_BODY.replace("\"trainingDuration\":60", "\"trainingDuration\":0");

        mockMvc.perform(post("/api/trainings")
                        .header(HttpHeaders.AUTHORIZATION, WebTestSupport.basic(TRAINEE, PASS))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(trainingService);
    }

    @Test
    void addTraining_withoutDate_returns400() throws Exception {
        String body = VALID_BODY.replace("\"trainingDate\":\"2026-12-07\",", "");

        mockMvc.perform(post("/api/trainings")
                        .header(HttpHeaders.AUTHORIZATION, WebTestSupport.basic(TRAINEE, PASS))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(trainingService);
    }

    @Test
    void getTraineeTrainings_passesTheCriteriaAndShowsTheTrainerName() throws Exception {
        when(trainingService.getTraineeTrainings(TRAINEE, PASS, LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 31), "ana", "Yoga")).thenReturn(List.of(sampleTraining()));

        String body = mockMvc.perform(get("/api/trainees/" + TRAINEE + "/trainings")
                        .header(HttpHeaders.AUTHORIZATION, WebTestSupport.basic(TRAINEE, PASS))
                        .param("from", "2026-12-01").param("to", "2026-12-31")
                        .param("trainerName", "ana").param("trainingType", "Yoga"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertTrue(body.contains("\"trainingName\":\"Yoga basics\""));
        assertTrue(body.contains("\"trainerName\":\"Ana Lopez\""));
    }

    @Test
    void getTraineeTrainings_withoutFilters_passesNulls() throws Exception {
        when(trainingService.getTraineeTrainings(TRAINEE, PASS, null, null, null, null))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/trainees/" + TRAINEE + "/trainings")
                        .header(HttpHeaders.AUTHORIZATION, WebTestSupport.basic(TRAINEE, PASS)))
                .andExpect(status().isOk());
    }

    @Test
    void getTraineeTrainings_withAnInvalidDate_returns400() throws Exception {
        mockMvc.perform(get("/api/trainees/" + TRAINEE + "/trainings")
                        .header(HttpHeaders.AUTHORIZATION, WebTestSupport.basic(TRAINEE, PASS))
                        .param("from", "not-a-date"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(trainingService);
    }

    @Test
    void getTraineeTrainings_whenTheRangeIsInverted_returns400() throws Exception {
        when(trainingService.getTraineeTrainings(TRAINEE, PASS, LocalDate.of(2026, 12, 31),
                LocalDate.of(2026, 12, 1), null, null))
                .thenThrow(new IllegalArgumentException("'from' date must not be after 'to' date"));

        mockMvc.perform(get("/api/trainees/" + TRAINEE + "/trainings")
                        .header(HttpHeaders.AUTHORIZATION, WebTestSupport.basic(TRAINEE, PASS))
                        .param("from", "2026-12-31").param("to", "2026-12-01"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getTrainerTrainings_passesTheCriteriaAndShowsTheTraineeName() throws Exception {
        when(trainingService.getTrainerTrainings(TRAINER, PASS, null, null, "juan"))
                .thenReturn(List.of(sampleTraining()));

        String body = mockMvc.perform(get("/api/trainers/" + TRAINER + "/trainings")
                        .header(HttpHeaders.AUTHORIZATION, WebTestSupport.basic(TRAINER, PASS))
                        .param("traineeName", "juan"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertTrue(body.contains("\"traineeName\":\"Juan Perez\""));
    }

    @Test
    void getTrainerTrainings_withAnotherUsersCredentials_returns401() throws Exception {
        mockMvc.perform(get("/api/trainers/" + TRAINER + "/trainings")
                        .header(HttpHeaders.AUTHORIZATION, WebTestSupport.basic(TRAINEE, PASS)))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(trainingService);
    }
}