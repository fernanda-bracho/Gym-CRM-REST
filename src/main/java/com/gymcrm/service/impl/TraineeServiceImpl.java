package com.gymcrm.service.impl;

import com.gymcrm.dao.TraineeDao;
import com.gymcrm.dao.TrainerDao;
import com.gymcrm.exception.EntityNotFoundException;
import com.gymcrm.exception.ProfileConflictException;
import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.User;
import com.gymcrm.service.AuthenticationService;
import com.gymcrm.service.TraineeService;
import org.hibernate.Hibernate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional
public class TraineeServiceImpl implements TraineeService {

    private static final Logger log = LoggerFactory.getLogger(TraineeServiceImpl.class);

    private final TraineeDao traineeDao;
    private final TrainerDao trainerDao;
    private final AuthenticationService authenticationService;
    private final UserAccountSupport accountSupport;

    public TraineeServiceImpl(TraineeDao traineeDao, TrainerDao trainerDao,
                              AuthenticationService authenticationService, UserAccountSupport accountSupport) {
        this.traineeDao = traineeDao;
        this.trainerDao = trainerDao;
        this.authenticationService = authenticationService;
        this.accountSupport = accountSupport;
    }

    @Override
    public Trainee create(Trainee trainee) {
        if (trainee == null) {
            throw new IllegalArgumentException("Trainee data is required");
        }
        accountSupport.initializeNewUser(trainee.getUser());
        User user = trainee.getUser();
        if (trainerDao.existsByFullName(user.getFirstName(), user.getLastName())) {
            throw new ProfileConflictException(
                    "A Trainer with the same name already exists; a person cannot be both Trainer and Trainee");
        }
        Trainee saved = traineeDao.save(trainee);
        log.info("Trainee profile created: {}", saved.getUser().getUsername());
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public Trainee getByUsername(String username, String password) {
        Trainee trainee = authenticationService.authenticateTrainee(username, password);
        Hibernate.initialize(trainee.getTrainers());
        return trainee;
    }

    @Override
    public void changePassword(String username, String oldPassword, String newPassword) {
        Trainee trainee = authenticationService.authenticateTrainee(username, oldPassword);
        accountSupport.changePassword(trainee.getUser(), newPassword);
        traineeDao.update(trainee);
        log.info("Password changed for Trainee {}", username);
    }

    @Override
    public Trainee update(String username, String password, Trainee changes) {
        Trainee trainee = authenticationService.authenticateTrainee(username, password);
        if (changes == null) {
            throw new IllegalArgumentException("Trainee data is required");
        }
        accountSupport.updateNames(trainee.getUser(), changes.getUser());
        trainee.setDateOfBirth(changes.getDateOfBirth());
        trainee.setAddress(changes.getAddress());
        Trainee updated = traineeDao.update(trainee);
        Hibernate.initialize(updated.getTrainers());
        log.info("Trainee profile updated: {}", username);
        return updated;
    }

    @Override
    public void toggleActive(String username, String password) {
        Trainee trainee = authenticationService.authenticateTrainee(username, password);
        accountSupport.toggleActive(trainee.getUser());
        traineeDao.update(trainee);
        log.info("Trainee {} is now {}", username, trainee.getUser().isActive() ? "active" : "inactive");
    }

    @Override
    public void setActive(String username, String password, boolean active) {
        Trainee trainee = authenticationService.authenticateTrainee(username, password);
        accountSupport.setActive(trainee.getUser(), active);
        traineeDao.update(trainee);
        log.info("Trainee {} is now {}", username, active ? "active" : "inactive");
    }

    @Override
    public void deleteByUsername(String username, String password) {
        Trainee trainee = authenticationService.authenticateTrainee(username, password);
        traineeDao.delete(trainee);
        log.info("Trainee profile deleted: {}", username);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Trainer> getUnassignedActiveTrainers(String username, String password) {
        authenticationService.authenticateTrainee(username, password);
        return trainerDao.findActiveNotAssignedToTrainee(username);
    }

    @Override
    public Set<Trainer> updateTrainers(String username, String password, Set<String> trainerUsernames) {
        Trainee trainee = authenticationService.authenticateTrainee(username, password);
        if (trainerUsernames == null) {
            throw new IllegalArgumentException("Trainers list is required");
        }
        Set<Trainer> newTrainers = new HashSet<>();
        for (String trainerUsername : trainerUsernames) {
            newTrainers.add(trainerDao.findByUsername(trainerUsername)
                    .orElseThrow(() -> new EntityNotFoundException("Trainer not found: " + trainerUsername)));
        }
        trainee.getTrainers().retainAll(newTrainers);
        trainee.getTrainers().addAll(newTrainers);
        traineeDao.update(trainee);
        log.info("Trainers list updated for Trainee {}", username);
        return trainee.getTrainers();
    }
}