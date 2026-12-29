package com.digitalbank.account;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.digitalbank.account.validator.Iban;

class IbanTest {

    @Test
    void generatesValidAndDistinctIbans() {
        List<String> ibans = IntStream.range(0, 500).mapToObj(i -> Iban.generate(10_000_001L + i)).toList();

        assertThat(ibans).allMatch(Iban::isValid).allMatch(iban -> iban.length() == 27).doesNotHaveDuplicates();
    }

    @ParameterizedTest
    @ValueSource(strings = {"FR1420041010050500013M02606", "DE89370400440532013000", "GB29NWBK60161331926819"})
    void acceptsOfficialExamples(String iban) {
        assertThat(Iban.isValid(iban)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"FR1420041010050500013M02607", "DE89370400440532013001", "FR14", "", "fr1420041010050500013m02606"})
    void rejectsInvalidIbans(String iban) {
        assertThat(Iban.isValid(iban)).isFalse();
    }

    @Test
    void normalizesUserInput() {
        assertThat(Iban.normalize(" de89 3704 0044 0532 0130 00 ")).isEqualTo("DE89370400440532013000");
    }
}
