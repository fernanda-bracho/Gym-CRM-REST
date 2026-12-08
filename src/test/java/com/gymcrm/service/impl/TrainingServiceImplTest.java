package com.gymcrm.service.impl;

import com.gymcrm.TestData;
import com.gymcrm.dao.TraineeDao;
import com.gymcrm.dao.TrainerDao;
import com.gymcrm.dao.TrainingDao;
import com.gymcrm.exception.EntityNotFoundException;
import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.Training;
import com.gymcrm.model.TrainingType;
import com.gymcrm.service.AuthenticationService;
import com.gymcrm.util.EntityValidator;
import jakarta.validation.Validation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainingServiceImplTest {

    private static final String TRAINEE_USER = "Juan.Perez";
    private static final String TRAINER_USER = "Ana.Lopez";
    private static final String PASSWORD = "abcdefghij";
    private static final LocalDate DATE = LocalDate.of(2026, 12, 5);
    private static final TrainingType YOGA = new TrainingType(1L, "Yoga");

    @Mock
    private TrainingDao trainingDao;
    @Mock
    private TraineeDao traineeDao;
    @Mock
    private TrainerDao trainerDao;
    @Mock
    private AuthenticationService authenticationService;

    private TrainingServiceImpl service;
    private Trainee trainee;
    private Trainer trainer;

    @BeforeEach
    void setUp() {
        service = new TrainingServiceImpl(trainingDao, traineeDao, trainerDao, authenticationService,
                new EntityValidator(Validation.buildDefaultValidatorFactory().getValidator()));
        trainee = TestData.trainee("Juan", "Perez");
        trainer = TestData.trainer("Ana", "Lopez", YOGA);
    }

    private void stubExistingProfiles() {
        when(traineeDao.findByUsername(TRAINEE_USER)).thenReturn(Optional.of(trainee));
        when(trainerDao.findByUsername(TRAINER_USER)).thenReturn(Optional.of(trainer));
    }

    @Test
    void addTraining_byTheTrainee_savesWithTheTrainerSpecialization() {
        when(authenticationService.matchesTrainee(TRAINEE_USER, PASSWORD)).thenReturn(true);
        stubExistingProfiles();
        when(trainingDao.save(any(Training.class))).thenAnswer(inv -> inv.getArgument(0));

        Training result = service.addTraining(TRAINEE_USER, PASSWORD, TRAINEE_USER, TRAINER_USER,
                "Yoga basics", DATE, 60);

        assertSame(YOGA, result.getTrainingType());
        assertEquals("Yoga basics", result.getTrainingName());
        assertTrue(trainee.getTrainings().contains(result));
        assertTrue(trainer.getTrainings().contains(result));
    }

    @Test
    void addTraining_byTheTrainer_isAllowed() {
        when(authenticationService.matchesTrainer(TRAINER_USER, PASSWORD)).thenReturn(true);
        stubExistingProfiles();
        when(trainingDao.save(any(Training.class))).thenAnswer(inv -> inv.getArgument(0));

        assertNotNull(service.addTraining(TRAINER_USER, PASSWORD, TRAINEE_USER, TRAINER_USER,
                "Yoga basics", DATE, 60));
    }

    @Test
    void addTraining_byAnUnrelatedUser_throwsSecurityException() {
        assertThrows(SecurityException.class, () -> service.addTraining(
                "Carlos.Bracho", PASSWORD, TRAINEE_USER, TRAINER_USER, "Yoga basics", DATE, 60));
        verify(trainingDao, never()).save(any());
    }

    @Test
    void addTraining_withWrongPassword_throwsSecurityException() {
        when(authenticationService.matchesTrainee(TRAINEE_USER, "bad")).thenReturn(false);

        assertThrows(SecurityException.class, () -> service.addTraining(
                TRAINEE_USER, "bad", TRAINEE_USER, TRAINER_USER, "Yoga basics", DATE, 60));
    }

    @Test
    void addTraining_withUnknownTrainee_throwsNotFound() {
        when(authenticationService.matchesTrainee(TRAINEE_USER, PASSWORD)).thenReturn(true);
        when(traineeDao.findByUsername(TRAINEE_USER)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> service.addTraining(
                TRAINEE_USER, PASSWORD, TRAINEE_USER, TRAINER_USER, "Yoga basics", DATE, 60));
    }

    @Test
    void addTraining_withUnknownTrainer_throwsNotFound() {
        when(authenticationService.matchesTrainee(TRAINEE_USER, PASSWORD)).thenReturn(true);
        when(traineeDao.findByUsername(TRAINEE_USER)).thenReturn(Optional.of(trainee));
        when(trainerDao.findByUsername(TRAINER_USER)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> service.addTraining(
                TRAINEE_USER, PASSWORD, TRAINEE_USER, TRAINER_USER, "Yoga basics", DATE, 60));
    }

    @Test
    void addTraining_withoutDate_throws() {
        when(authenticationService.matchesTrainee(TRAINEE_USER, PASSWORD)).thenReturn(true);
        stubExistingProfiles();

        assertThrows(IllegalArgumentException.class, () -> service.addTraining(
                TRAINEE_USER, PASSWORD, TRAINEE_USER, TRAINER_USER, "Yoga basics", null, 60));
    }

    @Test
    void addTraining_withNonPositiveDuration_throws() {
        when(authenticationService.matchesTrainee(TRAINEE_USER, PASSWORD)).thenReturn(true);
        stubExistingProfiles();

        assertThrows(IllegalArgumentException.class, () -> service.addTraining(
                TRAINEE_USER, PASSWORD, TRAINEE_USER, TRAINER_USER, "Yoga basics", DATE, 0));
        assertThrows(IllegalArgumentException.class, () -> service.addTraining(
                TRAINEE_USER, PASSWORD, TRAINEE_USER, TRAINER_USER, "Yoga basics", DATE, null));
    }

    @Test
    void addTraining_withBlankName_throws() {
        when(authenticationService.matchesTrainee(TRAINEE_USER, PASSWORD)).thenReturn(true);
        stubExistingProfiles();

        assertThrows(IllegalArgumentException.class, () -> service.addTraining(
                TRAINEE_USER, PASSWORD, TRAINEE_USER, TRAINER_USER, " ", DATE, 60));
        verify(trainingDao, never()).save(any());
    }

    @Test
    void getTraineeTrainings_delegatesWithTheCriteria() {
        Training training = TestData.training(trainee, trainer, YOGA, "Yoga basics", DATE);
        LocalDate from = LocalDate.of(2026, 12, 1);
        LocalDate to = LocalDate.of(2026, 12, 31);
        when(authenticationService.authenticateTrainee(TRAINEE_USER, PASSWORD)).thenReturn(trainee);
        when(trainingDao.findByTraineeCriteria(TRAINEE_USER, from, to, "ana", "Yoga"))
                .thenReturn(List.of(training));

        assertEquals(List.of(training),
                service.getTraineeTrainings(TRAINEE_USER, PASSWORD, from, to, "ana", "Yoga"));
    }

    @Test
    void getTraineeTrainings_withInvertedRange_throws() {
        when(authenticationService.authenticateTrainee(TRAINEE_USER, PASSWORD)).thenReturn(trainee);

        assertThrows(IllegalArgumentException.class, () -> service.getTraineeTrainings(
                TRAINEE_USER, PASSWORD, LocalDate.of(2026, 12, 31), LocalDate.of(2026, 12, 1), null, null));
    }

    @Test
    void getTrainerTrainings_delegatesWithTheCriteria() {
        Training training = TestData.training(trainee, trainer, YOGA, "Yoga basics", DATE);
        when(authenticationService.authenticateTrainer(TRAINER_USER, PASSWORD)).thenReturn(trainer);
        when(trainingDao.findByTrainerCriteria(TRAINER_USER, null, null, "juan"))
                .thenReturn(List.of(training));

        assertEquals(List.of(training),
                service.getTrainerTrainings(TRAINER_USER, PASSWORD, null, null, "juan"));
    }

    @Test
    void getTrainerTrainings_withBadCredentials_propagatesSecurityException() {
        when(authenticationService.authenticateTrainer(TRAINER_USER, "bad")).thenThrow(new SecurityException("x"));

        assertThrows(SecurityException.class,
                () -> service.getTrainerTrainings(TRAINER_USER, "bad", null, null, null));
    }
}