package com.roamly.trip.internal;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Callers must first check that the trip belongs to the signed-in user. */
interface ExpenseRepository extends JpaRepository<Expense, UUID> {

    List<Expense> findByTripIdOrderBySpentOnDescCreatedAtDesc(UUID tripId);

    Optional<Expense> findByIdAndTripId(UUID id, UUID tripId);

    long countByTripId(UUID tripId);
}
