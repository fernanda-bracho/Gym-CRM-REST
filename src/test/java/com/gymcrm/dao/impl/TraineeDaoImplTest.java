package com.gymcrm.dao.impl;

import com.gymcrm.TestData;
import com.gymcrm.dao.TraineeDao;
import com.gymcrm.dao.TrainerDao;
import com.gymcrm.dao.TrainingDao;
import com.gymcrm.dao.TrainingTypeDao;
import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.TrainingType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class TraineeDaoImplTest {

    @Autowired
    private TraineeDao traineeDao;
    @Autowired
    private TrainerDao trainerDao;
    @Autowired
    private TrainingDao trainingDao;
    @Autowired
    private TrainingTypeDao trainingTypeDao;

    @PersistenceContext
    private EntityManager em;

    @Test
    void save_assignsIdAndPersistsItsUser() {
        Trainee trainee = traineeDao.save(TestData.trainee("Juan", "Perez"));

        assertNotNull(trainee.getId());
        assertNotNull(trainee.getUser().getId());
    }

    @Test
    void findById_whenExists_returnsTrainee() {
        Trainee saved = traineeDao.save(TestData.trainee("Juan", "Perez"));

        assertTrue(traineeDao.findById(saved.getId()).isPresent());
    }

    @Test
    void findById_whenMissing_returnsEmpty() {
        assertTrue(traineeDao.findById(999_999L).isEmpty());
    }

    @Test
    void findByUsername_whenExists_returnsTrainee() {
        Trainee saved = traineeDao.save(TestData.trainee("Juan", "Perez"));

        assertEquals(saved.getId(), traineeDao.findByUsername("Juan.Perez").orElseThrow().getId());
    }

    @Test
    void findByUsername_whenMissing_returnsEmpty() {
        assertTrue(traineeDao.findByUsername("Nobody.Here").isEmpty());
    }

    @Test
    void existsByFullName_ignoresCase() {
        traineeDao.save(TestData.trainee("Juan", "Perez"));

        assertTrue(traineeDao.existsByFullName("JUAN", "perez"));
        assertFalse(traineeDao.existsByFullName("Juan", "Lopez"));
    }

    @Test
    void findAll_returnsAllSavedTrainees() {
        traineeDao.save(TestData.trainee("Juan", "Perez"));
        traineeDao.save(TestData.trainee("Carlos", "Bracho"));

        assertEquals(2, traineeDao.findAll().size());
    }

    @Test
    void update_persistsTheChanges() {
        Trainee trainee = traineeDao.save(TestData.trainee("Juan", "Perez"));
        trainee.setAddress("New street 1");

        traineeDao.update(trainee);
        em.flush();
        em.clear();

        assertEquals("New street 1", traineeDao.findById(trainee.getId()).orElseThrow().getAddress());
    }

    @Test
    void delete_removesTheTraineeItsUserAndItsTrainings() {
        TrainingType yoga = trainingTypeDao.findByName("Yoga").orElseThrow();
        Trainee trainee = traineeDao.save(TestData.trainee("Juan", "Perez"));
        Trainer trainer = trainerDao.save(TestData.trainer("Ana", "Lopez", yoga));
        trainingDao.save(TestData.training(trainee, trainer, yoga, "Yoga basics", LocalDate.of(2026, 12, 1)));
        em.flush();
        em.clear();

        traineeDao.delete(traineeDao.findById(trainee.getId()).orElseThrow());
        em.flush();
        em.clear();

        assertTrue(traineeDao.findById(trainee.getId()).isEmpty());
        assertEquals(0L, em.createQuery("select count(t) from Training t", Long.class).getSingleResult());
        assertEquals(0L, em.createQuery("select count(u) from User u where u.username = 'Juan.Perez'", Long.class)
                .getSingleResult());
        assertTrue(trainerDao.findById(trainer.getId()).isPresent());
    }

    @Test
    void findByTrainerUsername_returnsOnlyTheTraineesAssignedToThatTrainer() {
        TrainingType yoga = trainingTypeDao.findByName("Yoga").orElseThrow();
        Trainer ana = trainerDao.save(TestData.trainer("Ana", "Lopez", yoga));
        Trainee juan = traineeDao.save(TestData.trainee("Juan", "Perez"));
        traineeDao.save(TestData.trainee("Carlos", "Bracho"));
        juan.getTrainers().add(ana);
        em.flush();

        List<Trainee> result = traineeDao.findByTrainerUsername("Ana.Lopez");

        assertEquals(1, result.size());
        assertEquals("Juan.Perez", result.get(0).getUser().getUsername());
    }


}