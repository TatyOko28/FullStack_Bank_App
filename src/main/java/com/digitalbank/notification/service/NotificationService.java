package com.digitalbank.notification.service;

import java.time.Clock;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.digitalbank.common.dto.PageResponse;
import com.digitalbank.common.security.CurrentUser;
import com.digitalbank.notification.dto.NotificationResponse;
import com.digitalbank.notification.dto.UnreadCountResponse;
import com.digitalbank.notification.mapper.NotificationMapper;
import com.digitalbank.notification.repository.NotificationRepository;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository repository;
    private final NotificationMapper mapper;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> list(CurrentUser user, Pageable pageable) {
        return PageResponse.of(repository.findByUserIdOrderByCreatedAtDesc(user.id(), pageable), mapper::toResponse);
    }

    @Transactional(readOnly = true)
    public UnreadCountResponse unread(CurrentUser user) {
        return new UnreadCountResponse(repository.countByUserIdAndReadAtIsNull(user.id()));
    }

    @Transactional
    public void markRead(CurrentUser user, UUID id) {
        repository.markRead(id, user.id(), clock.instant());
    }

    @Transactional
    public void markAllRead(CurrentUser user) {
        repository.markAllRead(user.id(), clock.instant());
    }
}
