package com.digitalbank.account.mapper;

import org.springframework.stereotype.Component;

import com.digitalbank.account.dto.AccountResponse;
import com.digitalbank.account.entity.Account;

@Component
public class AccountMapper {

    public AccountResponse toResponse(Account a) {
        return new AccountResponse(a.getId(), a.getIban(), a.getType(), a.getCurrency(), a.getStatus(), a.getBalance(),
                a.available(), a.getCreatedAt());
    }
}
