package com.gymcrm.web.controller;

import com.gymcrm.model.Trainee;
import com.gymcrm.service.TraineeService;
import com.gymcrm.web.dto.ActiveRequest;
import com.gymcrm.web.dto.CredentialsResponse;
import com.gymcrm.web.dto.TraineeProfileResponse;
import com.gymcrm.web.dto.TraineeRegistrationRequest;
import com.gymcrm.web.dto.TraineeUpdateRequest;
import com.gymcrm.web.dto.TrainerSummary;
import com.gymcrm.web.dto.UpdateTrainersRequest;
import com.gymcrm.web.mapper.ApiMapper;
import com.gymcrm.web.security.BasicCredentials;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/trainees")
@Tag(name = "Trainees", description = "Trainee profiles, trainer assignment and activation")
public class TraineeController {

    private final TraineeService traineeService;
    private final ApiMapper mapper;

    public TraineeController(TraineeService traineeService, ApiMapper mapper) {
        this.traineeService = traineeService;
        this.mapper = mapper;
    }

    @PostMapping
    @Operation(summary = "Register a Trainee",
            description = "Returns the generated username and password. No authentication required.")
    public CredentialsResponse register(@Valid @RequestBody TraineeRegistrationRequest request) {
        Trainee created = traineeService.create(mapper.toTrainee(request));
        return mapper.toCredentials(created.getUser());
    }

    @GetMapping("/{username}")
    @Operation(summary = "Get a Trainee profile", description = "Includes the list of assigned trainers.")
    @SecurityRequirement(name = "basicAuth")
    public TraineeProfileResponse getProfile(
            @PathVariable String username,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        String password = BasicCredentials.parse(authorization).passwordFor(username);
        return mapper.toProfile(traineeService.getByUsername(username, password));
    }

    @PutMapping("/{username}")
    @Operation(summary = "Update a Trainee profile", description = "The username cannot be changed.")
    @SecurityRequirement(name = "basicAuth")
    public TraineeProfileResponse updateProfile(
            @PathVariable String username,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Valid @RequestBody TraineeUpdateRequest request) {
        String password = BasicCredentials.parse(authorization).passwordFor(username);
        return mapper.toProfile(traineeService.update(username, password, mapper.toTrainee(request)));
    }

    @DeleteMapping("/{username}")
    @Operation(summary = "Delete a Trainee profile", description = "Also deletes the Trainee's trainings.")
    @SecurityRequirement(name = "basicAuth")
    public void delete(
            @PathVariable String username,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        String password = BasicCredentials.parse(authorization).passwordFor(username);
        traineeService.deleteByUsername(username, password);
    }

    @GetMapping("/{username}/unassigned-trainers")
    @Operation(summary = "Get active trainers not assigned to the Trainee")
    @SecurityRequirement(name = "basicAuth")
    public List<TrainerSummary> getUnassignedTrainers(
            @PathVariable String username,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        String password = BasicCredentials.parse(authorization).passwordFor(username);
        return mapper.toTrainerSummaries(traineeService.getUnassignedActiveTrainers(username, password));
    }

    @PutMapping("/{username}/trainers")
    @Operation(summary = "Replace the Trainee's trainers list",
            description = "The body lists the usernames of all the trainers the Trainee should have.")
    @SecurityRequirement(name = "basicAuth")
    public List<TrainerSummary> updateTrainers(
            @PathVariable String username,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Valid @RequestBody UpdateTrainersRequest request) {
        String password = BasicCredentials.parse(authorization).passwordFor(username);
        return mapper.toTrainerSummaries(
                traineeService.updateTrainers(username, password, request.trainerUsernames()));
    }

    @PatchMapping("/{username}/active")
    @Operation(summary = "Activate or deactivate a Trainee")
    @SecurityRequirement(name = "basicAuth")
    public void setActive(
            @PathVariable String username,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Valid @RequestBody ActiveRequest request) {
        String password = BasicCredentials.parse(authorization).passwordFor(username);
        traineeService.setActive(username, password, request.active());
    }
}