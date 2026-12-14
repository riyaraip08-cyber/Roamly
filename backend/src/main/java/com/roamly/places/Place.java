package com.roamly.places;

import java.time.LocalDate;

/**
 * A sight or somewhere to eat, from a stored OpenStreetMap snapshot. Opening hours and fees are community data and have
 * not been verified.
 */
public record Place(
        String id,
        Kind kind,
        String category,
        String name,
        double latitude,
        double longitude,
        String openingHours,
        String listedFee,
        boolean free,
        String cuisine,
        int score,
        LocalDate retrievedOn) {

    public enum Kind {
        SIGHT,
        FOOD
    }
}
