package com.gymcrm.web.controller;

import com.gymcrm.service.AccountService;
import com.gymcrm.service.TrainingTypeService;
import com.gymcrm.web.dto.TrainingTypeResponse;
import com.gymcrm.web.mapper.ApiMapper;
import com.gymcrm.web.security.BasicCredentials;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/training-types")
@Tag(name = "Training types", description = "Catalog of training types")
public class TrainingTypeController {

    private final TrainingTypeService trainingTypeService;
    private final AccountService accountService;
    private final ApiMapper mapper;

    public TrainingTypeController(TrainingTypeService trainingTypeService, AccountService accountService,
                                  ApiMapper mapper) {
        this.trainingTypeService = trainingTypeService;
        this.accountService = accountService;
        this.mapper = mapper;
    }

    @GetMapping
    @Operation(summary = "Get all training types")
    @SecurityRequirement(name = "basicAuth")
    public List<TrainingTypeResponse> getAll(
            @Parameter(hidden = true) @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        BasicCredentials credentials = BasicCredentials.parse(authorization);
        accountService.login(credentials.username(), credentials.password());
        return mapper.toTrainingTypeResponses(trainingTypeService.findAll());
    }
}