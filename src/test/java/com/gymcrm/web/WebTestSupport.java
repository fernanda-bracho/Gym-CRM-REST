package com.gymcrm.web;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

public final class WebTestSupport {

    /** Misma contraseña que usa TestData. */
    public static final String PASSWORD = "abcdefghij";

    private WebTestSupport() {
    }

    public static String basic(String username, String password) {
        String raw = username + ":" + password;
        return "Basic " + Base64.getEncoder().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }
}