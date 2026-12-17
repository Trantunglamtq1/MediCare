package com.medicare.identity.domain;

import java.util.Locale;
import java.util.regex.Pattern;

public final class Credentials {
    private static final Pattern EMAIL = Pattern.compile("[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?)+");
    private Credentials() {}
    public static String email(String value) {
        if (value == null) throw new IdentityFailure("INVALID_INPUT");
        String email = value.trim().toLowerCase(Locale.ROOT);
        if (email.length() > 254 || !EMAIL.matcher(email).matches()) throw new IdentityFailure("INVALID_INPUT");
        return email;
    }
    public static String name(String value) {
        if (value == null || value.trim().isEmpty() || value.trim().length() > 120)
            throw new IdentityFailure("INVALID_INPUT");
        return value.trim();
    }
    public static void password(String value, boolean registration) {
        if (value == null || value.length() < (registration ? 12 : 1) || value.length() > 128)
            throw new IdentityFailure("INVALID_INPUT");
    }
}
