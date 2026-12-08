package com.gymcrm.web.security;

import com.gymcrm.web.WebTestSupport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BasicCredentialsTest {

    @Test
    void parse_withValidHeader_returnsUsernameAndPassword() {
        BasicCredentials credentials = BasicCredentials.parse(WebTestSupport.basic("Juan.Perez", "abc:def"));

        assertEquals("Juan.Perez", credentials.username());
        assertEquals("abc:def", credentials.password());
    }

    @Test
    void parse_acceptsTheSchemeInAnyCase() {
        String header = WebTestSupport.basic("Juan.Perez", "pw").replaceFirst("Basic", "basic");

        assertEquals("Juan.Perez", BasicCredentials.parse(header).username());
    }

    @Test
    void parse_withoutHeaderOrWithAnotherScheme_throws() {
        assertThrows(SecurityException.class, () -> BasicCredentials.parse(null));
        assertThrows(SecurityException.class, () -> BasicCredentials.parse("Bearer abc"));
    }

    @Test
    void parse_withInvalidBase64_throws() {
        assertThrows(SecurityException.class, () -> BasicCredentials.parse("Basic !!!"));
    }

    @Test
    void parse_withoutSeparatorOrWithEmptyUsername_throws() {
        String noSeparator = "Basic " + java.util.Base64.getEncoder().encodeToString("nocolon".getBytes());
        String noUsername = "Basic " + java.util.Base64.getEncoder().encodeToString(":pass".getBytes());

        assertThrows(SecurityException.class, () -> BasicCredentials.parse(noSeparator));
        assertThrows(SecurityException.class, () -> BasicCredentials.parse(noUsername));
    }

    @Test
    void passwordFor_whenTheUsernameMatches_returnsThePassword() {
        assertEquals("pw", new BasicCredentials("Juan.Perez", "pw").passwordFor("Juan.Perez"));
    }

    @Test
    void passwordFor_whenTheUsernameDiffers_throws() {
        BasicCredentials credentials = new BasicCredentials("Juan.Perez", "pw");

        assertThrows(SecurityException.class, () -> credentials.passwordFor("Ana.Lopez"));
    }

    @Test
    void toString_doesNotRevealThePassword() {
        assertFalse(new BasicCredentials("Juan.Perez", "topSecret").toString().contains("topSecret"));
    }
}