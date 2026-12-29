package com.digitalbank.loan.mapper;

import org.springframework.stereotype.Component;

import com.digitalbank.loan.dto.InstallmentResponse;
import com.digitalbank.loan.dto.LoanDetailResponse;
import com.digitalbank.loan.dto.LoanResponse;
import com.digitalbank.loan.entity.Loan;

@Component
public class LoanMapper {

    public LoanResponse toResponse(Loan l) {
        return new LoanResponse(l.getId(), l.getReference(), l.getAccountId(), l.getProduct(), l.getPrincipal(),
                l.getCurrency(), l.getAnnualRate(), l.getTermMonths(), l.getMonthlyPayment(),
                l.getOutstandingPrincipal(), l.getStatus(), l.getPurpose(), l.getRejectionReason(), l.getCreatedAt());
    }

    public LoanDetailResponse toDetail(Loan loan) {
        return new LoanDetailResponse(toResponse(loan), loan.getInstallments().stream()
                .map(i -> new InstallmentResponse(i.getNumber(), i.getDueDate(), i.getPrincipal(), i.getInterest(),
                        i.total(), i.getStatus(), i.getPaidAt())).toList());
    }
}
