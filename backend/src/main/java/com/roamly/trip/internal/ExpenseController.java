package com.roamly.trip.internal;

import com.roamly.identity.RoamlyUser;
import com.roamly.shared.web.Problems;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/trips/{tripId}")
class ExpenseController {

    private static final int MAX_EXPENSES = 500;

    private final TripRepository trips;
    private final ExpenseRepository expenses;

    ExpenseController(TripRepository trips, ExpenseRepository expenses) {
        this.trips = trips;
        this.expenses = expenses;
    }

    @GetMapping("/budget")
    BudgetSummary budget(@AuthenticationPrincipal RoamlyUser user, @PathVariable UUID tripId) {
        return summarise(owned(user, tripId));
    }

    @PostMapping("/expenses")
    @ResponseStatus(HttpStatus.CREATED)
    BudgetSummary add(
            @AuthenticationPrincipal RoamlyUser user, @PathVariable UUID tripId, @Valid @RequestBody NewExpense body) {
        Trip trip = owned(user, tripId);
        if (expenses.countByTripId(tripId) >= MAX_EXPENSES) {
            throw Problems.of(HttpStatus.CONFLICT, "This trip has reached the limit of " + MAX_EXPENSES + " expenses.");
        }
        var expense = new Expense();
        expense.tripId = trip.id;
        save(expense, body);
        return summarise(trip);
    }

    @PutMapping("/expenses/{expenseId}")
    BudgetSummary update(
            @AuthenticationPrincipal RoamlyUser user,
            @PathVariable UUID tripId,
            @PathVariable UUID expenseId,
            @Valid @RequestBody NewExpense body) {
        Trip trip = owned(user, tripId);
        save(found(tripId, expenseId), body);
        return summarise(trip);
    }

    @DeleteMapping("/expenses/{expenseId}")
    BudgetSummary remove(
            @AuthenticationPrincipal RoamlyUser user, @PathVariable UUID tripId, @PathVariable UUID expenseId) {
        Trip trip = owned(user, tripId);
        expenses.delete(found(tripId, expenseId));
        return summarise(trip);
    }

    private Expense found(UUID tripId, UUID expenseId) {
        return expenses.findByIdAndTripId(expenseId, tripId)
                .orElseThrow(() -> Problems.of(HttpStatus.NOT_FOUND, "Expense not found."));
    }

    private void save(Expense expense, NewExpense body) {
        expense.category = body.category();
        expense.label = body.label().strip();
        expense.amount = body.amount();
        expense.spentOn = body.spentOn();
        expenses.saveAndFlush(expense);
    }

    private Trip owned(RoamlyUser user, UUID tripId) {
        return trips.findByIdAndUserId(tripId, user.id())
                .orElseThrow(() -> Problems.of(HttpStatus.NOT_FOUND, "Trip not found."));
    }

    private BudgetSummary summarise(Trip trip) {
        return BudgetSummary.of(trip, expenses.findByTripIdOrderBySpentOnDescCreatedAtDesc(trip.id));
    }

    record NewExpense(
            @NotNull Expense.Category category,
            @NotBlank @Size(max = 80) String label,

            @NotNull @DecimalMin("0.01") @Digits(integer = 9, fraction = 2)
            BigDecimal amount,

            @NotNull LocalDate spentOn) {}
}
