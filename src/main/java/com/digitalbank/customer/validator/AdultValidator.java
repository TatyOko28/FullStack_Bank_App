package com.digitalbank.customer.validator;

import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneOffset;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class AdultValidator implements ConstraintValidator<Adult, LocalDate> {

    @Override
    public boolean isValid(LocalDate birthDate, ConstraintValidatorContext context) {
        if (birthDate == null) {
            return true; // @NotNull s'en charge
        }
        int age = Period.between(birthDate, LocalDate.now(ZoneOffset.UTC)).getYears();
        return age >= 18 && age <= 120;
    }
}
