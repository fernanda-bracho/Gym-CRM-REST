package com.gymcrm.service.impl;

import com.gymcrm.TestData;
import com.gymcrm.model.User;
import com.gymcrm.util.EntityValidator;
import com.gymcrm.util.PasswordGenerator;
import com.gymcrm.util.UsernameGenerator;
import jakarta.validation.Validation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserAccountSupportTest {

    @Mock
    private UsernameGenerator usernameGenerator;
    @Mock
    private PasswordGenerator passwordGenerator;

    private UserAccountSupport support;

    @BeforeEach
    void setUp() {
        support = new UserAccountSupport(usernameGenerator, passwordGenerator,
                new EntityValidator(Validation.buildDefaultValidatorFactory().getValidator()));
    }

    @Test
    void initializeNewUser_generatesCredentialsAndActivates() {
        User user = new User();
        user.setFirstName("John");
        user.setLastName("Smith");
        when(usernameGenerator.generate("John", "Smith")).thenReturn("John.Smith");
        when(passwordGenerator.generate()).thenReturn("abcdefghij");

        support.initializeNewUser(user);

        assertEquals("John.Smith", user.getUsername());
        assertEquals("abcdefghij", user.getPassword());
        assertTrue(user.isActive());
    }

    @Test
    void initializeNewUser_withBlankName_throwsBeforeGeneratingAnything() {
        User user = new User();
        user.setFirstName(" ");
        user.setLastName("Smith");

        assertThrows(IllegalArgumentException.class, () -> support.initializeNewUser(user));
        verifyNoInteractions(usernameGenerator, passwordGenerator);
    }

    @Test
    void initializeNewUser_withNullUser_throws() {
        assertThrows(IllegalArgumentException.class, () -> support.initializeNewUser(null));
    }

    @Test
    void updateNames_copiesNamesAndKeepsUsername() {
        User target = TestData.user("Ana", "Lopez");
        User source = TestData.user("Anita", "Gomez");

        support.updateNames(target, source);

        assertEquals("Anita", target.getFirstName());
        assertEquals("Gomez", target.getLastName());
        assertEquals("Ana.Lopez", target.getUsername());
    }

    @Test
    void updateNames_withInvalidSource_throwsAndLeavesTargetUntouched() {
        User target = TestData.user("Ana", "Lopez");
        User source = TestData.user(" ", "Gomez");

        assertThrows(IllegalArgumentException.class, () -> support.updateNames(target, source));
        assertEquals("Ana", target.getFirstName());
    }

    @Test
    void changePassword_withValidValue_setsIt() {
        User user = TestData.user("Ana", "Lopez");

        support.changePassword(user, "newPassword1");

        assertEquals("newPassword1", user.getPassword());
    }

    @Test
    void changePassword_withBlankOrNull_throws() {
        User user = TestData.user("Ana", "Lopez");

        assertThrows(IllegalArgumentException.class, () -> support.changePassword(user, " "));
        assertThrows(IllegalArgumentException.class, () -> support.changePassword(user, null));
    }

    @Test
    void toggleActive_flipsTheStateEachTime() {
        User user = TestData.user("Ana", "Lopez");

        support.toggleActive(user);
        assertFalse(user.isActive());

        support.toggleActive(user);
        assertTrue(user.isActive());
    }

    @Test
    void setActive_setsTheRequestedState() {
        User user = TestData.user("Ana", "Lopez");

        support.setActive(user, false);
        assertFalse(user.isActive());

        support.setActive(user, false);
        assertFalse(user.isActive());

        support.setActive(user, true);
        assertTrue(user.isActive());
    }
}