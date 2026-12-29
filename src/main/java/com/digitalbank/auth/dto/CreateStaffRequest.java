package com.digitalbank.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.digitalbank.auth.enums.Role;
import com.digitalbank.auth.validator.StrongPassword;

public record CreateStaffRequest(@NotBlank @Email @Size(max = 254) String email, @StrongPassword String password,
                                 @NotNull Role role) {
}
