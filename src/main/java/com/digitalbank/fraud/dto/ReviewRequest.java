package com.digitalbank.fraud.dto;

import jakarta.validation.constraints.Size;

public record ReviewRequest(@Size(max = 300) String comment) {
}
