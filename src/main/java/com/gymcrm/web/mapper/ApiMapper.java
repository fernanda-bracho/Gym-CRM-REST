package com.gymcrm.web.mapper;

import com.gymcrm.model.Trainee;
import com.gymcrm.model.Trainer;
import com.gymcrm.model.Training;
import com.gymcrm.model.TrainingType;
import com.gymcrm.model.User;
import com.gymcrm.web.dto.CredentialsResponse;
import com.gymcrm.web.dto.TraineeProfileResponse;
import com.gymcrm.web.dto.TraineeRegistrationRequest;
import com.gymcrm.web.dto.TraineeSummary;
import com.gymcrm.web.dto.TraineeTrainingResponse;
import com.gymcrm.web.dto.TraineeUpdateRequest;
import com.gymcrm.web.dto.TrainerProfileResponse;
import com.gymcrm.web.dto.TrainerRegistrationRequest;
import com.gymcrm.web.dto.TrainerSummary;
import com.gymcrm.web.dto.TrainerTrainingResponse;
import com.gymcrm.web.dto.TrainerUpdateRequest;
import com.gymcrm.web.dto.TrainingTypeResponse;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

@Component
public class ApiMapper {

    // ---------- request -> model ----------

    public Trainee toTrainee(TraineeRegistrationRequest request) {
        return buildTrainee(request.firstName(), request.lastName(), request.dateOfBirth(), request.address());
    }

    public Trainee toTrainee(TraineeUpdateRequest request) {
        return buildTrainee(request.firstName(), request.lastName(), request.dateOfBirth(), request.address());
    }

    public Trainer toTrainer(TrainerRegistrationRequest request) {
        Trainer trainer = buildTrainer(request.firstName(), request.lastName());
        trainer.setSpecialization(new TrainingType(request.specializationId(), null));
        return trainer;
    }

    public Trainer toTrainer(TrainerUpdateRequest request) {
        return buildTrainer(request.firstName(), request.lastName());
    }

    // ---------- model -> response ----------

    public CredentialsResponse toCredentials(User user) {
        return new CredentialsResponse(user.getUsername(), user.getPassword());
    }

    public TraineeProfileResponse toProfile(Trainee trainee) {
        User user = trainee.getUser();
        return new TraineeProfileResponse(user.getUsername(), user.getFirstName(), user.getLastName(),
                trainee.getDateOfBirth(), trainee.getAddress(), user.isActive(),
                toTrainerSummaries(trainee.getTrainers()));
    }

    public TrainerProfileResponse toProfile(Trainer trainer, Collection<Trainee> trainees) {
        User user = trainer.getUser();
        return new TrainerProfileResponse(user.getUsername(), user.getFirstName(), user.getLastName(),
                toTrainingTypeResponse(trainer.getSpecialization()), user.isActive(),
                toTraineeSummaries(trainees));
    }

    public List<TrainerSummary> toTrainerSummaries(Collection<Trainer> trainers) {
        return trainers.stream()
                .sorted(Comparator.comparing((Trainer trainer) -> trainer.getUser().getUsername()))
                .map(this::toTrainerSummary)
                .toList();
    }

    public List<TraineeSummary> toTraineeSummaries(Collection<Trainee> trainees) {
        return trainees.stream()
                .sorted(Comparator.comparing((Trainee trainee) -> trainee.getUser().getUsername()))
                .map(this::toTraineeSummary)
                .toList();
    }

    public TrainingTypeResponse toTrainingTypeResponse(TrainingType type) {
        return new TrainingTypeResponse(type.getId(), type.getName());
    }

    public List<TrainingTypeResponse> toTrainingTypeResponses(Collection<TrainingType> types) {
        return types.stream().map(this::toTrainingTypeResponse).toList();
    }

    public TraineeTrainingResponse toTraineeTraining(Training training) {
        return new TraineeTrainingResponse(training.getTrainingName(), training.getTrainingDate(),
                training.getTrainingType().getName(), training.getTrainingDuration(),
                fullName(training.getTrainer().getUser()));
    }

    public TrainerTrainingResponse toTrainerTraining(Training training) {
        return new TrainerTrainingResponse(training.getTrainingName(), training.getTrainingDate(),
                training.getTrainingType().getName(), training.getTrainingDuration(),
                fullName(training.getTrainee().getUser()));
    }

    // ---------- helpers ----------

    private TrainerSummary toTrainerSummary(Trainer trainer) {
        User user = trainer.getUser();
        return new TrainerSummary(user.getUsername(), user.getFirstName(), user.getLastName(),
                toTrainingTypeResponse(trainer.getSpecialization()));
    }

    private TraineeSummary toTraineeSummary(Trainee trainee) {
        User user = trainee.getUser();
        return new TraineeSummary(user.getUsername(), user.getFirstName(), user.getLastName());
    }

    private Trainee buildTrainee(String firstName, String lastName, LocalDate dateOfBirth, String address) {
        Trainee trainee = new Trainee();
        trainee.setUser(newUser(firstName, lastName));
        trainee.setDateOfBirth(dateOfBirth);
        trainee.setAddress(address);
        return trainee;
    }

    private Trainer buildTrainer(String firstName, String lastName) {
        Trainer trainer = new Trainer();
        trainer.setUser(newUser(firstName, lastName));
        return trainer;
    }

    private User newUser(String firstName, String lastName) {
        User user = new User();
        user.setFirstName(firstName);
        user.setLastName(lastName);
        return user;
    }

    private String fullName(User user) {
        return user.getFirstName() + " " + user.getLastName();
    }
}