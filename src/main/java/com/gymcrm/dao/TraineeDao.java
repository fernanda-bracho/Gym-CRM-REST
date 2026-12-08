package com.gymcrm.dao;

import com.gymcrm.model.Trainee;

import java.util.List;
import java.util.Optional;

public interface TraineeDao extends GenericDao<Trainee, Long> {

    Optional<Trainee> findByUsername(String username);
    boolean existsByFullName(String firstName, String lastName);
    List<Trainee> findByTrainerUsername(String trainerUsername);
}