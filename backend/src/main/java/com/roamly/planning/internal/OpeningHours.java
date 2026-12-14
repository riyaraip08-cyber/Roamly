package com.roamly.planning.internal;

import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Reads only the simplest OpenStreetMap form, one daily range such as "09:00-17:30". Anything more complex is left
 * unread, so the planner neither trusts nor rejects a place on a guess.
 */
record OpeningHours(int opensAt, int closesAt) {

    private static final Pattern DAILY =
            Pattern.compile("(?:Mo-Su\\s+)?(\\d{1,2}):(\\d{2})\\s*-\\s*(\\d{1,2}):(\\d{2})");

    static Optional<OpeningHours> parse(String text) {
        if (text == null) {
            return Optional.empty();
        }
        if (text.strip().equals("24/7")) {
            return Optional.of(new OpeningHours(0, 24 * 60));
        }
        var match = DAILY.matcher(text.strip());
        if (!match.matches()) {
            return Optional.empty();
        }
        int opens = Integer.parseInt(match.group(1)) * 60 + Integer.parseInt(match.group(2));
        int closes = Integer.parseInt(match.group(3)) * 60 + Integer.parseInt(match.group(4));
        return opens < closes && closes <= 24 * 60 ? Optional.of(new OpeningHours(opens, closes)) : Optional.empty();
    }
}
