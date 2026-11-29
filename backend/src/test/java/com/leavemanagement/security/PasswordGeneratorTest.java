package com.leavemanagement.security;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class PasswordGeneratorTest {

    private static final Pattern ALLOWED =
        Pattern.compile("^[ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%]{16}$");

    @Test
    void generatesSixteenCharacterPasswordsFromSafeAlphabet() {
        String password = PasswordGenerator.temporaryPassword();

        assertThat(password).hasSize(16);
        assertThat(ALLOWED.matcher(password).matches()).isTrue();
    }

    @Test
    void doesNotRepeatTemporaryPasswords() {
        Set<String> generated = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            generated.add(PasswordGenerator.temporaryPassword());
        }
        assertThat(generated).hasSize(200);
    }
}
