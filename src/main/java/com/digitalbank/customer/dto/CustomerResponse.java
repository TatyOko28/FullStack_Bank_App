package com.digitalbank.customer.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.digitalbank.customer.enums.KycStatus;

public record CustomerResponse(UUID id, String firstName, String lastName, String email, String phone,
                               LocalDate birthDate, String address, String city, String country,
                               KycStatus kycStatus, String kycComment, Instant createdAt) {
}
