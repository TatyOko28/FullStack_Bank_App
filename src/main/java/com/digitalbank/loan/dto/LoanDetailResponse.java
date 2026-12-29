package com.digitalbank.loan.dto;

import java.util.List;

public record LoanDetailResponse(LoanResponse loan, List<InstallmentResponse> installments) {
}
