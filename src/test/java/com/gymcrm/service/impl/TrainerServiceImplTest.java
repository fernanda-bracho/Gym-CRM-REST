package com.gymcrm.service.impl;

import com.gymcrm.TestData;
import com.gymcrm.dao.TraineeDao;
import com.gymcrm.dao.TrainerDao;
import com.gymcrm.dao.TrainingTypeDao;
import com.gymcrm.exception.ProfileConflictException;
import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.TrainingType;
import com.gymcrm.service.AuthenticationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainerServiceImplTest {

    private static final String USERNAME = "Ana.Lopez";
    private static final String PASSWORD = "abcdefghij";
    private static final TrainingType YOGA = new TrainingType(1L, "Yoga");

    @Mock
    private TrainerDao trainerDao;
    @Mock
    private TraineeDao traineeDao;
    @Mock
    private TrainingTypeDao trainingTypeDao;
    @Mock
    private AuthenticationService authenticationService;
    @Mock
    private UserAccountSupport accountSupport;
    @InjectMocks
    private TrainerServiceImpl service;

    @Test
    void create_resolvesTheSpecializationAndSaves() {
        Trainer trainer = TestData.trainer("Ana", "Lopez", new TrainingType(1L, "ignored"));
        when(trainingTypeDao.findById(1L)).thenReturn(Optional.of(YOGA));
        when(trainerDao.save(trainer)).thenReturn(trainer);

        Trainer result = service.create(trainer);

        verify(accountSupport).initializeNewUser(trainer.getUser());
        assertSame(YOGA, result.getSpecialization());
    }

    @Test
    void create_withoutSpecialization_throws() {
        Trainer trainer = TestData.trainer("Ana", "Lopez", null);

        assertThrows(IllegalArgumentException.class, () -> service.create(trainer));
        verify(trainerDao, never()).save(any());
    }

    @Test
    void create_withUnknownSpecialization_throws() {
        Trainer trainer = TestData.trainer("Ana", "Lopez", new TrainingType(99L, "Boxing"));
        when(trainingTypeDao.findById(99L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> service.create(trainer));
        verify(trainerDao, never()).save(any());
    }

    @Test
    void create_withNull_throws() {
        assertThrows(IllegalArgumentException.class, () -> service.create(null));
    }

    @Test
    void create_whenATraineeHasTheSameName_throwsConflict() {
        Trainer trainer = TestData.trainer("Ana", "Lopez", new TrainingType(1L, "ignored"));
        when(trainingTypeDao.findById(1L)).thenReturn(Optional.of(YOGA));
        when(traineeDao.existsByFullName("Ana", "Lopez")).thenReturn(true);

        assertThrows(ProfileConflictException.class, () -> service.create(trainer));
        verify(trainerDao, never()).save(any());
    }

    @Test
    void getByUsername_authenticatesAndReturnsTheTrainer() {
        Trainer trainer = TestData.trainer("Ana", "Lopez", YOGA);
        when(authenticationService.authenticateTrainer(USERNAME, PASSWORD)).thenReturn(trainer);

        assertSame(trainer, service.getByUsername(USERNAME, PASSWORD));
    }

    @Test
    void changePassword_delegatesAndPersists() {
        Trainer trainer = TestData.trainer("Ana", "Lopez", YOGA);
        when(authenticationService.authenticateTrainer(USERNAME, PASSWORD)).thenReturn(trainer);

        service.changePassword(USERNAME, PASSWORD, "newPassword1");

        verify(accountSupport).changePassword(trainer.getUser(), "newPassword1");
        verify(trainerDao).update(trainer);
    }

    @Test
    void update_changesNamesButNotTheSpecialization() {
        Trainer trainer = TestData.trainer("Ana", "Lopez", YOGA);
        Trainer changes = TestData.trainer("Anita", "Gomez", new TrainingType(2L, "Zumba"));
        when(authenticationService.authenticateTrainer(USERNAME, PASSWORD)).thenReturn(trainer);
        when(trainerDao.update(trainer)).thenReturn(trainer);

        Trainer result = service.update(USERNAME, PASSWORD, changes);

        verify(accountSupport).updateNames(trainer.getUser(), changes.getUser());
        assertSame(YOGA, result.getSpecialization());
    }

    @Test
    void update_withNullChanges_throws() {
        when(authenticationService.authenticateTrainer(USERNAME, PASSWORD))
                .thenReturn(TestData.trainer("Ana", "Lopez", YOGA));

        assertThrows(IllegalArgumentException.class, () -> service.update(USERNAME, PASSWORD, null));
    }

    @Test
    void toggleActive_delegatesAndPersists() {
        Trainer trainer = TestData.trainer("Ana", "Lopez", YOGA);
        when(authenticationService.authenticateTrainer(USERNAME, PASSWORD)).thenReturn(trainer);

        service.toggleActive(USERNAME, PASSWORD);

        verify(accountSupport).toggleActive(trainer.getUser());
        verify(trainerDao).update(trainer);
    }

    @Test
    void setActive_delegatesAndPersists() {
        Trainer trainer = TestData.trainer("Ana", "Lopez", YOGA);
        when(authenticationService.authenticateTrainer(USERNAME, PASSWORD)).thenReturn(trainer);

        service.setActive(USERNAME, PASSWORD, false);

        verify(accountSupport).setActive(trainer.getUser(), false);
        verify(trainerDao).update(trainer);
    }

    @Test
    void getAssignedTrainees_authenticatesAndReturnsWhatTheDaoFinds() {
        Trainee juan = TestData.trainee("Juan", "Perez");
        when(authenticationService.authenticateTrainer(USERNAME, PASSWORD))
                .thenReturn(TestData.trainer("Ana", "Lopez", YOGA));
        when(traineeDao.findByTrainerUsername(USERNAME)).thenReturn(List.of(juan));

        assertEquals(List.of(juan), service.getAssignedTrainees(USERNAME, PASSWORD));
    }
}