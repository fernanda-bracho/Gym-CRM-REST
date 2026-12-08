package com.gymcrm.service;

import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;

import java.util.List;

public interface TrainerService {

    Trainer create(Trainer trainer);

    Trainer getByUsername(String username, String password);

    void changePassword(String username, String oldPassword, String newPassword);

    Trainer update(String username, String password, Trainer changes);

    void toggleActive(String username, String password);

    void setActive(String username, String password, boolean active);

    List<Trainee> getAssignedTrainees(String username, String password);
}