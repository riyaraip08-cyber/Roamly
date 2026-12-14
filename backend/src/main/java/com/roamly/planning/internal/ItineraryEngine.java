package com.roamly.planning.internal;

import com.roamly.places.Place;
import com.roamly.places.PlaceCatalogue.Point;
import com.roamly.trip.TripPlanning.NewEntry;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Builds day plans by rules: rank places by interest, group neighbours into a day, order the days and stops to limit
 * backtracking, then fit visits, travel, meals and breaks into the clock. The same input always gives the same plan.
 */
final class ItineraryEngine {

    private static final int AFTERNOON_FROM = 14 * 60;
    private static final int EVENING_FROM = 16 * 60 + 45;
    private static final int LUNCH_FROM = 12 * 60 + 15;
    private static final int DINNER_AT = 19 * 60 + 30;
    private static final int LAST_VISIT_END = 18 * 60 + 30;
    private static final int MEAL_MINUTES = 60;
    private static final int BREAK_MINUTES = 15;
    private static final double MEAL_WALK_KM = 6;
    private static final int INTEREST_BONUS = 6;

    private static final Map<String, Set<String>> INTERESTS = Map.of(
            "nature", Set.of("NATURE", "WATERFALL", "PARK", "VIEWPOINT", "BEACH", "WILDLIFE"),
            "mountains", Set.of("VIEWPOINT", "NATURE"),
            "waterfalls", Set.of("WATERFALL"),
            "beaches", Set.of("BEACH"),
            "heritage", Set.of("HERITAGE", "MUSEUM"),
            "spiritual", Set.of("SPIRITUAL"),
            "wildlife", Set.of("WILDLIFE"),
            "trekking", Set.of("VIEWPOINT", "NATURE", "WATERFALL"),
            "adventure", Set.of("WATERFALL", "NATURE"));

    /** A timed stretch already taken by something the user planned. */
    record Busy(int dayNumber, int from, int to) {}

    record Request(
            List<Integer> days,
            int tripDays,
            Settings settings,
            List<String> interests,
            Point centre,
            List<Place> places,
            Set<String> excluded,
            List<Busy> busy) {}

    record Result(List<NewEntry> entries, List<String> warnings) {}

    Result plan(Request request) {
        var used = new HashSet<>(request.excluded());
        var sights = request.places().stream()
                .filter(place -> place.kind() == Place.Kind.SIGHT && !used.contains(place.id()))
                .sorted(Comparator.comparingInt((Place place) -> -rank(place, request.interests()))
                        .thenComparing(Place::id))
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));

        var groups = new ArrayList<List<Place>>();
        for (int day : request.days()) {
            groups.add(group(sights, wanted(day, request), request));
        }
        order(groups, request.centre());

        var entries = new ArrayList<NewEntry>();
        var warnings = new ArrayList<String>();
        for (int i = 0; i < groups.size(); i++) {
            int day = request.days().get(i);
            int planned = schedule(day, groups.get(i), request, used, entries);
            if (planned < wanted(day, request)) {
                warnings.add("Day " + day + " has free time: not enough suitable places were found nearby.");
            }
        }
        return new Result(entries, warnings);
    }

    /** Arrival days start after lunch, departure days in the morning, and other days cover morning to evening. */
    private static List<Integer> slots(int day, Request request) {
        int morning = request.settings().pace().startMinute;
        int count = wanted(day, request);
        if (request.tripDays() > 1 && day == 1) {
            return List.of(AFTERNOON_FROM, EVENING_FROM, 0);
        }
        if (request.tripDays() > 1 && day == request.tripDays()) {
            return List.of(morning, 0, AFTERNOON_FROM);
        }
        return switch (count) {
            case 1, 2 -> List.of(morning, AFTERNOON_FROM);
            case 3 -> List.of(morning, AFTERNOON_FROM, EVENING_FROM);
            default -> List.of(morning, 0, AFTERNOON_FROM, EVENING_FROM);
        };
    }

    /** Arrival and departure days are kept lighter. */
    private static int wanted(int day, Request request) {
        boolean edge = request.tripDays() > 1 && (day == 1 || day == request.tripDays());
        return Math.max(1, request.settings().pace().sights - (edge ? 1 : 0));
    }

    private static int rank(Place place, List<String> interests) {
        boolean wanted = interests.stream()
                .anyMatch(interest -> INTERESTS.getOrDefault(interest, Set.of()).contains(place.category()));
        return place.score() + (wanted ? INTEREST_BONUS : 0);
    }

    /** Takes the best remaining place and fills the day with its closest good neighbours. */
    private static List<Place> group(List<Place> remaining, int size, Request request) {
        var group = new ArrayList<Place>();
        if (remaining.isEmpty()) {
            return group;
        }
        Place seed = remaining.removeFirst();
        group.add(seed);
        while (group.size() < size) {
            Place last = group.getLast();
            var next = remaining.stream()
                    .filter(place -> Geo.km(seed, place) <= request.settings().transport().reachKm)
                    // Two places a stone's throw apart usually are the same outing listed twice.
                    .filter(place -> group.stream().noneMatch(chosen -> Geo.km(chosen, place) < 0.15))
                    .min(Comparator.comparingDouble(
                            place -> Geo.km(last, place) - 0.6 * rank(place, request.interests())));
            if (next.isEmpty()) {
                break;
            }
            group.add(next.get());
            remaining.remove(next.get());
        }
        return group;
    }

    /** Nearest neighbour from the centre, both between days and within each day. */
    private static void order(List<List<Place>> groups, Point centre) {
        double lat = centre.latitude();
        double lon = centre.longitude();
        var pending = new ArrayList<>(groups);
        groups.clear();
        while (!pending.isEmpty()) {
            double fromLat = lat;
            double fromLon = lon;
            var next = pending.stream()
                    .min(Comparator.comparingDouble(group -> group.stream()
                            .mapToDouble(place -> Geo.km(fromLat, fromLon, place.latitude(), place.longitude()))
                            .min()
                            .orElse(Double.MAX_VALUE)))
                    .orElseThrow();
            pending.remove(next);
            var stops = new ArrayList<>(next);
            var path = new ArrayList<Place>();
            while (!stops.isEmpty()) {
                double a = lat;
                double b = lon;
                Place nearest = stops.stream()
                        .min(Comparator.comparingDouble(p -> Geo.km(a, b, p.latitude(), p.longitude())))
                        .orElseThrow();
                stops.remove(nearest);
                path.add(nearest);
                lat = nearest.latitude();
                lon = nearest.longitude();
            }
            groups.add(path);
        }
    }

    private int schedule(int day, List<Place> sights, Request request, Set<String> used, List<NewEntry> entries) {
        var transport = request.settings().transport();
        var waiting = new ArrayList<>(sights);
        int clock = request.settings().pace().startMinute;
        Place here = null;
        boolean lunched = false;
        int planned = 0;
        // When each visit should begin at the earliest, so that they spread across the day.
        List<Integer> earliest = slots(day, request);
        while (!waiting.isEmpty()) {
            int notBefore = planned < earliest.size() ? earliest.get(planned) : 0;
            if (!lunched && Math.max(clock, notBefore) >= LUNCH_FROM) {
                clock = meal(day, "Lunch", Math.max(clock, LUNCH_FROM), here, request, used, entries);
                lunched = true;
                continue;
            }
            Place place = waiting.removeFirst();
            int length = visitMinutes(place.category());
            int travel = here == null ? 0 : Geo.travelMinutes(Geo.roadKm(here, place), transport);
            int start = Math.max(clock + travel, notBefore);
            var hours = OpeningHours.parse(place.openingHours());
            // A place that closes early is visited when it can be rather than held for a later slot.
            if (hours.isPresent() && start + length > hours.get().closesAt()) {
                start = clock + travel;
            }
            if (hours.isPresent()) {
                start = Math.max(start, hours.get().opensAt());
            }
            start = afterBusy(day, start, length, request.busy());
            int latest =
                    Math.min(LAST_VISIT_END, hours.map(OpeningHours::closesAt).orElse(LAST_VISIT_END));
            if (start + length > latest) {
                continue;
            }
            // A long visit that would run far past lunch waits until after it.
            if (!lunched && start + length > LUNCH_FROM + 75) {
                clock = meal(day, "Lunch", Math.max(clock, LUNCH_FROM), here, request, used, entries);
                lunched = true;
                waiting.addFirst(place);
                continue;
            }
            entries.add(new NewEntry(day, time(start), "ACTIVITIES", place.name(), null, place.id(), length));
            used.add(place.id());
            here = place;
            clock = start + length + BREAK_MINUTES;
            planned++;
        }
        if (!lunched) {
            meal(day, "Lunch", Math.max(clock, LUNCH_FROM), here, request, used, entries);
        }
        meal(day, "Dinner", Math.max(clock, DINNER_AT), here, request, used, entries);
        return planned;
    }

    /** Suggests the nearest unused place to eat, or leaves an honest gap. Returns when the meal ends. */
    private static int meal(
            int day, String name, int from, Place near, Request request, Set<String> used, List<NewEntry> entries) {
        int start = afterBusy(day, from, MEAL_MINUTES, request.busy());
        Point point = near == null ? request.centre() : new Point(near.latitude(), near.longitude());
        var food = request.places().stream()
                .filter(place -> place.kind() == Place.Kind.FOOD && !used.contains(place.id()))
                .filter(place -> distance(point, place) <= MEAL_WALK_KM)
                .min(Comparator.comparingDouble(place -> distance(point, place)));
        food.ifPresent(place -> used.add(place.id()));
        entries.add(new NewEntry(
                day,
                time(start),
                "FOOD",
                food.map(place -> name + " at " + place.name()).orElse(name + " break"),
                food.isEmpty() ? "No listed restaurant nearby." : null,
                food.map(Place::id).orElse(null),
                MEAL_MINUTES));
        return start + MEAL_MINUTES + BREAK_MINUTES;
    }

    private static double distance(Point from, Place to) {
        return Geo.km(from.latitude(), from.longitude(), to.latitude(), to.longitude());
    }

    private static int afterBusy(int day, int start, int length, List<Busy> busy) {
        int moved = start;
        for (Busy slot :
                busy.stream().sorted(Comparator.comparingInt(Busy::from)).toList()) {
            if (slot.dayNumber() == day && moved < slot.to() && moved + length > slot.from()) {
                moved = slot.to();
            }
        }
        return moved;
    }

    static int visitMinutes(String category) {
        return switch (category) {
            case "WILDLIFE" -> 150;
            case "BEACH" -> 120;
            case "HERITAGE", "MUSEUM", "WATERFALL", "NATURE" -> 90;
            case "PARK" -> 60;
            default -> 45;
        };
    }

    private static LocalTime time(int minute) {
        return LocalTime.of(Math.min(minute, 23 * 60 + 55) / 60, Math.min(minute, 23 * 60 + 55) % 60);
    }
}
