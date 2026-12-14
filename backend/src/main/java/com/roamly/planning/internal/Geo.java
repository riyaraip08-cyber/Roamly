package com.roamly.planning.internal;

import com.roamly.places.Place;

/** Rough distances from coordinates. No road network is consulted. */
final class Geo {

    // Roads wind, so they are assumed to be this much longer than a straight line.
    static final double ROAD_FACTOR = 1.4;
    private static final double EARTH_RADIUS_KM = 6371;

    private Geo() {}

    static double km(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double h = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.pow(Math.sin(dLon / 2), 2);
        return 2 * EARTH_RADIUS_KM * Math.asin(Math.sqrt(h));
    }

    static double km(Place a, Place b) {
        return km(a.latitude(), a.longitude(), b.latitude(), b.longitude());
    }

    static double roadKm(Place a, Place b) {
        return km(a, b) * ROAD_FACTOR;
    }

    /** Rounded up to five minutes. */
    static int travelMinutes(double roadKm, Settings.Transport transport) {
        return (int) Math.ceil(roadKm / transport.kmPerHour * 60 / 5) * 5;
    }
}
