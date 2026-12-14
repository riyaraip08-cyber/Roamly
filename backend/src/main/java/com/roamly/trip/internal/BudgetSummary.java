package com.roamly.trip.internal;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/** Totals are added up here so that no client has to do money arithmetic. */
record BudgetSummary(
        String currency,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal budget,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal spent,
        @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal remaining,
        List<CategoryTotal> categories,
        List<Item> expenses) {

    static BudgetSummary of(Trip trip, List<Expense> expenses) {
        BigDecimal budget = TripResponse.of(trip).budgetTotal();
        BigDecimal spent = sum(expenses);
        List<CategoryTotal> categories = Arrays.stream(Expense.Category.values())
                .map(category -> new CategoryTotal(
                        category,
                        sum(expenses.stream()
                                .filter(expense -> expense.category == category)
                                .toList())))
                .filter(total -> total.amount().signum() > 0)
                .toList();
        return new BudgetSummary(
                trip.currency,
                budget,
                spent,
                budget == null ? null : budget.subtract(spent),
                categories,
                expenses.stream().map(Item::of).toList());
    }

    private static BigDecimal sum(List<Expense> expenses) {
        return expenses.stream()
                .map(expense -> expense.amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2);
    }

    record CategoryTotal(
            Expense.Category category,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal amount) {}

    record Item(
            UUID id,
            Expense.Category category,
            String label,
            @JsonFormat(shape = JsonFormat.Shape.STRING) BigDecimal amount,
            LocalDate spentOn) {

        static Item of(Expense expense) {
            return new Item(expense.id, expense.category, expense.label, expense.amount, expense.spentOn);
        }
    }
}
