package com.digitalbank.config;

import java.math.BigDecimal;
import java.time.LocalDate;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import com.digitalbank.account.dto.AccountResponse;
import com.digitalbank.account.dto.OpenAccountRequest;
import com.digitalbank.account.enums.AccountType;
import com.digitalbank.account.service.AccountService;
import com.digitalbank.auth.dto.RegisterRequest;
import com.digitalbank.auth.entity.User;
import com.digitalbank.auth.enums.Role;
import com.digitalbank.auth.repository.UserRepository;
import com.digitalbank.auth.service.AuthService;
import com.digitalbank.common.enums.Currency;
import com.digitalbank.common.security.CurrentUser;
import com.digitalbank.customer.dto.KycDecisionRequest;
import com.digitalbank.customer.repository.CustomerRepository;
import com.digitalbank.customer.service.CustomerService;
import com.digitalbank.transaction.dto.CashOperationRequest;
import com.digitalbank.transaction.service.TransactionService;

/** Comptes de démonstration, uniquement avec le profil « dev ». */
@Slf4j
@Component
@Profile("dev")
@RequiredArgsConstructor
public class DemoDataInitializer implements ApplicationRunner {

    private static final String PASSWORD = "Password123!";

    private final UserRepository users;
    private final CustomerRepository customers;
    private final AuthService auth;
    private final CustomerService customerService;
    private final AccountService accounts;
    private final TransactionService transactions;

    @Override
    public void run(ApplicationArguments args) {
        if (users.existsByEmail("alice@bank.local")) {
            return;
        }
        User employee = auth.createUser("conseiller@bank.local", PASSWORD, Role.EMPLOYEE);
        CurrentUser teller = new CurrentUser(employee.getId(), employee.getEmail(), employee.getRole());
        createCustomer(teller, "alice@bank.local", "Alice", "Martin", new BigDecimal("8500.00"));
        createCustomer(teller, "bob@bank.local", "Bob", "Durand", new BigDecimal("1200.00"));
        log.info("Données de démonstration créées : alice, bob et conseiller @bank.local");
    }

    private void createCustomer(CurrentUser teller, String email, String firstName, String lastName, BigDecimal deposit) {
        auth.register(new RegisterRequest(email, PASSWORD, firstName, lastName, "+33 600000000",
                LocalDate.of(1992, 5, 17), "1 rue de la Paix", "Paris", "FR"));
        User user = users.findByEmail(email).orElseThrow();
        CurrentUser current = new CurrentUser(user.getId(), email, Role.CUSTOMER);
        customerService.reviewKyc(teller, customers.findByUserId(user.getId()).orElseThrow().getId(),
                new KycDecisionRequest(true, "Démonstration"));
        AccountResponse account = accounts.open(current, new OpenAccountRequest(AccountType.CHECKING, Currency.EUR));
        accounts.open(current, new OpenAccountRequest(AccountType.SAVINGS, Currency.EUR));
        transactions.deposit(teller, "demo-" + user.getId(),
                new CashOperationRequest(account.iban(), deposit, "Dépôt initial"));
    }
}
