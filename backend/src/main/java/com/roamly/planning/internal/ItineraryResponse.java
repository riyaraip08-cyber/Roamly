package com.roamly.planning.internal;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.roamly.places.Place;
import com.roamly.trip.TripPlanning.PlanEntry;
import com.roamly.trip.TripPlanning.TripFacts;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * The saved plan with everything code derives from it. A cost is either listed by the source, computed from the
 * traveller's own rates, or counted as unknown. It is never guessed.
 */
record ItineraryResponse(Settings settings, List<Day> days, Totals totals, List<String> warnings, String attribution) {

    static final String ATTRIBUTION = "Places © OpenStreetMap contributors (ODbL). Hours and fees are unverified.";

    // Only an unambiguous rupee figure such as "50 INR" or "₹50" is read.
    private static final Pattern RUPEES =
            Pattern.compile("(?:₹|Rs\\.?|INR)\\s*(\\d{1,5})|(\\d{1,5})\\s*(?:INR|Rs\\.?|₹)");

    record Day(
            int dayNumber,
            LocalDate date,
            List<Stop> stops,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal knownCost,
            int unknownCosts) {}

    record Stop(
            UUID id,
            @JsonFormat(pattern = "HH:mm") LocalTime startTime,
            String category,
            String title,
            String note,
            Integer durationMinutes,
            boolean generated,
            Spot place,
            Double legKm,
            Integer legMinutes,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal costPerPerson) {}

    record Spot(
            String id,
            String name,
            String category,
            double latitude,
            double longitude,
            String openingHours,
            String listedFee,
            String cuisine) {

        static Spot of(Place place) {
            return new Spot(
                    place.id(),
                    place.name(),
                    place.category(),
                    place.latitude(),
                    place.longitude(),
                    place.openingHours(),
                    place.listedFee(),
                    place.cuisine());
        }
    }

    record Totals(
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal known,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal knownPerPerson,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal budget,
            int unknownCosts) {}

    static ItineraryResponse of(
            TripFacts trip,
            Settings settings,
            List<PlanEntry> entries,
            Map<String, Place> places,
            List<String> warnings) {
        int tripDays = trip.days().orElse(0);
        int last = Math.max(
                tripDays, entries.stream().mapToInt(PlanEntry::dayNumber).max().orElse(0));
        var people = BigDecimal.valueOf(trip.travelerCount());
        var days = new ArrayList<Day>();
        BigDecimal total = BigDecimal.ZERO;
        int unknownTotal = 0;
        for (int number = 1; number <= last; number++) {
            int day = number;
            BigDecimal known = BigDecimal.ZERO;
            int unknown = 0;
            var stops = new ArrayList<Stop>();
            Place previous = null;
            for (PlanEntry entry :
                    entries.stream().filter(e -> e.dayNumber() == day).toList()) {
                Place place = entry.placeId() == null ? null : places.get(entry.placeId());
                Double km = null;
                Integer minutes = null;
                if (place != null) {
                    if (previous != null) {
                        double road = Geo.roadKm(previous, place);
                        km = Math.round(road * 10) / 10.0;
                        minutes = Geo.travelMinutes(road, settings.transport());
                    }
                    previous = place;
                }
                BigDecimal fee = fee(place);
                // Meals are covered by the daily food rate, so only sights can have an unknown fee.
                if (place != null && place.kind() == Place.Kind.SIGHT) {
                    if (fee == null) {
                        unknown++;
                    } else {
                        known = known.add(fee.multiply(people));
                    }
                }
                stops.add(new Stop(
                        entry.id(),
                        entry.startTime(),
                        entry.category(),
                        entry.title(),
                        entry.note(),
                        entry.durationMinutes(),
                        entry.generated(),
                        place == null ? null : Spot.of(place),
                        km,
                        minutes,
                        fee));
            }
            // Food, a night's stay and local transport, from the traveller's own rates.
            if (settings.foodRate() == null) {
                unknown++;
            } else {
                known = known.add(settings.foodRate().multiply(people));
            }
            if (day < tripDays) {
                if (settings.stayRate() == null) {
                    unknown++;
                } else {
                    known = known.add(settings.stayRate().multiply(people));
                }
            }
            if (settings.transportRate() == null) {
                unknown++;
            } else {
                known = known.add(settings.transportRate());
            }
            total = total.add(known);
            unknownTotal += unknown;
            days.add(new Day(
                    day,
                    trip.startDate() == null ? null : trip.startDate().plusDays(day - 1L),
                    stops,
                    known.setScale(2, RoundingMode.HALF_UP),
                    unknown));
        }
        return new ItineraryResponse(
                settings,
                days,
                new Totals(
                        total.setScale(2, RoundingMode.HALF_UP),
                        total.divide(people, 2, RoundingMode.HALF_UP),
                        trip.budgetTotal(),
                        unknownTotal),
                warnings,
                ATTRIBUTION);
    }

    private static BigDecimal fee(Place place) {
        if (place == null || place.kind() != Place.Kind.SIGHT) {
            return null;
        }
        if (place.free()) {
            return BigDecimal.ZERO;
        }
        if (place.listedFee() == null) {
            return null;
        }
        var match = RUPEES.matcher(place.listedFee());
        if (!match.find()) {
            return null;
        }
        return new BigDecimal(match.group(1) != null ? match.group(1) : match.group(2));
    }
}
