package com.gymcrm.web.logging;

import java.util.regex.Pattern;

/** Oculta contraseñas en los textos que se escriben en el log. */
public final class SensitiveDataMasker {

    private static final String MASK = "***";

    /** "password": "valor" en un JSON, para password, oldPassword y newPassword. */
    private static final Pattern JSON_PASSWORD = Pattern.compile(
            "(\"(?:password|oldPassword|newPassword)\"\\s*:\\s*)\"(?:[^\"\\\\]|\\\\.)*\"",
            Pattern.CASE_INSENSITIVE);

    /** password=valor en un query string. */
    private static final Pattern QUERY_PASSWORD = Pattern.compile(
            "((?:password|oldPassword|newPassword)=)[^&\\s]*",
            Pattern.CASE_INSENSITIVE);

    private SensitiveDataMasker() {
    }

    public static String mask(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        String masked = JSON_PASSWORD.matcher(text).replaceAll("$1\"" + MASK + "\"");
        return QUERY_PASSWORD.matcher(masked).replaceAll("$1" + MASK);
    }
}