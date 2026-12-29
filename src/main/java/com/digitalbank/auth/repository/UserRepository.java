package com.digitalbank.auth.repository;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.digitalbank.auth.entity.User;
import com.digitalbank.auth.enums.Role;

public interface UserRepository extends JpaRepository<User, UUID> {

    Optional<User> findByEmail(String email);

    /** Verrouillé pour que des essais parallèles ne contournent pas le compteur d'échecs. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from User u where u.email = :email")
    Optional<User> lockByEmail(String email);

    boolean existsByEmail(String email);

    Page<User> findByRoleInOrderByCreatedAtDesc(Collection<Role> roles, Pageable pageable);
}
