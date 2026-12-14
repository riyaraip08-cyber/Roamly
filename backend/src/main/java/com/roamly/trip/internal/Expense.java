package com.roamly.trip.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "expenses")
class Expense {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    UUID id;

    @Column(name = "trip_id", updatable = false)
    UUID tripId;

    @Enumerated(EnumType.STRING)
    Category category;

    String label;

    @Column(precision = 14, scale = 2)
    BigDecimal amount;

    @Column(name = "spent_on")
    LocalDate spentOn;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    Instant createdAt;

    enum Category {
        TRAVEL,
        STAY,
        FOOD,
        ACTIVITIES,
        OTHER
    }
}
