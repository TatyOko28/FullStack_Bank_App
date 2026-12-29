package com.digitalbank.customer.mapper;

import org.springframework.stereotype.Component;

import com.digitalbank.customer.dto.CustomerResponse;
import com.digitalbank.customer.entity.Customer;

@Component
public class CustomerMapper {

    public CustomerResponse toResponse(Customer c) {
        return new CustomerResponse(c.getId(), c.getFirstName(), c.getLastName(), c.getEmail(), c.getPhone(),
                c.getBirthDate(), c.getAddress(), c.getCity(), c.getCountry(), c.getKycStatus(), c.getKycComment(),
                c.getCreatedAt());
    }
}
