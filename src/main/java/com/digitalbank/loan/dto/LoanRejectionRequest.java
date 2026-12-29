package com.digitalbank.loan.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoanRejectionRequest(@NotBlank @Size(max = 300) String reason) {
}
