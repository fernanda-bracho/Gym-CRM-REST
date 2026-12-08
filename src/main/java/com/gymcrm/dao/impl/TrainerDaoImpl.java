package com.gymcrm.dao.impl;

import com.gymcrm.dao.TrainerDao;
import com.gymcrm.model.Trainer;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class TrainerDaoImpl extends AbstractDao<Trainer, Long> implements TrainerDao {

    private static final String NOT_ASSIGNED_QUERY = """
            select t from Trainer t
            where t.user.active = true
              and t.id not in (
                  select tr.id from Trainee te join te.trainers tr
                  where te.user.username = :traineeUsername)
            """;

    public TrainerDaoImpl() {
        super(Trainer.class);
    }

    @Override
    public Optional<Trainer> findByUsername(String username) {
        log.debug("Looking for Trainer by username");
        List<Trainer> result = entityManager
                .createQuery("select t from Trainer t where t.user.username = :username", Trainer.class)
                .setParameter("username", username)
                .getResultList();
        return result.stream().findFirst();
    }

    @Override
    public boolean existsByFullName(String firstName, String lastName) {
        log.debug("Checking whether a Trainer with the given full name exists");
        Long count = entityManager.createQuery(
                        "select count(t) from Trainer t "
                                + "where lower(t.user.firstName) = :firstName and lower(t.user.lastName) = :lastName",
                        Long.class)
                .setParameter("firstName", firstName.toLowerCase())
                .setParameter("lastName", lastName.toLowerCase())
                .getSingleResult();
        return count > 0;
    }

    @Override
    public List<Trainer> findActiveNotAssignedToTrainee(String traineeUsername) {
        log.debug("Looking for active Trainers not assigned to a Trainee");
        return entityManager
                .createQuery(NOT_ASSIGNED_QUERY, Trainer.class)
                .setParameter("traineeUsername", traineeUsername)
                .getResultList();
    }
}