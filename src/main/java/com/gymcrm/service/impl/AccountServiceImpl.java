package com.gymcrm.service.impl;

import com.gymcrm.service.AccountService;
import com.gymcrm.service.AuthenticationService;
import com.gymcrm.service.TraineeService;
import com.gymcrm.service.TrainerService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class AccountServiceImpl implements AccountService {

    private static final Logger log = LoggerFactory.getLogger(AccountServiceImpl.class);
    private static final String INVALID_CREDENTIALS = "Invalid username or password";

    private final AuthenticationService authenticationService;
    private final TraineeService traineeService;
    private final TrainerService trainerService;

    public AccountServiceImpl(AuthenticationService authenticationService, TraineeService traineeService,
    TrainerService trainerService) {
        this.authenticationService = authenticationService;
        this.traineeService = traineeService;
        this.trainerService = trainerService;
    }

    @Override
    @Transactional(readOnly = true)
    public void login(String username, String password) {
        if (!matchesAnyProfile(username, password)) {
            log.warn("Login rejected for user {}", username);
            throw new SecurityException(INVALID_CREDENTIALS);
        }
        log.info("Login accepted for user {}", username);
    }

    @Override
    public void changePassword(String username, String oldPassword, String newPassword) {
        if (authenticationService.matchesTrainee(username, oldPassword)) {
            traineeService.changePassword(username, oldPassword, newPassword);
        } else if (authenticationService.matchesTrainer(username, oldPassword)) {
            trainerService.changePassword(username, oldPassword, newPassword);
        } else {
            log.warn("Password change rejected for user {}", username);
            throw new SecurityException(INVALID_CREDENTIALS);
        }
    }

    private boolean matchesAnyProfile(String username, String password) {
        return authenticationService.matchesTrainee(username, password)
                || authenticationService.matchesTrainer(username, password);
    }
}