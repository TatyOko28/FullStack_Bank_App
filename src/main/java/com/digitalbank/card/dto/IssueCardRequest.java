package com.digitalbank.card.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

import com.digitalbank.card.enums.CardType;

public record IssueCardRequest(@NotNull UUID accountId, @NotNull CardType type) {
}
