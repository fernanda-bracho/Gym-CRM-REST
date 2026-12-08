package com.gymcrm.dao;

import com.gymcrm.model.Trainer;

import java.util.List;
import java.util.Optional;

public interface TrainerDao extends GenericDao<Trainer, Long> {

    Optional<Trainer> findByUsername(String username);

    List<Trainer> findActiveNotAssignedToTrainee(String traineeUsername);
    boolean existsByFullName(String firstName, String lastName);
}