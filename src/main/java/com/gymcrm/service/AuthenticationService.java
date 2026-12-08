package com.gymcrm.service;

import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;

public interface AuthenticationService {

    Trainee authenticateTrainee(String username, String password);

    Trainer authenticateTrainer(String username, String password);

    boolean matchesTrainee(String username, String password);

    boolean matchesTrainer(String username, String password);
}