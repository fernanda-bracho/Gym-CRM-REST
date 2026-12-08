package com.gymcrm.web.security;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/** Usuario y contraseña leídos del header Authorization: Basic. */
public record BasicCredentials(String username, String password) {

    private static final String PREFIX = "Basic ";

    public static BasicCredentials parse(String authorizationHeader) {
        if (authorizationHeader == null
                || !authorizationHeader.regionMatches(true, 0, PREFIX, 0, PREFIX.length())) {
            throw new SecurityException("Missing or malformed Authorization header");
        }
        String decoded;
        try {
            byte[] bytes = Base64.getDecoder().decode(authorizationHeader.substring(PREFIX.length()).trim());
            decoded = new String(bytes, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            throw new SecurityException("Malformed Authorization header");
        }
        int separator = decoded.indexOf(':');
        if (separator <= 0) {
            throw new SecurityException("Malformed Authorization header");
        }
        return new BasicCredentials(decoded.substring(0, separator), decoded.substring(separator + 1));
    }

    /** Devuelve la contraseña solo si el usuario autenticado es el dueño del perfil pedido en la ruta. */
    public String passwordFor(String pathUsername) {
        if (!username.equals(pathUsername)) {
            throw new SecurityException("Authenticated user does not match the requested profile");
        }
        return password;
    }

    @Override
    public String toString() {
        return "BasicCredentials[username=" + username + ", password=***]";
    }
}