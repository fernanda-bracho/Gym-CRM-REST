package com.gymcrm.web.mapper;

import com.gymcrm.TestData;
import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.Training;
import com.gymcrm.model.TrainingType;
import com.gymcrm.web.dto.CredentialsResponse;
import com.gymcrm.web.dto.TraineeProfileResponse;
import com.gymcrm.web.dto.TraineeRegistrationRequest;
import com.gymcrm.web.dto.TraineeTrainingResponse;
import com.gymcrm.web.dto.TraineeUpdateRequest;
import com.gymcrm.web.dto.TrainerProfileResponse;
import com.gymcrm.web.dto.TrainerRegistrationRequest;
import com.gymcrm.web.dto.TrainerTrainingResponse;
import com.gymcrm.web.dto.TrainerUpdateRequest;
import com.gymcrm.web.dto.TrainingTypeResponse;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ApiMapperTest {

    private static final TrainingType YOGA = new TrainingType(1L, "Yoga");
    private final ApiMapper mapper = new ApiMapper();

    @Test
    void toTrainee_fromRegistration_copiesTheNamesAndProfileData() {
        Trainee trainee = mapper.toTrainee(
                new TraineeRegistrationRequest("Juan", "Perez", LocalDate.of(1995, 3, 15), "Street 1"));

        assertEquals("Juan", trainee.getUser().getFirstName());
        assertEquals("Perez", trainee.getUser().getLastName());
        assertEquals(LocalDate.of(1995, 3, 15), trainee.getDateOfBirth());
        assertEquals("Street 1", trainee.getAddress());
        assertNull(trainee.getUser().getUsername());
    }

    @Test
    void toTrainee_fromUpdate_copiesTheNamesAndProfileData() {
        Trainee trainee = mapper.toTrainee(
                new TraineeUpdateRequest("Juanito", "Perez", LocalDate.of(1990, 1, 2), "Street 2"));

        assertEquals("Juanito", trainee.getUser().getFirstName());
        assertEquals("Street 2", trainee.getAddress());
    }

    @Test
    void toTrainer_fromRegistration_referencesTheSpecializationById() {
        Trainer trainer = mapper.toTrainer(new TrainerRegistrationRequest("Ana", "Lopez", 7L));

        assertEquals("Ana", trainer.getUser().getFirstName());
        assertEquals(7L, trainer.getSpecialization().getId());
    }

    @Test
    void toTrainer_fromUpdate_leavesTheSpecializationEmpty() {
        Trainer trainer = mapper.toTrainer(new TrainerUpdateRequest("Anita", "Gomez"));

        assertEquals("Anita", trainer.getUser().getFirstName());
        assertNull(trainer.getSpecialization());
    }

    @Test
    void toCredentials_exposesUsernameAndPassword() {
        CredentialsResponse response = mapper.toCredentials(TestData.user("Juan", "Perez"));

        assertEquals("Juan.Perez", response.username());
        assertEquals("abcdefghij", response.password());
    }

    @Test
    void toProfile_ofATrainee_listsTheTrainersSortedByUsername() {
        Trainee trainee = TestData.trainee("Juan", "Perez");
        trainee.getTrainers().add(TestData.trainer("Zoe", "Zeta", YOGA));
        trainee.getTrainers().add(TestData.trainer("Ana", "Lopez", YOGA));

        TraineeProfileResponse profile = mapper.toProfile(trainee);

        assertEquals("Juan.Perez", profile.username());
        assertTrue(profile.active());
        assertEquals(2, profile.trainers().size());
        assertEquals("Ana.Lopez", profile.trainers().get(0).username());
        assertEquals("Yoga", profile.trainers().get(0).specialization().name());
    }

    @Test
    void toProfile_ofATrainer_listsTheTraineesSortedByUsername() {
        Trainer trainer = TestData.trainer("Ana", "Lopez", YOGA);
        Trainee zoe = TestData.trainee("Zoe", "Zeta");
        Trainee juan = TestData.trainee("Juan", "Perez");

        TrainerProfileResponse profile = mapper.toProfile(trainer, List.of(zoe, juan));

        assertEquals("Ana.Lopez", profile.username());
        assertEquals(1L, profile.specialization().id());
        assertEquals("Juan.Perez", profile.trainees().get(0).username());
        assertEquals("Zoe.Zeta", profile.trainees().get(1).username());
    }

    @Test
    void toTrainingTypeResponses_mapsIdAndName() {
        List<TrainingTypeResponse> responses = mapper.toTrainingTypeResponses(
                List.of(YOGA, new TrainingType(2L, "Zumba")));

        assertEquals(2, responses.size());
        assertEquals("Zumba", responses.get(1).name());
    }

    @Test
    void toTraineeTraining_showsTheTrainerName() {
        Training training = TestData.training(TestData.trainee("Juan", "Perez"),
                TestData.trainer("Ana", "Lopez", YOGA), YOGA, "Yoga basics", LocalDate.of(2026, 12, 7));

        TraineeTrainingResponse response = mapper.toTraineeTraining(training);

        assertEquals("Yoga basics", response.trainingName());
        assertEquals("Ana Lopez", response.trainerName());
        assertEquals("Yoga", response.trainingType());
        assertEquals(60, response.trainingDuration());
    }

    @Test
    void toTrainerTraining_showsTheTraineeName() {
        Training training = TestData.training(TestData.trainee("Juan", "Perez"),
                TestData.trainer("Ana", "Lopez", YOGA), YOGA, "Yoga basics", LocalDate.of(2026, 12, 7));

        TrainerTrainingResponse response = mapper.toTrainerTraining(training);

        assertEquals("Juan Perez", response.traineeName());
    }
}