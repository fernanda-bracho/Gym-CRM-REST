package com.gymcrm.service.impl;

import com.gymcrm.dao.TraineeDao;
import com.gymcrm.dao.TrainerDao;
import com.gymcrm.dao.TrainingDao;
import com.gymcrm.exception.EntityNotFoundException;
import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.Training;
import com.gymcrm.service.AuthenticationService;
import com.gymcrm.service.TrainingService;
import com.gymcrm.util.EntityValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class TrainingServiceImpl implements TrainingService {

    private static final Logger log = LoggerFactory.getLogger(TrainingServiceImpl.class);

    private final TrainingDao trainingDao;
    private final TraineeDao traineeDao;
    private final TrainerDao trainerDao;
    private final AuthenticationService authenticationService;
    private final EntityValidator entityValidator;

    public TrainingServiceImpl(TrainingDao trainingDao, TraineeDao traineeDao, TrainerDao trainerDao,
                               AuthenticationService authenticationService, EntityValidator entityValidator) {
        this.trainingDao = trainingDao;
        this.traineeDao = traineeDao;
        this.trainerDao = trainerDao;
        this.authenticationService = authenticationService;
        this.entityValidator = entityValidator;
    }

    @Override
    public Training addTraining(String username, String password, String traineeUsername, String trainerUsername,
                                String trainingName, LocalDate trainingDate, Integer trainingDuration) {
        requireParticipant(username, password, traineeUsername, trainerUsername);

        Trainee trainee = traineeDao.findByUsername(traineeUsername)
                .orElseThrow(() -> new EntityNotFoundException("Trainee not found: " + traineeUsername));
        Trainer trainer = trainerDao.findByUsername(trainerUsername)
                .orElseThrow(() -> new EntityNotFoundException("Trainer not found: " + trainerUsername));
        if (trainingDate == null) {
            throw new IllegalArgumentException("Training date is required");
        }
        if (trainingDuration == null || trainingDuration <= 0) {
            throw new IllegalArgumentException("Training duration must be greater than zero");
        }

        Training training = new Training();
        training.setTrainee(trainee);
        training.setTrainer(trainer);
        training.setTrainingName(trainingName);
        training.setTrainingDate(trainingDate);
        training.setTrainingDuration(trainingDuration);
        training.setTrainingType(trainer.getSpecialization());
        entityValidator.validate(training);

        Training saved = trainingDao.save(training);
        trainee.getTrainings().add(saved);
        trainer.getTrainings().add(saved);
        log.info("Training created between Trainee {} and Trainer {}", traineeUsername, trainerUsername);
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Training> getTraineeTrainings(String username, String password, LocalDate from, LocalDate to,
                                              String trainerName, String trainingTypeName) {
        authenticationService.authenticateTrainee(username, password);
        requireValidRange(from, to);
        return trainingDao.findByTraineeCriteria(username, from, to, trainerName, trainingTypeName);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Training> getTrainerTrainings(String username, String password, LocalDate from, LocalDate to,
                                              String traineeName) {
        authenticationService.authenticateTrainer(username, password);
        requireValidRange(from, to);
        return trainingDao.findByTrainerCriteria(username, from, to, traineeName);
    }

    private void requireParticipant(String username, String password, String traineeUsername,
                                    String trainerUsername) {
        boolean isTrainee = username != null && username.equals(traineeUsername)
                && authenticationService.matchesTrainee(username, password);
        boolean isTrainer = username != null && username.equals(trainerUsername)
                && authenticationService.matchesTrainer(username, password);
        if (!isTrainee && !isTrainer) {
            log.warn("Rejected training creation: caller is not authenticated or not a participant");
            throw new SecurityException("Invalid credentials or caller is not part of the training");
        }
    }

    private void requireValidRange(LocalDate from, LocalDate to) {
        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException("'from' date must not be after 'to' date");
        }
    }
}