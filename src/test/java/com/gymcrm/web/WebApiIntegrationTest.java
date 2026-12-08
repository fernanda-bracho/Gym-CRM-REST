package com.gymcrm.web;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class WebApiIntegrationTest {

    private record Account(String username, String password) {
    }

    @Autowired
    private WebApplicationContext context;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    // ---------- helpers ----------

    private String perform(MockHttpServletRequestBuilder request, Account caller, ResultMatcher expected)
            throws Exception {
        if (caller != null) {
            request.header(HttpHeaders.AUTHORIZATION, WebTestSupport.basic(caller.username(), caller.password()));
        }
        return mockMvc.perform(request).andExpect(expected).andReturn().getResponse().getContentAsString();
    }

    private static String field(String json, String name) {
        Matcher matcher = Pattern.compile("\"" + name + "\":\"([^\"]*)\"").matcher(json);
        assertTrue(matcher.find(), "Field " + name + " not found in " + json);
        return matcher.group(1);
    }

    private Account registerTrainee(String firstName, String lastName) throws Exception {
        String body = perform(post("/api/trainees").contentType(MediaType.APPLICATION_JSON)
                .content("{\"firstName\":\"" + firstName + "\",\"lastName\":\"" + lastName + "\"}"), null, status().isOk());
        return new Account(field(body, "username"), field(body, "password"));
    }

    private Account registerTrainer(String firstName, String lastName, String specializationId) throws Exception {
        String body = perform(post("/api/trainers").contentType(MediaType.APPLICATION_JSON)
                .content("{\"firstName\":\"" + firstName + "\",\"lastName\":\"" + lastName
                        + "\",\"specializationId\":" + specializationId + "}"), null, status().isOk());
        return new Account(field(body, "username"), field(body, "password"));
    }

    private String firstTrainingTypeId(Account caller) throws Exception {
        String body = perform(get("/api/training-types"), caller, status().isOk());
        Matcher matcher = Pattern.compile("\"id\":(\\d+)").matcher(body);
        assertTrue(matcher.find(), "No training types in " + body);
        return matcher.group(1);
    }

    // ---------- tests ----------

    @Test
    void registeredProfiles_canBeReadWithTheirOwnCredentials() throws Exception {
        Account juan = registerTrainee("Juan", "Perez");
        Account ana = registerTrainer("Ana", "Lopez", firstTrainingTypeId(juan));

        String traineeProfile = perform(get("/api/trainees/" + juan.username()), juan, status().isOk());
        String trainerProfile = perform(get("/api/trainers/" + ana.username()), ana, status().isOk());

        assertTrue(traineeProfile.contains("\"active\":true"));
        assertTrue(trainerProfile.contains("\"firstName\":\"Ana\""));
    }

    @Test
    void assigningATrainerAndAddingATraining_isVisibleFromBothSides() throws Exception {
        Account juan = registerTrainee("Juan", "Perez");
        Account ana = registerTrainer("Ana", "Lopez", firstTrainingTypeId(juan));

        String unassigned = perform(get("/api/trainees/" + juan.username() + "/unassigned-trainers"), juan,
                status().isOk());
        assertTrue(unassigned.contains(ana.username()));

        perform(put("/api/trainees/" + juan.username() + "/trainers").contentType(MediaType.APPLICATION_JSON)
                .content("{\"trainerUsernames\":[\"" + ana.username() + "\"]}"), juan, status().isOk());

        perform(post("/api/trainings").contentType(MediaType.APPLICATION_JSON)
                .content("{\"traineeUsername\":\"" + juan.username() + "\",\"trainerUsername\":\"" + ana.username()
                        + "\",\"trainingName\":\"Yoga basics\",\"trainingDate\":\"2026-12-07\","
                        + "\"trainingDuration\":60}"), juan, status().isOk());

        String traineeProfile = perform(get("/api/trainees/" + juan.username()), juan, status().isOk());
        String trainerProfile = perform(get("/api/trainers/" + ana.username()), ana, status().isOk());
        String traineeTrainings = perform(get("/api/trainees/" + juan.username() + "/trainings")
                .param("trainerName", "Ana"), juan, status().isOk());
        String trainerTrainings = perform(get("/api/trainers/" + ana.username() + "/trainings")
                .param("traineeName", "juan"), ana, status().isOk());

        assertTrue(traineeProfile.contains(ana.username()));
        assertTrue(trainerProfile.contains(juan.username()));
        assertTrue(traineeTrainings.contains("Yoga basics"));
        assertTrue(trainerTrainings.contains("Juan Perez"));
    }

    @Test
    void registeringATrainerWithTheNameOfATrainee_returns409() throws Exception {
        Account juan = registerTrainee("Juan", "Perez");

        perform(post("/api/trainers").contentType(MediaType.APPLICATION_JSON)
                .content("{\"firstName\":\"Juan\",\"lastName\":\"Perez\",\"specializationId\":"
                        + firstTrainingTypeId(juan) + "}"), null, status().isConflict());
    }

    @Test
    void addingATrainingAsAnUnrelatedUser_returns401() throws Exception {
        Account juan = registerTrainee("Juan", "Perez");
        Account carlos = registerTrainee("Carlos", "Bracho");
        Account ana = registerTrainer("Ana", "Lopez", firstTrainingTypeId(juan));

        perform(post("/api/trainings").contentType(MediaType.APPLICATION_JSON)
                .content("{\"traineeUsername\":\"" + juan.username() + "\",\"trainerUsername\":\"" + ana.username()
                        + "\",\"trainingName\":\"Yoga basics\",\"trainingDate\":\"2026-12-07\","
                        + "\"trainingDuration\":60}"), carlos, status().isUnauthorized());
    }

    @Test
    void deactivatingAProfile_isReflectedInItsProfile() throws Exception {
        Account juan = registerTrainee("Juan", "Perez");

        perform(patch("/api/trainees/" + juan.username() + "/active").contentType(MediaType.APPLICATION_JSON)
                .content("{\"active\":false}"), juan, status().isOk());

        assertTrue(perform(get("/api/trainees/" + juan.username()), juan, status().isOk())
                .contains("\"active\":false"));
    }

    @Test
    void deletingATrainee_makesItsCredentialsStopWorking() throws Exception {
        Account juan = registerTrainee("Juan", "Perez");

        perform(delete("/api/trainees/" + juan.username()), juan, status().isOk());

        perform(get("/api/trainees/" + juan.username()), juan, status().isUnauthorized());
    }

    @Test
    void changingThePassword_replacesTheOldOne() throws Exception {
        Account juan = registerTrainee("Juan", "Perez");

        perform(put("/api/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"" + juan.username() + "\",\"oldPassword\":\"" + juan.password()
                        + "\",\"newPassword\":\"newPassword1\"}"), null, status().isOk());

        perform(get("/api/login").param("username", juan.username()).param("password", juan.password()),
                null, status().isUnauthorized());
        perform(get("/api/login").param("username", juan.username()).param("password", "newPassword1"),
                null, status().isOk());
    }

    @Test
    void validationAndAuthenticationErrors_useTheSameErrorFormat() throws Exception {
        String invalid = perform(post("/api/trainees").contentType(MediaType.APPLICATION_JSON).content("{}"),
                null, status().isBadRequest());
        String unauthenticated = perform(get("/api/trainees/Nobody.Here"), null, status().isUnauthorized());

        assertTrue(invalid.contains("\"status\":400"));
        assertTrue(unauthenticated.contains("\"status\":401"));
    }
}