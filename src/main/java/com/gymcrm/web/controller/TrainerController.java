package com.gymcrm.web.controller;

import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;
import com.gymcrm.service.TrainerService;
import com.gymcrm.web.dto.ActiveRequest;
import com.gymcrm.web.dto.CredentialsResponse;
import com.gymcrm.web.dto.TrainerProfileResponse;
import com.gymcrm.web.dto.TrainerRegistrationRequest;
import com.gymcrm.web.dto.TrainerUpdateRequest;
import com.gymcrm.web.mapper.ApiMapper;
import com.gymcrm.web.security.BasicCredentials;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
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
@RequestMapping("/api/trainers")
@Tag(name = "Trainers", description = "Trainer profiles and activation")
public class TrainerController {

    private final TrainerService trainerService;
    private final ApiMapper mapper;

    public TrainerController(TrainerService trainerService, ApiMapper mapper) {
        this.trainerService = trainerService;
        this.mapper = mapper;
    }

    @PostMapping
    @Operation(summary = "Register a Trainer",
            description = "Returns the generated username and password. No authentication required.")
    public CredentialsResponse register(@Valid @RequestBody TrainerRegistrationRequest request) {
        Trainer created = trainerService.create(mapper.toTrainer(request));
        return mapper.toCredentials(created.getUser());
    }

    @GetMapping("/{username}")
    @Operation(summary = "Get a Trainer profile", description = "Includes the list of assigned trainees.")
    @SecurityRequirement(name = "basicAuth")
    public TrainerProfileResponse getProfile(
            @PathVariable String username,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        String password = BasicCredentials.parse(authorization).passwordFor(username);
        Trainer trainer = trainerService.getByUsername(username, password);
        List<Trainee> trainees = trainerService.getAssignedTrainees(username, password);
        return mapper.toProfile(trainer, trainees);
    }

    @PutMapping("/{username}")
    @Operation(summary = "Update a Trainer profile",
            description = "The username cannot be changed and the specialization is read-only.")
    @SecurityRequirement(name = "basicAuth")
    public TrainerProfileResponse updateProfile(
            @PathVariable String username,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Valid @RequestBody TrainerUpdateRequest request) {
        String password = BasicCredentials.parse(authorization).passwordFor(username);
        Trainer trainer = trainerService.update(username, password, mapper.toTrainer(request));
        List<Trainee> trainees = trainerService.getAssignedTrainees(username, password);
        return mapper.toProfile(trainer, trainees);
    }

    @PatchMapping("/{username}/active")
    @Operation(summary = "Activate or deactivate a Trainer")
    @SecurityRequirement(name = "basicAuth")
    public void setActive(
            @PathVariable String username,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Valid @RequestBody ActiveRequest request) {
        String password = BasicCredentials.parse(authorization).passwordFor(username);
        trainerService.setActive(username, password, request.active());
    }
}