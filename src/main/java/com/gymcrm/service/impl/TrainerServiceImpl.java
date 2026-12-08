package com.gymcrm.service.impl;
import java.util.List;
import com.gymcrm.model.Trainee;
import com.gymcrm.dao.TraineeDao;
import com.gymcrm.dao.TrainerDao;
import com.gymcrm.dao.TrainingTypeDao;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.TrainingType;
import com.gymcrm.model.User;
import com.gymcrm.exception.ProfileConflictException;
import com.gymcrm.service.AuthenticationService;
import com.gymcrm.service.TrainerService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class TrainerServiceImpl implements TrainerService {

    private static final Logger log = LoggerFactory.getLogger(TrainerServiceImpl.class);

    private final TrainerDao trainerDao;
    private final TraineeDao traineeDao;
    private final TrainingTypeDao trainingTypeDao;
    private final AuthenticationService authenticationService;
    private final UserAccountSupport accountSupport;

    public TrainerServiceImpl(TrainerDao trainerDao, TraineeDao traineeDao, TrainingTypeDao trainingTypeDao,
                              AuthenticationService authenticationService, UserAccountSupport accountSupport) {
        this.trainerDao = trainerDao;
        this.traineeDao = traineeDao;
        this.trainingTypeDao = trainingTypeDao;
        this.authenticationService = authenticationService;
        this.accountSupport = accountSupport;
    }

    @Override
    public Trainer create(Trainer trainer) {
        if (trainer == null) {
            throw new IllegalArgumentException("Trainer data is required");
        }
        if (trainer.getSpecialization() == null || trainer.getSpecialization().getId() == null) {
            throw new IllegalArgumentException("Trainer specialization is required");
        }
        accountSupport.initializeNewUser(trainer.getUser());
        TrainingType specialization = trainingTypeDao.findById(trainer.getSpecialization().getId())
                .orElseThrow(() -> new IllegalArgumentException("Unknown specialization"));
        trainer.setSpecialization(specialization);

        User user = trainer.getUser();
        if (traineeDao.existsByFullName(user.getFirstName(), user.getLastName())) {
            throw new ProfileConflictException(
                    "A Trainee with the same name already exists; a person cannot be both Trainer and Trainee");
        }
        Trainer saved = trainerDao.save(trainer);
        log.info("Trainer profile created: {}", saved.getUser().getUsername());
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public Trainer getByUsername(String username, String password) {
        return authenticationService.authenticateTrainer(username, password);
    }

    @Override
    public void changePassword(String username, String oldPassword, String newPassword) {
        Trainer trainer = authenticationService.authenticateTrainer(username, oldPassword);
        accountSupport.changePassword(trainer.getUser(), newPassword);
        trainerDao.update(trainer);
        log.info("Password changed for Trainer {}", username);
    }

    @Override
    public Trainer update(String username, String password, Trainer changes) {
        Trainer trainer = authenticationService.authenticateTrainer(username, password);
        if (changes == null) {
            throw new IllegalArgumentException("Trainer data is required");
        }
        accountSupport.updateNames(trainer.getUser(), changes.getUser());
        Trainer updated = trainerDao.update(trainer);
        log.info("Trainer profile updated: {}", username);
        return updated;
    }

    @Override
    public void toggleActive(String username, String password) {
        Trainer trainer = authenticationService.authenticateTrainer(username, password);
        accountSupport.toggleActive(trainer.getUser());
        trainerDao.update(trainer);
        log.info("Trainer {} is now {}", username, trainer.getUser().isActive() ? "active" : "inactive");
    }

    @Override
    public void setActive(String username, String password, boolean active) {
        Trainer trainer = authenticationService.authenticateTrainer(username, password);
        accountSupport.setActive(trainer.getUser(), active);
        trainerDao.update(trainer);
        log.info("Trainer {} is now {}", username, active ? "active" : "inactive");
    }

    @Override
    @Transactional(readOnly = true)
    public List<Trainee> getAssignedTrainees(String username, String password) {
        authenticationService.authenticateTrainer(username, password);
        return traineeDao.findByTrainerUsername(username);
    }
}