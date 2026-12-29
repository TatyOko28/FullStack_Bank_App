package com.digitalbank.customer.entity;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import com.digitalbank.common.entity.BaseEntity;
import com.digitalbank.customer.enums.KycStatus;

@Entity
@Getter
@Table(name = "customers")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Customer extends BaseEntity {

    @Column(name = "user_id")
    private UUID userId;
    @Column(name = "first_name")
    private String firstName;
    @Column(name = "last_name")
    private String lastName;
    private String email;
    private String phone;
    @Column(name = "birth_date")
    private LocalDate birthDate;
    private String address;
    private String city;
    private String country;
    @Enumerated(EnumType.STRING)
    @Column(name = "kyc_status")
    private KycStatus kycStatus;
    @Column(name = "kyc_comment")
    private String kycComment;
    @Column(name = "kyc_reviewed_by")
    private UUID kycReviewedBy;
    @Column(name = "kyc_reviewed_at")
    private Instant kycReviewedAt;
    @Version
    private long version;

    public Customer(UUID userId, String email, String firstName, String lastName, LocalDate birthDate) {
        this.userId = userId;
        this.email = email;
        this.firstName = firstName;
        this.lastName = lastName;
        this.birthDate = birthDate;
        this.kycStatus = KycStatus.PENDING;
    }

    public void updateContact(String phone, String address, String city, String country) {
        this.phone = phone;
        this.address = address;
        this.city = city;
        this.country = country;
    }

    public void reviewKyc(boolean approved, String comment, UUID reviewer, Instant now) {
        kycStatus = approved ? KycStatus.VERIFIED : KycStatus.REJECTED;
        kycComment = comment;
        kycReviewedBy = reviewer;
        kycReviewedAt = now;
    }

    public String fullName() {
        return firstName + " " + lastName;
    }
}
