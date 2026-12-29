package com.digitalbank.notification.controller;

import java.util.UUID;

import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.digitalbank.common.dto.PageResponse;
import com.digitalbank.common.security.CurrentUserProvider;
import com.digitalbank.notification.dto.NotificationResponse;
import com.digitalbank.notification.dto.UnreadCountResponse;
import com.digitalbank.notification.service.NotificationService;

@Tag(name = "Notifications")
@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService service;
    private final CurrentUserProvider currentUser;

    @GetMapping
    PageResponse<NotificationResponse> list(@RequestParam(defaultValue = "0") @Min(0) int page,
                                            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.list(currentUser.get(), PageRequest.of(page, size));
    }

    @GetMapping("/unread-count")
    UnreadCountResponse unread() {
        return service.unread(currentUser.get());
    }

    @PostMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void markRead(@PathVariable UUID id) {
        service.markRead(currentUser.get(), id);
    }

    @PostMapping("/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void markAllRead() {
        service.markAllRead(currentUser.get());
    }
}
