package com.roamly.places.internal;

import com.roamly.places.Place;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Turns OpenStreetMap elements into places: drops entries nobody would visit, gives each a category and ranks it. The
 * rules match those that produced the shipped snapshot (scripts/places/seed.py).
 */
final class OsmPlaces {

    private static final Pattern NOT_A_VISIT = pattern(
            "school|college|hospital|\\bbank\\b|\\batm\\b|office|petrol|police station|defunct|closed|parking|toilet");
    private static final Pattern WATERFALL = pattern("\\b(falls|waterfall)\\b");
    private static final Pattern WILDLIFE = pattern("sanctuary|wildlife|national park|tiger reserve");
    private static final Pattern MONUMENT = pattern("fort|palace|temple|church|mosque|mahal");
    private static final Pattern HAS_LETTERS = pattern("[a-z]");

    private OsmPlaces() {}

    /** The best places of each category, so a common category cannot crowd out a rare one. */
    static List<Found> from(List<OverpassClient.Element> elements, String areaName, int perCategory) {
        Map<String, Found> byName = new HashMap<>();
        for (OverpassClient.Element element : elements) {
            Found found = read(element, areaName);
            if (found != null) {
                byName.merge(
                        found.kind() + "|" + found.name().toLowerCase(),
                        found,
                        (first, second) -> second.score() > first.score() ? second : first);
            }
        }
        Map<String, List<Found>> byCategory = new LinkedHashMap<>();
        byName.values().stream()
                .sorted(Comparator.comparingInt(Found::score).reversed().thenComparing(Found::id))
                .forEach(found -> byCategory
                        .computeIfAbsent(found.category(), ignored -> new ArrayList<>())
                        .add(found));
        return byCategory.values().stream()
                .flatMap(list -> list.stream().limit(perCategory))
                .toList();
    }

    private static Found read(OverpassClient.Element element, String areaName) {
        Map<String, String> tags = element.tags();
        if (tags == null) {
            return null;
        }
        String name =
                tags.getOrDefault("name:en", tags.getOrDefault("name", "")).strip();
        Double latitude =
                element.center() == null ? element.lat() : element.center().lat();
        Double longitude =
                element.center() == null ? element.lon() : element.center().lon();
        String access = tags.getOrDefault("access", "");
        if (latitude == null
                || longitude == null
                || name.length() < 3
                || name.length() > 90
                || !HAS_LETTERS.matcher(name).find()
                || NOT_A_VISIT.matcher(name).find()
                || NOT_A_VISIT.matcher(tags.getOrDefault("opening_hours", "")).find()
                || name.equalsIgnoreCase(areaName)
                || tags.containsKey("place")
                || access.equals("private")
                || access.equals("no")) {
            return null;
        }
        String category = category(tags, name);
        boolean food = category.equals("RESTAURANT") || category.equals("CAFE");
        return new Found(
                "osm:" + element.type() + "/" + element.id(),
                food ? Place.Kind.FOOD : Place.Kind.SIGHT,
                category,
                name,
                latitude,
                longitude,
                cut(tags.get("opening_hours"), 200),
                cut(tags.get("charge"), 100),
                "no".equals(tags.get("fee")),
                food ? cut(tags.get("cuisine"), 100) : null,
                score(tags, category),
                webAddress(tags.getOrDefault("website", tags.get("contact:website"))),
                cut(tags.get("wikidata"), 40),
                cut(tags.get("wikipedia"), 200));
    }

    private static String category(Map<String, String> tags, String name) {
        String amenity = tags.getOrDefault("amenity", "");
        String tourism = tags.getOrDefault("tourism", "");
        String leisure = tags.getOrDefault("leisure", "");
        String natural = tags.getOrDefault("natural", "");
        if (amenity.equals("restaurant") || amenity.equals("cafe")) {
            return amenity.equals("cafe") ? "CAFE" : "RESTAURANT";
        }
        if ("waterfall".equals(tags.get("waterway")) || WATERFALL.matcher(name).find()) {
            return "WATERFALL";
        }
        if (natural.equals("beach")) {
            return "BEACH";
        }
        if (tourism.equals("zoo") || WILDLIFE.matcher(name).find()) {
            return "WILDLIFE";
        }
        if (tourism.equals("museum") || tourism.equals("gallery")) {
            return "MUSEUM";
        }
        if (amenity.equals("place_of_worship")) {
            return "SPIRITUAL";
        }
        if (tourism.equals("viewpoint")) {
            return "VIEWPOINT";
        }
        if (tags.containsKey("historic")) {
            return "HERITAGE";
        }
        if (leisure.equals("park") || leisure.equals("garden")) {
            return "PARK";
        }
        if (!natural.isEmpty() || leisure.equals("nature_reserve")) {
            return "NATURE";
        }
        return MONUMENT.matcher(name).find() ? "HERITAGE" : "PARK";
    }

    /** Evidence that a place is notable, not a rating. */
    private static int score(Map<String, String> tags, String category) {
        int score = 1;
        score += tags.containsKey("wikidata") ? 4 : 0;
        score += tags.containsKey("wikipedia") ? 2 : 0;
        score += switch (category) {
            case "WATERFALL", "BEACH" -> 3;
            case "VIEWPOINT", "MUSEUM" -> 1;
            default -> 0;
        };
        score += "attraction".equals(tags.get("tourism")) ? 1 : 0;
        score += tags.containsKey("website") || tags.containsKey("opening_hours") ? 1 : 0;
        return score;
    }

    /** Map tags are written by anyone, so only plain web links are kept. */
    private static String webAddress(String value) {
        if (value == null || value.length() > 300) {
            return null;
        }
        try {
            URI uri = new URI(value.strip());
            boolean web = "https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme());
            return web && uri.getHost() != null ? uri.toString() : null;
        } catch (URISyntaxException exception) {
            return null;
        }
    }

    private static String cut(String value, int length) {
        return value == null || value.length() <= length ? value : value.substring(0, length);
    }

    private static Pattern pattern(String expression) {
        return Pattern.compile(expression, Pattern.CASE_INSENSITIVE);
    }

    record Found(
            String id,
            Place.Kind kind,
            String category,
            String name,
            double latitude,
            double longitude,
            String openingHours,
            String listedFee,
            boolean free,
            String cuisine,
            int score,
            String website,
            String wikidata,
            String wikipedia) {}
}
