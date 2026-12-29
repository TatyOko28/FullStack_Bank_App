package com.digitalbank.fraud.dto;

import java.util.List;

import com.digitalbank.fraud.enums.FraudDecision;

public record FraudAssessment(FraudDecision decision, int score, List<String> reasons) {
}
