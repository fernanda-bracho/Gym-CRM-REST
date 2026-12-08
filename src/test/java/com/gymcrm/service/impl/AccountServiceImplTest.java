package com.gymcrm.service.impl;

import com.gymcrm.service.AuthenticationService;
import com.gymcrm.service.TraineeService;
import com.gymcrm.service.TrainerService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceImplTest {

    @Mock
    private AuthenticationService authenticationService;
    @Mock
    private TraineeService traineeService;
    @Mock
    private TrainerService trainerService;
    @InjectMocks
    private AccountServiceImpl service;

    @Test
    void login_asTrainee_succeeds() {
        when(authenticationService.matchesTrainee("user", "pass")).thenReturn(true);

        assertDoesNotThrow(() -> service.login("user", "pass"));
    }

    @Test
    void login_asTrainer_succeeds() {
        when(authenticationService.matchesTrainer("user", "pass")).thenReturn(true);

        assertDoesNotThrow(() -> service.login("user", "pass"));
    }

    @Test
    void login_withBadCredentials_throwsSecurityException() {
        assertThrows(SecurityException.class, () -> service.login("user", "bad"));
    }

    @Test
    void changePassword_forATrainee_delegatesToTheTraineeService() {
        when(authenticationService.matchesTrainee("user", "old")).thenReturn(true);

        service.changePassword("user", "old", "new");

        verify(traineeService).changePassword("user", "old", "new");
        verifyNoInteractions(trainerService);
    }

    @Test
    void changePassword_forATrainer_delegatesToTheTrainerService() {
        when(authenticationService.matchesTrainer("user", "old")).thenReturn(true);

        service.changePassword("user", "old", "new");

        verify(trainerService).changePassword("user", "old", "new");
        verifyNoInteractions(traineeService);
    }

    @Test
    void changePassword_withBadCredentials_throwsAndChangesNothing() {
        assertThrows(SecurityException.class, () -> service.changePassword("user", "bad", "new"));
        verifyNoInteractions(traineeService, trainerService);
    }
}