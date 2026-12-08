package com.gymcrm.service.impl;

import com.gymcrm.model.User;
import com.gymcrm.util.EntityValidator;
import com.gymcrm.util.PasswordGenerator;
import com.gymcrm.util.UsernameGenerator;
import org.springframework.stereotype.Component;

@Component
public class UserAccountSupport {

    private final UsernameGenerator usernameGenerator;
    private final PasswordGenerator passwordGenerator;
    private final EntityValidator entityValidator;

    public UserAccountSupport(UsernameGenerator usernameGenerator, PasswordGenerator passwordGenerator,
                              EntityValidator entityValidator) {
        this.usernameGenerator = usernameGenerator;
        this.passwordGenerator = passwordGenerator;
        this.entityValidator = entityValidator;
    }

    /** Valida nombre y apellido, genera username y password y activa el usuario. */
    public void initializeNewUser(User user) {
        requireUser(user);
        entityValidator.validateProperties(user, "firstName", "lastName");
        user.setUsername(usernameGenerator.generate(user.getFirstName(), user.getLastName()));
        user.setPassword(passwordGenerator.generate());
        user.setActive(true);
    }

    /** Copia nombre y apellido de {@code source} a {@code target}. El username nunca cambia. */
    public void updateNames(User target, User source) {
        requireUser(source);
        entityValidator.validateProperties(source, "firstName", "lastName");
        target.setFirstName(source.getFirstName());
        target.setLastName(source.getLastName());
    }

    public void changePassword(User user, String newPassword) {
        if (newPassword == null || newPassword.isBlank()) {
            throw new IllegalArgumentException("New password is required");
        }
        user.setPassword(newPassword);
    }

    public void toggleActive(User user) {
        user.setActive(!user.isActive());
    }

    public void setActive(User user, boolean active) {
        user.setActive(active);
    }

    private void requireUser(User user) {
        if (user == null) {
            throw new IllegalArgumentException("User data is required");
        }
    }
}