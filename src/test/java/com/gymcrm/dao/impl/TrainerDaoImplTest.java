package com.gymcrm.dao.impl;

import com.gymcrm.TestData;
import com.gymcrm.dao.TraineeDao;
import com.gymcrm.dao.TrainerDao;
import com.gymcrm.dao.TrainingTypeDao;
import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.TrainingType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class TrainerDaoImplTest {

    @Autowired
    private TraineeDao traineeDao;
    @Autowired
    private TrainerDao trainerDao;
    @Autowired
    private TrainingTypeDao trainingTypeDao;

    private TrainingType type(String name) {
        return trainingTypeDao.findByName(name).orElseThrow();
    }

    @Test
    void save_assignsIdAndPersistsItsUser() {
        Trainer trainer = trainerDao.save(TestData.trainer("Ana", "Lopez", type("Yoga")));

        assertNotNull(trainer.getId());
        assertNotNull(trainer.getUser().getId());
    }

    @Test
    void findByUsername_whenExists_returnsTrainer() {
        Trainer saved = trainerDao.save(TestData.trainer("Ana", "Lopez", type("Yoga")));

        assertEquals(saved.getId(), trainerDao.findByUsername("Ana.Lopez").orElseThrow().getId());
    }

    @Test
    void findByUsername_whenMissing_returnsEmpty() {
        assertTrue(trainerDao.findByUsername("Nobody.Here").isEmpty());
    }

    @Test
    void existsByFullName_ignoresCase() {
        trainerDao.save(TestData.trainer("Ana", "Lopez", type("Yoga")));

        assertTrue(trainerDao.existsByFullName("ANA", "lopez"));
        assertFalse(trainerDao.existsByFullName("Ana", "Perez"));
    }

    @Test
    void update_persistsTheChangedSpecialization() {
        Trainer trainer = trainerDao.save(TestData.trainer("Ana", "Lopez", type("Yoga")));
        trainer.setSpecialization(type("Zumba"));

        Trainer updated = trainerDao.update(trainer);

        assertEquals("Zumba", updated.getSpecialization().getName());
    }

    @Test
    void findActiveNotAssignedToTrainee_returnsOnlyActiveUnassignedTrainers() {
        Trainee juan = traineeDao.save(TestData.trainee("Juan", "Perez"));
        Trainer assigned = trainerDao.save(TestData.trainer("Ana", "Lopez", type("Yoga")));
        trainerDao.save(TestData.trainer("Luis", "Ramirez", type("Fitness")));
        Trainer inactive = TestData.trainer("Eva", "Diaz", type("Yoga"));
        inactive.getUser().setActive(false);
        trainerDao.save(inactive);
        juan.getTrainers().add(assigned);

        List<Trainer> result = trainerDao.findActiveNotAssignedToTrainee("Juan.Perez");

        assertEquals(1, result.size());
        assertEquals("Luis.Ramirez", result.get(0).getUser().getUsername());
    }


}