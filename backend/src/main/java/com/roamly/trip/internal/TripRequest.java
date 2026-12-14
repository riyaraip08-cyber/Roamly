package com.roamly.trip.internal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

record TripRequest(
        @NotBlank @Size(max = 100) String title,
        @NotBlank @Size(max = 100) String origin,
        @NotBlank @Size(max = 60) String destinationSlug,
        LocalDate startDate,
        LocalDate endDate,
        @NotNull @Min(1) @Max(20) Integer travelerCount,
        @DecimalMin("1") @Digits(integer = 9, fraction = 2) BigDecimal budgetAmount,
        Trip.BudgetScope budgetScope,
        @Size(max = 10) List<@NotNull @Pattern(regexp = "[a-z-]{2,30}") String> interests,
        @Size(max = 1000) String notes,
        Long version) {}
