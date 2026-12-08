package com.gymcrm.web.controller;

import com.gymcrm.TestData;
import com.gymcrm.exception.EntityNotFoundException;
import com.gymcrm.exception.ProfileConflictException;
import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.TrainingType;
import com.gymcrm.service.TraineeService;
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

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class TraineeControllerTest {

    private static final String USER = "Juan.Perez";
    private static final String PASS = WebTestSupport.PASSWORD;
    private static final TrainingType YOGA = new TrainingType(1L, "Yoga");

    @Mock
    private TraineeService traineeService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new TraineeController(traineeService, new ApiMapper()))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private String auth() {
        return WebTestSupport.basic(USER, PASS);
    }

    @Test
    void register_returnsTheGeneratedCredentials() throws Exception {
        when(traineeService.create(any(Trainee.class))).thenReturn(TestData.trainee("Juan", "Perez"));

        String body = mockMvc.perform(post("/api/trainees").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Juan\",\"lastName\":\"Perez\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertTrue(body.contains("\"username\":\"Juan.Perez\""));
        assertTrue(body.contains("\"password\":\"abcdefghij\""));
    }

    @Test
    void register_withBlankName_returns400WithDetails() throws Exception {
        String body = mockMvc.perform(post("/api/trainees").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\" \",\"lastName\":\"Perez\"}"))
                .andExpect(status().isBadRequest())
                .andReturn().getResponse().getContentAsString();

        assertTrue(body.contains("firstName: "));
        verifyNoInteractions(traineeService);
    }

    @Test
    void register_withAFutureBirthDate_returns400() throws Exception {
        mockMvc.perform(post("/api/trainees").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Juan\",\"lastName\":\"Perez\",\"dateOfBirth\":\"2999-01-01\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(traineeService);
    }

    @Test
    void register_withMalformedJson_returns400() throws Exception {
        mockMvc.perform(post("/api/trainees").contentType(MediaType.APPLICATION_JSON).content("{bad"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void register_whenATrainerHasTheSameName_returns409() throws Exception {
        when(traineeService.create(any(Trainee.class))).thenThrow(new ProfileConflictException("same name"));

        String body = mockMvc.perform(post("/api/trainees").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Juan\",\"lastName\":\"Perez\"}"))
                .andExpect(status().isConflict())
                .andReturn().getResponse().getContentAsString();

        assertTrue(body.contains("same name"));
    }

    @Test
    void getProfile_returnsTheProfileWithItsTrainers() throws Exception {
        Trainee trainee = TestData.trainee("Juan", "Perez");
        trainee.getTrainers().add(TestData.trainer("Ana", "Lopez", YOGA));
        when(traineeService.getByUsername(USER, PASS)).thenReturn(trainee);

        String body = mockMvc.perform(get("/api/trainees/" + USER).header(HttpHeaders.AUTHORIZATION, auth()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertTrue(body.contains("\"active\":true"));
        assertTrue(body.contains("\"username\":\"Ana.Lopez\""));
        assertTrue(body.contains("\"name\":\"Yoga\""));
    }

    @Test
    void getProfile_withoutAuthorization_returns401AndAChallenge() throws Exception {
        mockMvc.perform(get("/api/trainees/" + USER))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(HttpHeaders.WWW_AUTHENTICATE));

        verifyNoInteractions(traineeService);
    }

    @Test
    void getProfile_withAnotherUsersCredentials_returns401() throws Exception {
        mockMvc.perform(get("/api/trainees/" + USER)
                        .header(HttpHeaders.AUTHORIZATION, WebTestSupport.basic("Other.User", PASS)))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(traineeService);
    }

    @Test
    void getProfile_whenTheServiceRejectsThePassword_returns401() throws Exception {
        when(traineeService.getByUsername(USER, PASS)).thenThrow(new SecurityException("Invalid username or password"));

        mockMvc.perform(get("/api/trainees/" + USER).header(HttpHeaders.AUTHORIZATION, auth()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void updateProfile_mapsTheBodyAndReturnsTheUpdatedProfile() throws Exception {
        Trainee updated = TestData.trainee("Juan", "Perez");
        updated.getUser().setFirstName("Juanito");
        updated.setAddress("New street 1");
        updated.setDateOfBirth(LocalDate.of(1995, 3, 15));
        ArgumentCaptor<Trainee> captor = ArgumentCaptor.forClass(Trainee.class);
        when(traineeService.update(eq(USER), eq(PASS), captor.capture())).thenReturn(updated);

        String body = mockMvc.perform(put("/api/trainees/" + USER).header(HttpHeaders.AUTHORIZATION, auth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Juanito\",\"lastName\":\"Perez\","
                                + "\"dateOfBirth\":\"1995-03-15\",\"address\":\"New street 1\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertEquals("Juanito", captor.getValue().getUser().getFirstName());
        assertEquals(LocalDate.of(1995, 3, 15), captor.getValue().getDateOfBirth());
        assertEquals("New street 1", captor.getValue().getAddress());
        assertTrue(body.contains("\"firstName\":\"Juanito\""));
        assertTrue(body.contains("\"dateOfBirth\":\"1995-03-15\""));
    }

    @Test
    void updateProfile_withoutLastName_returns400() throws Exception {
        mockMvc.perform(put("/api/trainees/" + USER).header(HttpHeaders.AUTHORIZATION, auth())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Juanito\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(traineeService);
    }

    @Test
    void delete_removesTheProfile() throws Exception {
        mockMvc.perform(delete("/api/trainees/" + USER).header(HttpHeaders.AUTHORIZATION, auth()))
                .andExpect(status().isOk());

        verify(traineeService).deleteByUsername(USER, PASS);
    }

    @Test
    void getUnassignedTrainers_returnsTheTrainersFromTheService() throws Exception {
        Trainer ana = TestData.trainer("Ana", "Lopez", YOGA);
        when(traineeService.getUnassignedActiveTrainers(USER, PASS)).thenReturn(List.of(ana));

        String body = mockMvc.perform(get("/api/trainees/" + USER + "/unassigned-trainers")
                        .header(HttpHeaders.AUTHORIZATION, auth()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertTrue(body.contains("\"username\":\"Ana.Lopez\""));
    }

    @Test
    void updateTrainers_returnsTheNewList() throws Exception {
        Trainer ana = TestData.trainer("Ana", "Lopez", YOGA);
        when(traineeService.updateTrainers(USER, PASS, Set.of("Ana.Lopez"))).thenReturn(Set.of(ana));

        String body = mockMvc.perform(put("/api/trainees/" + USER + "/trainers")
                        .header(HttpHeaders.AUTHORIZATION, auth()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"trainerUsernames\":[\"Ana.Lopez\"]}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertTrue(body.contains("\"username\":\"Ana.Lopez\""));
    }

    @Test
    void updateTrainers_withAnUnknownTrainer_returns404() throws Exception {
        when(traineeService.updateTrainers(USER, PASS, Set.of("Nobody.Here")))
                .thenThrow(new EntityNotFoundException("Trainer not found: Nobody.Here"));

        mockMvc.perform(put("/api/trainees/" + USER + "/trainers")
                        .header(HttpHeaders.AUTHORIZATION, auth()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"trainerUsernames\":[\"Nobody.Here\"]}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateTrainers_withoutTheList_returns400() throws Exception {
        mockMvc.perform(put("/api/trainees/" + USER + "/trainers")
                        .header(HttpHeaders.AUTHORIZATION, auth()).contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(traineeService);
    }

    @Test
    void setActive_passesTheRequestedState() throws Exception {
        mockMvc.perform(patch("/api/trainees/" + USER + "/active").header(HttpHeaders.AUTHORIZATION, auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"active\":false}"))
                .andExpect(status().isOk());

        verify(traineeService).setActive(USER, PASS, false);
    }

    @Test
    void setActive_withoutTheFlag_returns400() throws Exception {
        mockMvc.perform(patch("/api/trainees/" + USER + "/active").header(HttpHeaders.AUTHORIZATION, auth())
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(traineeService);
    }
}