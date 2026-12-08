package com.gymcrm.service;

import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;

import java.util.List;
import java.util.Set;

public interface TraineeService {

    Trainee create(Trainee trainee);

    Trainee getByUsername(String username, String password);

    void changePassword(String username, String oldPassword, String newPassword);

    Trainee update(String username, String password, Trainee changes);

    void toggleActive(String username, String password);

    void setActive(String username, String password, boolean active);

    void deleteByUsername(String username, String password);

    List<Trainer> getUnassignedActiveTrainers(String username, String password);

    Set<Trainer> updateTrainers(String username, String password, Set<String> trainerUsernames);
}

