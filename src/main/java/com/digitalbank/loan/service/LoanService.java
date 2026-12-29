package com.digitalbank.loan.service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.digitalbank.account.entity.Account;
import com.digitalbank.account.repository.AccountRepository;
import com.digitalbank.account.service.AccountService;
import com.digitalbank.account.validator.AccountValidator;
import com.digitalbank.auth.enums.Role;
import com.digitalbank.common.dto.PageResponse;
import com.digitalbank.common.exception.BusinessRuleException;
import com.digitalbank.common.exception.ResourceNotFoundException;
import com.digitalbank.common.idempotency.IdempotencyService;
import com.digitalbank.common.security.CurrentUser;
import com.digitalbank.customer.service.CustomerService;
import com.digitalbank.event.enums.EventType;
import com.digitalbank.event.service.OutboxService;
import com.digitalbank.loan.dto.LoanApplicationRequest;
import com.digitalbank.loan.dto.LoanDetailResponse;
import com.digitalbank.loan.dto.LoanResponse;
import com.digitalbank.loan.dto.LoanSimulationRequest;
import com.digitalbank.loan.dto.LoanSimulationResponse;
import com.digitalbank.loan.dto.ScheduledInstallment;
import com.digitalbank.loan.entity.Loan;
import com.digitalbank.loan.entity.LoanInstallment;
import com.digitalbank.loan.enums.LoanStatus;
import com.digitalbank.loan.mapper.LoanMapper;
import com.digitalbank.loan.repository.LoanRepository;
import com.digitalbank.loan.validator.LoanValidator;
import com.digitalbank.transaction.service.MoneyMovementService;

@Service
@RequiredArgsConstructor
public class LoanService {

    private final LoanRepository loans;
    private final LoanMapper mapper;
    private final LoanValidator validator;
    private final AmortizationCalculator calculator;
    private final AccountRepository accounts;
    private final AccountService accountService;
    private final AccountValidator accountValidator;
    private final CustomerService customers;
    private final MoneyMovementService movements;
    private final LoanRepaymentService repayments;
    private final IdempotencyService idempotency;
    private final OutboxService outbox;
    private final Clock clock;

    public LoanSimulationResponse simulate(LoanSimulationRequest request) {
        validator.validateTerms(request.product(), request.amount(), request.termMonths());
        BigDecimal rate = request.product().getAnnualRate();
        List<ScheduledInstallment> schedule = calculator.schedule(request.amount(), rate, request.termMonths(), today());
        BigDecimal interest = schedule.stream().map(ScheduledInstallment::interest).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new LoanSimulationResponse(rate,
                calculator.monthlyPayment(request.amount(), rate, request.termMonths()), interest,
                request.amount().add(interest), schedule);
    }

    @Transactional
    public LoanResponse apply(CurrentUser user, String key, LoanApplicationRequest request) {
        UUID id = idempotency.execute(user.id(), "LOAN_APPLICATION", key, request.toString(), () -> {
            customers.requireVerified(user.id());
            validator.validateTerms(request.product(), request.amount(), request.termMonths());
            validator.validatePendingLimit(user.id());
            Account account = accountService.requireAccessible(user, request.accountId());
            accountValidator.requireDebitable(account);
            BigDecimal payment = calculator.monthlyPayment(request.amount(), request.product().getAnnualRate(),
                    request.termMonths());
            Loan loan = loans.save(new Loan(account, request.product(), request.amount(), request.termMonths(), payment,
                    request.purpose().trim()));
            publish(EventType.LOAN_APPLIED, loan, loan.getPrincipal());
            return loan.getId();
        });
        return mapper.toResponse(loans.findById(id).orElseThrow());
    }

    @Transactional(readOnly = true)
    public List<LoanResponse> listMine(CurrentUser user) {
        return loans.findByUserIdOrderByCreatedAtDesc(user.id()).stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<LoanResponse> list(LoanStatus status, Pageable pageable) {
        return PageResponse.of(loans.findByStatusInOrderByCreatedAtDesc(
                status == null ? List.of(LoanStatus.values()) : List.of(status), pageable), mapper::toResponse);
    }

    @Transactional(readOnly = true)
    public LoanDetailResponse get(CurrentUser user, UUID id) {
        Loan loan = loans.findById(id).orElseThrow(() -> new ResourceNotFoundException("Prêt"));
        if (user.role() == Role.CUSTOMER && !loan.getUserId().equals(user.id())) {
            throw new ResourceNotFoundException("Prêt");
        }
        return mapper.toDetail(loan);
    }

    @Transactional
    public LoanDetailResponse approve(CurrentUser employee, UUID id) {
        Loan loan = lock(id);
        loan.approve(employee.id(), calculator.schedule(loan.getPrincipal(), loan.getAnnualRate(),
                loan.getTermMonths(), today()), clock.instant());
        Account account = accounts.lockOne(loan.getAccountId());
        accountValidator.requireDebitable(account);
        movements.disburseLoan(account, loan.getPrincipal(), loan.getReference(), employee.id());
        publish(EventType.LOAN_APPROVED, loan, loan.getPrincipal());
        return mapper.toDetail(loan);
    }

    @Transactional
    public LoanResponse reject(CurrentUser employee, UUID id, String reason) {
        Loan loan = lock(id);
        loan.reject(employee.id(), reason, clock.instant());
        publish(EventType.LOAN_REJECTED, loan, loan.getPrincipal());
        return mapper.toResponse(loan);
    }

    /** Le client règle sa prochaine échéance, éventuellement en avance. */
    @Transactional
    public LoanDetailResponse payNextInstallment(CurrentUser user, String key, UUID loanId) {
        idempotency.execute(user.id(), "LOAN_REPAYMENT", key, loanId.toString(), () -> {
            Loan loan = lock(loanId);
            if (!loan.getUserId().equals(user.id())) {
                throw new ResourceNotFoundException("Prêt");
            }
            LoanInstallment installment = loan.nextInstallment().filter(i -> loan.getStatus() == LoanStatus.ACTIVE)
                    .orElseThrow(() -> new BusinessRuleException("NOTHING_DUE", "Aucune échéance à régler"));
            repayments.pay(loan, installment, user.id());
            return loan.getId();
        });
        return mapper.toDetail(loans.findById(loanId).orElseThrow());
    }

    private Loan lock(UUID id) {
        return loans.lockById(id).orElseThrow(() -> new ResourceNotFoundException("Prêt"));
    }

    private void publish(EventType type, Loan loan, BigDecimal amount) {
        outbox.publish(type, loan.getId(), loan.getUserId(), LoanRepaymentService.eventData(loan, amount));
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }
}
