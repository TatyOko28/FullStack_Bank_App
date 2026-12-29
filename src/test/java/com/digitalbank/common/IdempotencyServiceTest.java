package com.digitalbank.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.digitalbank.common.idempotency.IdempotencyKey;
import com.digitalbank.common.idempotency.IdempotencyKeyRepository;
import com.digitalbank.common.idempotency.IdempotencyKeyReusedException;
import com.digitalbank.common.idempotency.IdempotencyService;
import com.digitalbank.common.idempotency.InvalidIdempotencyKeyException;
import com.digitalbank.common.util.Hashing;

@ExtendWith(MockitoExtension.class)
class IdempotencyServiceTest {

    private static final String KEY = "cle-0001";
    private final UUID user = UUID.randomUUID();
    private final UUID resource = UUID.randomUUID();
    @Mock
    private IdempotencyKeyRepository repository;
    @Mock
    private Supplier<UUID> work;
    private IdempotencyService service;

    @BeforeEach
    void setUp() {
        service = new IdempotencyService(repository, Clock.systemUTC());
    }

    @Test
    void executesTheFirstTime() {
        when(repository.tryInsert(any(), eq(user), eq("OP"), eq(KEY), any())).thenReturn(1);
        when(work.get()).thenReturn(resource);

        assertThat(service.execute(user, "OP", KEY, "corps", work)).isEqualTo(resource);
        verify(repository).complete(any(), eq(resource));
    }

    @Test
    void replaysWithoutExecutingAgain() {
        existing("corps");

        assertThat(service.execute(user, "OP", KEY, "corps", work)).isEqualTo(resource);
        verify(work, never()).get();
    }

    @Test
    void rejectsTheSameKeyForAnotherRequest() {
        existing("autre corps");

        assertThatThrownBy(() -> service.execute(user, "OP", KEY, "corps", work))
                .isInstanceOf(IdempotencyKeyReusedException.class);
        verify(work, never()).get();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "court", "avec des espaces", "accentué-0001"})
    void rejectsMalformedKeys(String key) {
        assertThatThrownBy(() -> service.execute(user, "OP", key, "corps", work))
                .isInstanceOf(InvalidIdempotencyKeyException.class);
    }

    private void existing(String body) {
        IdempotencyKey stored = mock(IdempotencyKey.class);
        when(stored.getRequestHash()).thenReturn(Hashing.sha256(body));
        org.mockito.Mockito.lenient().when(stored.getResourceId()).thenReturn(resource);
        when(repository.tryInsert(any(), any(), any(), any(), any())).thenReturn(0);
        when(repository.findByUserIdAndOperationAndClientKey(user, "OP", KEY)).thenReturn(Optional.of(stored));
    }
}
