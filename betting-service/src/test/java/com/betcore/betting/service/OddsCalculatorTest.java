package com.betcore.betting.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OddsCalculatorTest {
    private final OddsCalculator calculator = new OddsCalculator();

    @Test
    void multipliesDecimalOddsAndRoundsToFourPlaces() {
        assertEquals(new BigDecimal("6.2900"), calculator.totalOdds(List.of(
                new BigDecimal("1.8500"), new BigDecimal("3.4000"))));
    }

    @Test
    void calculatesPayoutToCurrencyPrecision() {
        assertEquals(new BigDecimal("62.90"), calculator.potentialPayout(
                new BigDecimal("10.00"), new BigDecimal("6.2900")));
    }

    @Test
    void rejectsAccumulatorOddsAboveDemoLimit() {
        assertThrows(IllegalArgumentException.class,
                () -> calculator.totalOdds(List.of(new BigDecimal("100.0000"), new BigDecimal("100.0000"), new BigDecimal("100.0000"), new BigDecimal("100.0000"))));
    }

    @Test
    void rejectsOddsAtOrBelowOne() {
        assertThrows(IllegalArgumentException.class,
                () -> calculator.totalOdds(List.of(new BigDecimal("1.00"))));
    }
}
