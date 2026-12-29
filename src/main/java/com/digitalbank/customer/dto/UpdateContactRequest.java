package com.digitalbank.customer.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateContactRequest(
        @NotBlank @Pattern(regexp = "\\+?[0-9 ]{6,20}", message = "numéro de téléphone invalide") String phone,
        @NotBlank @Size(max = 200) String address,
        @NotBlank @Size(max = 100) String city,
        @NotNull @Pattern(regexp = "[A-Z]{2}", message = "code pays ISO à 2 lettres attendu") String country) {
}
