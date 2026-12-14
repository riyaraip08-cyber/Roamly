package com.roamly.places;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Where the planner gets places. Another provider can replace the stored snapshot behind this. */
public interface PlaceCatalogue {

    /** Places of a destination, including those of its bases. */
    List<Place> forDestination(String slug);

    Map<String, Place> byIds(Collection<String> ids);

    Optional<Point> centre(String destinationSlug);

    record Point(double latitude, double longitude) {}
}
