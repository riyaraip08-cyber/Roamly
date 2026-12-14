package com.roamly.planning.internal;

import static org.assertj.core.api.Assertions.assertThat;

import com.roamly.places.Place;
import com.roamly.places.PlaceCatalogue.Point;
import com.roamly.trip.TripPlanning.NewEntry;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

/** Places here are invented test fixtures, not travel information. */
class ItineraryEngineTest {

    private final ItineraryEngine engine = new ItineraryEngine();

    @Test
    void plansEveryDayWithLightArrivalAndDepartureAndNoRepeats() {
        var places = new ArrayList<Place>();
        IntStream.range(0, 20).forEach(i -> places.add(sight("s" + i, "VIEWPOINT", 10 + i * 0.01, 3, null)));
        places.add(food("lunch-a", 10.0));
        places.add(food("lunch-b", 10.02));

        var result = engine.plan(request(List.of(1, 2, 3), 3, List.of(), places, Set.of(), List.of()));

        assertThat(sights(result.entries(), 1)).hasSize(2);
        assertThat(sights(result.entries(), 2)).hasSize(3);
        assertThat(sights(result.entries(), 3)).hasSize(2);
        assertThat(result.entries())
                .extracting(NewEntry::placeId)
                .filteredOn(id -> id != null)
                .doesNotHaveDuplicates();
        assertThat(result.warnings()).isEmpty();
        // A full day runs from morning to evening; the arrival day starts after lunch.
        var fullDay = result.entries().stream()
                .filter(e -> e.dayNumber() == 2 && e.category().equals("ACTIVITIES"))
                .map(NewEntry::startTime)
                .toList();
        assertThat(fullDay.getFirst()).isBefore(LocalTime.NOON);
        assertThat(fullDay.get(1)).isAfterOrEqualTo(LocalTime.of(14, 0));
        assertThat(fullDay.get(2)).isAfterOrEqualTo(LocalTime.of(16, 45));
        assertThat(result.entries())
                .filteredOn(e -> e.dayNumber() == 1 && e.category().equals("ACTIVITIES"))
                .allMatch(e -> !e.startTime().isBefore(LocalTime.of(14, 0)));
        for (int day = 1; day <= 3; day++) {
            int number = day;
            var times = result.entries().stream()
                    .filter(e -> e.dayNumber() == number)
                    .map(NewEntry::startTime)
                    .toList();
            assertThat(times).isSorted();
            assertThat(result.entries())
                    .filteredOn(e -> e.dayNumber() == number && e.title().startsWith("Lunch"))
                    .allMatch(e -> e.startTime().isAfter(LocalTime.NOON)
                            && e.startTime().isBefore(LocalTime.of(15, 0)));
            assertThat(result.entries())
                    .anyMatch(e -> e.dayNumber() == number && e.title().startsWith("Lunch"));
            assertThat(result.entries())
                    .anyMatch(e -> e.dayNumber() == number && e.title().startsWith("Dinner"));
        }
    }

    @Test
    void keepsNeighboursTogetherOnADay() {
        // Two clusters about 110 km apart: no day should mix them.
        var places = new ArrayList<Place>();
        IntStream.range(0, 4).forEach(i -> places.add(sight("near" + i, "PARK", 10 + i * 0.005, 3, null)));
        IntStream.range(0, 4).forEach(i -> places.add(sight("far" + i, "PARK", 11 + i * 0.005, 3, null)));

        var result = engine.plan(request(List.of(1, 2), 2, List.of(), places, Set.of(), List.of()));

        for (int day = 1; day <= 2; day++) {
            assertThat(sights(result.entries(), day))
                    .extracting(id -> id.substring(0, 3))
                    .containsOnly(sights(result.entries(), day).getFirst().substring(0, 3));
        }
    }

    @Test
    void prefersWhatTheTravellerEnjoys() {
        var places =
                List.of(sight("museum", "MUSEUM", 10.0, 5, null), sight("falls", "WATERFALL", 10.001 * 1.001, 3, null));

        var result = engine.plan(request(List.of(1), 1, List.of("waterfalls"), places, Set.of(), List.of()));

        assertThat(sights(result.entries(), 1)).contains("falls");
        assertThat(result.entries().getFirst().placeId()).isIn("falls", "museum");
    }

    @Test
    void respectsListedOpeningHoursAndExclusions() {
        var places = List.of(
                sight("late", "MUSEUM", 10.0, 3, "14:00-17:00"),
                sight("shut", "MUSEUM", 10.01, 3, "07:00-08:00"),
                sight("seen", "MUSEUM", 10.02, 9, null));

        var result = engine.plan(request(List.of(1), 1, List.of(), places, Set.of("seen"), List.of()));

        assertThat(sights(result.entries(), 1)).containsExactly("late");
        var visit = result.entries().stream()
                .filter(e -> "late".equals(e.placeId()))
                .findFirst()
                .orElseThrow();
        assertThat(visit.startTime()).isAfterOrEqualTo(LocalTime.of(14, 0));
        assertThat(result.warnings()).hasSize(1);
    }

    @Test
    void worksAroundTheTravellersOwnPlans() {
        var places = List.of(sight("a", "PARK", 10.0, 3, null));
        var busy = List.of(new ItineraryEngine.Busy(1, 8 * 60, 14 * 60));

        var result = engine.plan(request(List.of(1), 1, List.of(), places, Set.of(), busy));

        assertThat(result.entries()).allMatch(e -> !e.startTime().isBefore(LocalTime.of(14, 0)));
    }

    @Test
    void readsOnlySimpleOpeningHours() {
        assertThat(OpeningHours.parse("Mo-Su 08:30-18:30")).contains(new OpeningHours(510, 1110));
        assertThat(OpeningHours.parse("24/7")).isPresent();
        assertThat(OpeningHours.parse("Tu-Su 10:00-17:00; Mo off")).isEmpty();
        assertThat(OpeningHours.parse("Defunct")).isEmpty();
    }

    private static List<String> sights(List<NewEntry> entries, int day) {
        return entries.stream()
                .filter(e -> e.dayNumber() == day && e.category().equals("ACTIVITIES"))
                .map(NewEntry::placeId)
                .toList();
    }

    private static ItineraryEngine.Request request(
            List<Integer> days,
            int tripDays,
            List<String> interests,
            List<Place> places,
            Set<String> excluded,
            List<ItineraryEngine.Busy> busy) {
        return new ItineraryEngine.Request(
                days, tripDays, Settings.DEFAULTS, interests, new Point(10, 76), places, excluded, busy);
    }

    private static Place sight(String id, String category, double latitude, int score, String hours) {
        return new Place(
                id,
                Place.Kind.SIGHT,
                category,
                "Test " + id,
                latitude,
                76,
                hours,
                null,
                false,
                null,
                score,
                LocalDate.of(2026, 12, 14));
    }

    private static Place food(String id, double latitude) {
        return new Place(
                id,
                Place.Kind.FOOD,
                "RESTAURANT",
                "Test " + id,
                latitude,
                76,
                null,
                null,
                false,
                null,
                1,
                LocalDate.of(2026, 12, 14));
    }
}
