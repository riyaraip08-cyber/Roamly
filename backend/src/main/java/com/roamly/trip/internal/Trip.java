package com.roamly.trip.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "trips")
class Trip {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    UUID id;

    @Column(name = "user_id", updatable = false)
    UUID userId;

    String title;

    @Column(name = "origin_text")
    String originText;

    @Column(name = "destination_slug")
    String destinationSlug;

    @Column(name = "start_date")
    LocalDate startDate;

    @Column(name = "end_date")
    LocalDate endDate;

    @Column(name = "traveler_count")
    int travelerCount;

    @Column(name = "budget_amount", precision = 14, scale = 2)
    BigDecimal budgetAmount;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(length = 3)
    String currency = "INR";

    @Enumerated(EnumType.STRING)
    @Column(name = "budget_scope")
    BudgetScope budgetScope;

    List<String> interests = new ArrayList<>();

    String notes;

    @Version
    long version;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    Instant updatedAt;

    enum BudgetScope {
        PER_PERSON,
        TOTAL
    }
}
