package com.digitalbank.customer.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record KycDecisionRequest(@NotNull Boolean approved, @Size(max = 300) String comment) {
}
