package com.digitalbank.auth.mapper;

import org.springframework.stereotype.Component;

import com.digitalbank.auth.dto.UserResponse;
import com.digitalbank.auth.entity.User;

@Component
public class UserMapper {

    public UserResponse toResponse(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getRole(), user.isEnabled(), user.getCreatedAt());
    }
}
