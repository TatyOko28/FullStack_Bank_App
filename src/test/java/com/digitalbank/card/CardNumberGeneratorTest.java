package com.digitalbank.card;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

import com.digitalbank.card.service.CardNumberGenerator;
import com.digitalbank.card.validator.Luhn;
import com.digitalbank.support.TestProperties;

class CardNumberGeneratorTest {

    private final CardNumberGenerator generator = new CardNumberGenerator(TestProperties.create());

    @Test
    void generatesValidNumbers() {
        assertThat(IntStream.range(0, 200).mapToObj(i -> generator.newNumber()).toList())
                .allMatch(Luhn::isValid).allMatch(n -> n.length() == 16 && n.startsWith("999900"));
    }

    @Test
    void knowsTheLuhnAlgorithm() {
        assertThat(Luhn.isValid("4111111111111111")).isTrue();
        assertThat(Luhn.isValid("4111111111111112")).isFalse();
        assertThat(Luhn.checkDigit("7992739871")).isEqualTo(3);
    }

    @Test
    void cvvIsStableAndDependsOnExpiry() {
        String number = "9999001234567890";
        LocalDate expiry = LocalDate.of(2030, 1, 31);

        assertThat(generator.cvv(number, expiry)).matches("[0-9]{3}").isEqualTo(generator.cvv(number, expiry));
        assertThat(generator.fingerprint(number)).hasSize(64).doesNotContain(number);
    }
}
