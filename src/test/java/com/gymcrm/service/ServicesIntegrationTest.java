package com.gymcrm.service;

import com.gymcrm.dao.TrainingTypeDao;
import com.gymcrm.exception.ProfileConflictException;
import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.Training;
import com.gymcrm.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class ServicesIntegrationTest {

    @Autowired
    private TraineeService traineeService;
    @Autowired
    private TrainerService trainerService;
    @Autowired
    private TrainingService trainingService;
    @Autowired
    private AuthenticationService authenticationService;
    @Autowired
    private TrainingTypeDao trainingTypeDao;

    private Trainee newTrainee(String firstName, String lastName) {
        User user = new User();
        user.setFirstName(firstName);
        user.setLastName(lastName);
        Trainee trainee = new Trainee();
        trainee.setUser(user);
        return traineeService.create(trainee);
    }

    private Trainer newTrainer(String firstName, String lastName, String type) {
        User user = new User();
        user.setFirstName(firstName);
        user.setLastName(lastName);
        Trainer trainer = new Trainer();
        trainer.setUser(user);
        trainer.setSpecialization(trainingTypeDao.findByName(type).orElseThrow());
        return trainerService.create(trainer);
    }

    @Test
    void createTrainee_generatesUsernamePasswordAndActivates() {
        Trainee trainee = newTrainee("Juan", "Perez");

        assertEquals("Juan.Perez", trainee.getUser().getUsername());
        assertEquals(10, trainee.getUser().getPassword().length());
        assertTrue(trainee.getUser().isActive());
    }

    @Test
    void createTrainees_withSameName_addsSerial() {
        newTrainee("Juan", "Perez");

        assertEquals("Juan.Perez1", newTrainee("Juan", "Perez").getUser().getUsername());
        assertEquals("Juan.Perez2", newTrainee("Juan", "Perez").getUser().getUsername());
    }

    @Test
    void createTrainer_withTheNameOfAnExistingTrainee_isRejected() {
        newTrainee("Juan", "Perez");

        assertThrows(ProfileConflictException.class, () -> newTrainer("Juan", "Perez", "Yoga"));
    }

    @Test
    void createTrainee_withBlankName_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class, () -> newTrainee(" ", "Perez"));
    }

    @Test
    void createTrainer_withoutSpecialization_throwsIllegalArgument() {
        User user = new User();
        user.setFirstName("Ana");
        user.setLastName("Lopez");
        Trainer trainer = new Trainer();
        trainer.setUser(user);

        assertThrows(IllegalArgumentException.class, () -> trainerService.create(trainer));
    }

    @Test
    void authenticate_withWrongPassword_failsAndMatchesReturnsFalse() {
        Trainee trainee = newTrainee("Juan", "Perez");
        String username = trainee.getUser().getUsername();

        assertThrows(SecurityException.class, () -> authenticationService.authenticateTrainee(username, "wrong"));
        assertFalse(authenticationService.matchesTrainee(username, "wrong"));
        assertTrue(authenticationService.matchesTrainee(username, trainee.getUser().getPassword()));
        assertFalse(authenticationService.matchesTrainer(username, trainee.getUser().getPassword()));
    }

    @Test
    void changePassword_requiresOldOneAndEnablesTheNewOne() {
        Trainee trainee = newTrainee("Juan", "Perez");
        String username = trainee.getUser().getUsername();
        String oldPassword = trainee.getUser().getPassword();

        traineeService.changePassword(username, oldPassword, "newPassword1");

        assertThrows(SecurityException.class, () -> traineeService.getByUsername(username, oldPassword));
        assertEquals(username, traineeService.getByUsername(username, "newPassword1").getUser().getUsername());
    }

    @Test
    void toggleActive_isNotIdempotent() {
        Trainer trainer = newTrainer("Ana", "Lopez", "Yoga");
        String username = trainer.getUser().getUsername();
        String password = trainer.getUser().getPassword();

        trainerService.toggleActive(username, password);
        assertFalse(trainerService.getByUsername(username, password).getUser().isActive());

        trainerService.toggleActive(username, password);
        assertTrue(trainerService.getByUsername(username, password).getUser().isActive());
    }

    @Test
    void setActive_setsTheRequestedState() {
        Trainee trainee = newTrainee("Juan", "Perez");
        String username = trainee.getUser().getUsername();
        String password = trainee.getUser().getPassword();

        traineeService.setActive(username, password, false);
        traineeService.setActive(username, password, false);

        assertFalse(traineeService.getByUsername(username, password).getUser().isActive());
    }

    @Test
    void update_changesNamesButKeepsUsernameAndSpecialization() {
        Trainer trainer = newTrainer("Ana", "Lopez", "Yoga");
        String username = trainer.getUser().getUsername();
        User newData = new User();
        newData.setFirstName("Anita");
        newData.setLastName("Gomez");
        Trainer changes = new Trainer();
        changes.setUser(newData);
        changes.setSpecialization(trainingTypeDao.findByName("Zumba").orElseThrow());

        Trainer updated = trainerService.update(username, trainer.getUser().getPassword(), changes);

        assertEquals("Anita", updated.getUser().getFirstName());
        assertEquals(username, updated.getUser().getUsername());
        assertEquals("Yoga", updated.getSpecialization().getName());
    }

    @Test
    void addTraining_thenQueryByCriteriaFromBothSides() {
        Trainee juan = newTrainee("Juan", "Perez");
        Trainer ana = newTrainer("Ana", "Lopez", "Yoga");
        String juanUser = juan.getUser().getUsername();
        String anaUser = ana.getUser().getUsername();

        trainingService.addTraining(juanUser, juan.getUser().getPassword(), juanUser, anaUser,
                "Yoga basics", LocalDate.of(2026, 12, 5), 60);

        List<Training> forTrainee = trainingService.getTraineeTrainings(
                juanUser, juan.getUser().getPassword(), null, null, "Ana", "Yoga");
        List<Training> forTrainer = trainingService.getTrainerTrainings(
                anaUser, ana.getUser().getPassword(), null, null, "juan");

        assertEquals(1, forTrainee.size());
        assertEquals("Yoga", forTrainee.get(0).getTrainingType().getName());
        assertEquals(1, forTrainer.size());
    }

    @Test
    void addTraining_byAnUnrelatedUser_isRejected() {
        Trainee juan = newTrainee("Juan", "Perez");
        Trainee carlos = newTrainee("Carlos", "Bracho");
        Trainer ana = newTrainer("Ana", "Lopez", "Yoga");

        assertThrows(SecurityException.class, () -> trainingService.addTraining(
                carlos.getUser().getUsername(), carlos.getUser().getPassword(),
                juan.getUser().getUsername(), ana.getUser().getUsername(),
                "Yoga basics", LocalDate.of(2026, 12, 5), 60));
    }

    @Test
    void unassignedTrainers_shrinkAfterUpdatingTheTraineeTrainers() {
        Trainee juan = newTrainee("Juan", "Perez");
        Trainer ana = newTrainer("Ana", "Lopez", "Yoga");
        newTrainer("Luis", "Ramirez", "Fitness");
        String username = juan.getUser().getUsername();
        String password = juan.getUser().getPassword();

        assertEquals(2, traineeService.getUnassignedActiveTrainers(username, password).size());

        Set<Trainer> assigned = traineeService.updateTrainers(username, password, Set.of(ana.getUser().getUsername()));

        assertEquals(1, assigned.size());
        List<Trainer> unassigned = traineeService.getUnassignedActiveTrainers(username, password);
        assertEquals(1, unassigned.size());
        assertEquals("Luis.Ramirez", unassigned.get(0).getUser().getUsername());
    }

    @Test
    void updateTrainers_withUnknownTrainer_throwsIllegalArgument() {
        Trainee juan = newTrainee("Juan", "Perez");

        assertThrows(IllegalArgumentException.class, () -> traineeService.updateTrainers(
                juan.getUser().getUsername(), juan.getUser().getPassword(), Set.of("Nobody.Here")));
    }

    @Test
    void deleteTrainee_removesTheProfileAndItsTrainings() {
        Trainee juan = newTrainee("Juan", "Perez");
        Trainer ana = newTrainer("Ana", "Lopez", "Yoga");
        String juanUser = juan.getUser().getUsername();
        String juanPass = juan.getUser().getPassword();
        trainingService.addTraining(juanUser, juanPass, juanUser, ana.getUser().getUsername(),
                "Yoga basics", LocalDate.of(2026, 12, 5), 60);

        traineeService.deleteByUsername(juanUser, juanPass);

        assertThrows(SecurityException.class, () -> authenticationService.authenticateTrainee(juanUser, juanPass));
        assertTrue(trainingService.getTrainerTrainings(
                ana.getUser().getUsername(), ana.getUser().getPassword(), null, null, null).isEmpty());
    }
}