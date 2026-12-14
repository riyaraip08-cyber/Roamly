package com.roamly.trip.internal;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

/** A trip with the figures code derives from it. Money travels as text to keep its precision. */
record TripResponse(
        UUID id,
        String title,
        String origin,
        String destinationSlug,
        LocalDate startDate,
        LocalDate endDate,
        Integer nights,
        int travelerCount,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal budgetAmount,
        Trip.BudgetScope budgetScope,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal budgetTotal,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal budgetPerPerson,
        String currency,
        List<String> interests,
        String notes,
        long version,
        Instant updatedAt) {

    static TripResponse of(Trip trip) {
        BigDecimal total = null;
        BigDecimal perPerson = null;
        if (trip.budgetAmount != null) {
            var people = BigDecimal.valueOf(trip.travelerCount);
            boolean each = trip.budgetScope == Trip.BudgetScope.PER_PERSON;
            total = each ? trip.budgetAmount.multiply(people) : trip.budgetAmount;
            perPerson = each ? trip.budgetAmount : trip.budgetAmount.divide(people, 2, RoundingMode.DOWN);
        }
        Integer nights =
                trip.startDate == null ? null : Math.toIntExact(ChronoUnit.DAYS.between(trip.startDate, trip.endDate));
        return new TripResponse(
                trip.id,
                trip.title,
                trip.originText,
                trip.destinationSlug,
                trip.startDate,
                trip.endDate,
                nights,
                trip.travelerCount,
                trip.budgetAmount,
                trip.budgetScope,
                total,
                perPerson,
                trip.currency,
                List.copyOf(trip.interests),
                trip.notes,
                trip.version,
                trip.updatedAt);
    }
}
