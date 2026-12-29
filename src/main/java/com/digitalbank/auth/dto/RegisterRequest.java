package com.digitalbank.auth.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import com.digitalbank.auth.validator.StrongPassword;
import com.digitalbank.customer.validator.Adult;

public record RegisterRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @StrongPassword String password,
        @NotBlank @Size(max = 80) String firstName,
        @NotBlank @Size(max = 80) String lastName,
        @NotBlank @Pattern(regexp = "\\+?[0-9 ]{6,20}", message = "numéro de téléphone invalide") String phone,
        @NotNull @Adult LocalDate birthDate,
        @NotBlank @Size(max = 200) String address,
        @NotBlank @Size(max = 100) String city,
        @NotNull @Pattern(regexp = "[A-Z]{2}", message = "code pays ISO à 2 lettres attendu") String country) {

    @Override
    public String toString() {
        return "RegisterRequest[email=" + email + "]";
    }
}
