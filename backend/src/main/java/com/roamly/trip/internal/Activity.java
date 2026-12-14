package com.roamly.trip.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalTime;
import java.util.UUID;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

@Entity
@Table(name = "activities")
class Activity {

    @Id
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    UUID id;

    @Column(name = "trip_id", updatable = false)
    UUID tripId;

    @Column(name = "day_number")
    int dayNumber;

    @Column(name = "start_time")
    LocalTime startTime;

    @Enumerated(EnumType.STRING)
    Expense.Category category;

    String title;

    String note;

    @Column(name = "place_id")
    String placeId;

    @Column(name = "duration_minutes")
    Integer durationMinutes;

    // False for anything the user wrote or changed.
    boolean generated;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    Instant createdAt;
}
