package com.digitalbank.account.dto;

import jakarta.validation.constraints.NotNull;

import com.digitalbank.account.enums.AccountStatus;

public record ChangeStatusRequest(@NotNull AccountStatus status) {
}
