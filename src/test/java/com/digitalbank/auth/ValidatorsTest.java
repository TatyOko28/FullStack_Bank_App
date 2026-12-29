package com.digitalbank.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.digitalbank.auth.validator.StrongPasswordValidator;
import com.digitalbank.customer.validator.AdultValidator;

class ValidatorsTest {

    @ParameterizedTest
    @CsvSource({"Password123!,true", "motdepasse123!,false", "Password1234,false", "Court1!,false", "PASSWORD123!,false"})
    void checksPasswordStrength(String password, boolean expected) {
        assertThat(new StrongPasswordValidator().isValid(password, null)).isEqualTo(expected);
    }

    @Test
    void requiresAdults() {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        AdultValidator validator = new AdultValidator();

        assertThat(validator.isValid(today.minusYears(18), null)).isTrue();
        assertThat(validator.isValid(today.minusYears(18).plusDays(1), null)).isFalse();
        assertThat(validator.isValid(today.minusYears(130), null)).isFalse();
    }
}
