package com.gymcrm.web.controller;

import com.gymcrm.service.TrainingService;
import com.gymcrm.web.dto.AddTrainingRequest;
import com.gymcrm.web.dto.TraineeTrainingResponse;
import com.gymcrm.web.dto.TrainerTrainingResponse;
import com.gymcrm.web.mapper.ApiMapper;
import com.gymcrm.web.security.BasicCredentials;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api")
@Tag(name = "Trainings", description = "Create trainings and search them by criteria")
@SecurityRequirement(name = "basicAuth")
public class TrainingController {

    private final TrainingService trainingService;
    private final ApiMapper mapper;

    public TrainingController(TrainingService trainingService, ApiMapper mapper) {
        this.trainingService = trainingService;
        this.mapper = mapper;
    }

    @PostMapping("/trainings")
    @Operation(summary = "Add a training",
            description = "The caller must be the Trainee or the Trainer of the training.")
    public void addTraining(
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Valid @RequestBody AddTrainingRequest request) {
        BasicCredentials credentials = BasicCredentials.parse(authorization);
        trainingService.addTraining(credentials.username(), credentials.password(),
                request.traineeUsername(), request.trainerUsername(), request.trainingName(),
                request.trainingDate(), request.trainingDuration());
    }

    @GetMapping("/trainees/{username}/trainings")
    @Operation(summary = "Get a Trainee's trainings",
            description = "All filters are optional. Dates use the format yyyy-MM-dd.")
    public List<TraineeTrainingResponse> getTraineeTrainings(
            @PathVariable String username,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(description = "Period start (inclusive)")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "Period end (inclusive)")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @Parameter(description = "Trainer name") @RequestParam(required = false) String trainerName,
            @Parameter(description = "Training type name") @RequestParam(required = false) String trainingType) {
        String password = BasicCredentials.parse(authorization).passwordFor(username);
        return trainingService.getTraineeTrainings(username, password, from, to, trainerName, trainingType)
                .stream().map(mapper::toTraineeTraining).toList();
    }

    @GetMapping("/trainers/{username}/trainings")
    @Operation(summary = "Get a Trainer's trainings",
            description = "All filters are optional. Dates use the format yyyy-MM-dd.")
    public List<TrainerTrainingResponse> getTrainerTrainings(
            @PathVariable String username,
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @Parameter(description = "Period start (inclusive)")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "Period end (inclusive)")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @Parameter(description = "Trainee name") @RequestParam(required = false) String traineeName) {
        String password = BasicCredentials.parse(authorization).passwordFor(username);
        return trainingService.getTrainerTrainings(username, password, from, to, traineeName)
                .stream().map(mapper::toTrainerTraining).toList();
    }
}