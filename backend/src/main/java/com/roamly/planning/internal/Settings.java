package com.roamly.planning.internal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

record Settings(
        @NotNull Pace pace,
        @NotNull Transport transport,
        @NotNull StayType stayType,
        @DecimalMin("0") @Digits(integer = 7, fraction = 2) BigDecimal stayRate,
        @DecimalMin("0") @Digits(integer = 7, fraction = 2) BigDecimal foodRate,
        @DecimalMin("0") @Digits(integer = 7, fraction = 2) BigDecimal transportRate) {

    static final Settings DEFAULTS = new Settings(Pace.BALANCED, Transport.TAXI, StayType.HOTEL, null, null, null);

    enum Pace {
        RELAXED(2, 10 * 60),
        BALANCED(3, 9 * 60),
        PACKED(4, 8 * 60 + 30);

        final int sights;
        final int startMinute;

        Pace(int sights, int startMinute) {
            this.sights = sights;
            this.startMinute = startMinute;
        }
    }

    /** Speeds are rough assumptions for hill and town roads. */
    enum Transport {
        WALK(4.5, 4),
        PUBLIC(18, 25),
        TAXI(25, 35),
        SELF_DRIVE(28, 40);

        final double kmPerHour;
        /** How far apart, in a straight line, stops on one day may be. */
        final double reachKm;

        Transport(double kmPerHour, double reachKm) {
            this.kmPerHour = kmPerHour;
            this.reachKm = reachKm;
        }
    }

    enum StayType {
        HOSTEL,
        HOMESTAY,
        HOTEL,
        RESORT
    }
}
