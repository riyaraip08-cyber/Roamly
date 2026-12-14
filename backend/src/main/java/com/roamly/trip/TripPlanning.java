package com.roamly.trip;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * What the planner may see and change. Every method takes the signed-in user and treats another user's trip as missing.
 */
public interface TripPlanning {

    TripFacts facts(UUID tripId, UUID userId);

    List<PlanEntry> entries(UUID tripId, UUID userId);

    /** Removes generated entries on the given days and adds the new ones. Entries the user wrote or edited stay. */
    void replaceGenerated(UUID tripId, UUID userId, Collection<Integer> days, List<NewEntry> entries);

    /** Saves a user's change, after which regeneration leaves the entry alone. */
    void update(UUID tripId, UUID userId, UUID entryId, NewEntry changed);

    record TripFacts(
            String destinationSlug,
            LocalDate startDate,
            LocalDate endDate,
            int travelerCount,
            BigDecimal budgetTotal,
            List<String> interests) {

        /** Empty until the trip has dates. */
        public Optional<Integer> days() {
            return startDate == null
                    ? Optional.empty()
                    : Optional.of(Math.toIntExact(endDate.toEpochDay() - startDate.toEpochDay() + 1));
        }
    }

    record PlanEntry(
            UUID id,
            int dayNumber,
            LocalTime startTime,
            String category,
            String title,
            String note,
            String placeId,
            Integer durationMinutes,
            boolean generated) {}

    record NewEntry(
            int dayNumber,
            LocalTime startTime,
            String category,
            String title,
            String note,
            String placeId,
            Integer durationMinutes) {}
}
