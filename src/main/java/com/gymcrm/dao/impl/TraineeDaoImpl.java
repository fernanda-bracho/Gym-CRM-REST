package com.gymcrm.dao.impl;

import com.gymcrm.dao.TraineeDao;
import com.gymcrm.model.Trainee;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class TraineeDaoImpl extends AbstractDao<Trainee, Long> implements TraineeDao {

    public TraineeDaoImpl() {
        super(Trainee.class);
    }

    @Override
    public Optional<Trainee> findByUsername(String username) {
        log.debug("Looking for Trainee by username");
        List<Trainee> result = entityManager
                .createQuery("select t from Trainee t where t.user.username = :username", Trainee.class)
                .setParameter("username", username)
                .getResultList();
        return result.stream().findFirst();
    }

    @Override
    public boolean existsByFullName(String firstName, String lastName) {
        log.debug("Checking whether a Trainee with the given full name exists");
        Long count = entityManager.createQuery(
                        "select count(t) from Trainee t "
                                + "where lower(t.user.firstName) = :firstName and lower(t.user.lastName) = :lastName",
                        Long.class)
                .setParameter("firstName", firstName.toLowerCase())
                .setParameter("lastName", lastName.toLowerCase())
                .getSingleResult();
        return count > 0;
    }

    @Override
    public List<Trainee> findByTrainerUsername(String trainerUsername) {
        log.debug("Looking for Trainees assigned to a Trainer");
        return entityManager
                .createQuery("select t from Trainee t join t.trainers tr where tr.user.username = :username",
                        Trainee.class)
                .setParameter("username", trainerUsername)
                .getResultList();
    }
}