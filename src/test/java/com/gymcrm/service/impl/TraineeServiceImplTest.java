package com.gymcrm.service.impl;

import com.gymcrm.TestData;
import com.gymcrm.dao.TraineeDao;
import com.gymcrm.dao.TrainerDao;
import com.gymcrm.exception.ProfileConflictException;
import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.TrainingType;
import com.gymcrm.service.AuthenticationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TraineeServiceImplTest {

    private static final String USERNAME = "Juan.Perez";
    private static final String PASSWORD = "abcdefghij";
    private static final TrainingType YOGA = new TrainingType(1L, "Yoga");

    @Mock
    private TraineeDao traineeDao;
    @Mock
    private TrainerDao trainerDao;
    @Mock
    private AuthenticationService authenticationService;
    @Mock
    private UserAccountSupport accountSupport;
    @InjectMocks
    private TraineeServiceImpl service;

    private Trainee trainee;

    @BeforeEach
    void setUp() {
        trainee = TestData.trainee("Juan", "Perez");
    }

    @Test
    void create_initializesTheUserAndSaves() {
        when(traineeDao.save(trainee)).thenReturn(trainee);

        Trainee result = service.create(trainee);

        verify(accountSupport).initializeNewUser(trainee.getUser());
        assertSame(trainee, result);
    }

    @Test
    void create_withNull_throws() {
        assertThrows(IllegalArgumentException.class, () -> service.create(null));
        verify(traineeDao, never()).save(any());
    }

    @Test
    void create_whenATrainerHasTheSameName_throwsConflict() {
        when(trainerDao.existsByFullName("Juan", "Perez")).thenReturn(true);

        assertThrows(ProfileConflictException.class, () -> service.create(trainee));
        verify(traineeDao, never()).save(any());
    }

    @Test
    void getByUsername_authenticatesAndReturnsTheTrainee() {
        when(authenticationService.authenticateTrainee(USERNAME, PASSWORD)).thenReturn(trainee);

        assertSame(trainee, service.getByUsername(USERNAME, PASSWORD));
    }

    @Test
    void getByUsername_withBadCredentials_propagatesSecurityException() {
        when(authenticationService.authenticateTrainee(USERNAME, "bad")).thenThrow(new SecurityException("x"));

        assertThrows(SecurityException.class, () -> service.getByUsername(USERNAME, "bad"));
    }

    @Test
    void changePassword_delegatesAndPersists() {
        when(authenticationService.authenticateTrainee(USERNAME, PASSWORD)).thenReturn(trainee);

        service.changePassword(USERNAME, PASSWORD, "newPassword1");

        verify(accountSupport).changePassword(trainee.getUser(), "newPassword1");
        verify(traineeDao).update(trainee);
    }

    @Test
    void update_copiesProfileDataAndPersists() {
        Trainee changes = TestData.trainee("Juanito", "Perez");
        changes.setAddress("New street 1");
        changes.setDateOfBirth(LocalDate.of(1995, 3, 15));
        when(authenticationService.authenticateTrainee(USERNAME, PASSWORD)).thenReturn(trainee);
        when(traineeDao.update(trainee)).thenReturn(trainee);

        Trainee result = service.update(USERNAME, PASSWORD, changes);

        verify(accountSupport).updateNames(trainee.getUser(), changes.getUser());
        assertEquals("New street 1", result.getAddress());
        assertEquals(LocalDate.of(1995, 3, 15), result.getDateOfBirth());
    }

    @Test
    void update_withNullChanges_throws() {
        when(authenticationService.authenticateTrainee(USERNAME, PASSWORD)).thenReturn(trainee);

        assertThrows(IllegalArgumentException.class, () -> service.update(USERNAME, PASSWORD, null));
    }

    @Test
    void toggleActive_delegatesAndPersists() {
        when(authenticationService.authenticateTrainee(USERNAME, PASSWORD)).thenReturn(trainee);

        service.toggleActive(USERNAME, PASSWORD);

        verify(accountSupport).toggleActive(trainee.getUser());
        verify(traineeDao).update(trainee);
    }

    @Test
    void setActive_delegatesAndPersists() {
        when(authenticationService.authenticateTrainee(USERNAME, PASSWORD)).thenReturn(trainee);

        service.setActive(USERNAME, PASSWORD, false);

        verify(accountSupport).setActive(trainee.getUser(), false);
        verify(traineeDao).update(trainee);
    }

    @Test
    void deleteByUsername_deletesTheAuthenticatedTrainee() {
        when(authenticationService.authenticateTrainee(USERNAME, PASSWORD)).thenReturn(trainee);

        service.deleteByUsername(USERNAME, PASSWORD);

        verify(traineeDao).delete(trainee);
    }

    @Test
    void deleteByUsername_withBadCredentials_neverDeletes() {
        when(authenticationService.authenticateTrainee(USERNAME, "bad")).thenThrow(new SecurityException("x"));

        assertThrows(SecurityException.class, () -> service.deleteByUsername(USERNAME, "bad"));
        verify(traineeDao, never()).delete(any());
    }

    @Test
    void getUnassignedActiveTrainers_returnsWhatTheDaoFinds() {
        Trainer luis = TestData.trainer("Luis", "Ramirez", YOGA);
        when(authenticationService.authenticateTrainee(USERNAME, PASSWORD)).thenReturn(trainee);
        when(trainerDao.findActiveNotAssignedToTrainee(USERNAME)).thenReturn(List.of(luis));

        assertEquals(List.of(luis), service.getUnassignedActiveTrainers(USERNAME, PASSWORD));
    }

    @Test
    void updateTrainers_replacesTheWholeList() {
        Trainer old = TestData.trainer("Luis", "Ramirez", YOGA);
        Trainer ana = TestData.trainer("Ana", "Lopez", YOGA);
        trainee.getTrainers().add(old);
        when(authenticationService.authenticateTrainee(USERNAME, PASSWORD)).thenReturn(trainee);
        when(trainerDao.findByUsername("Ana.Lopez")).thenReturn(Optional.of(ana));

        Set<Trainer> result = service.updateTrainers(USERNAME, PASSWORD, Set.of("Ana.Lopez"));

        assertEquals(Set.of(ana), result);
        verify(traineeDao).update(trainee);
    }

    @Test
    void updateTrainers_withUnknownTrainer_throws() {
        when(authenticationService.authenticateTrainee(USERNAME, PASSWORD)).thenReturn(trainee);
        when(trainerDao.findByUsername("Nobody.Here")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> service.updateTrainers(USERNAME, PASSWORD, Set.of("Nobody.Here")));
        verify(traineeDao, never()).update(any());
    }

    @Test
    void updateTrainers_withNullList_throws() {
        when(authenticationService.authenticateTrainee(USERNAME, PASSWORD)).thenReturn(trainee);

        assertThrows(IllegalArgumentException.class, () -> service.updateTrainers(USERNAME, PASSWORD, null));
    }
}