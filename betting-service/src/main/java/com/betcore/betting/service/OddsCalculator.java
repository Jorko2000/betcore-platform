package com.betcore.betting.service;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Component
public class OddsCalculator {
    public BigDecimal totalOdds(List<BigDecimal> odds) {
        if (odds == null || odds.isEmpty()) throw new IllegalArgumentException("At least one selection is required");
        BigDecimal result = BigDecimal.ONE;
        for (BigDecimal odd : odds) {
            if (odd == null || odd.compareTo(BigDecimal.ONE) <= 0) throw new IllegalArgumentException("Decimal odds must be greater than 1.00");
            result = result.multiply(odd);
        }
        if (result.compareTo(new BigDecimal("1000000")) > 0) {
            throw new IllegalArgumentException("Accumulator odds exceed the demo platform limit");
        }
        return result.setScale(4, RoundingMode.HALF_UP);
    }

    public BigDecimal potentialPayout(BigDecimal stake, BigDecimal totalOdds) {
        return stake.multiply(totalOdds).setScale(2, RoundingMode.HALF_UP);
    }
}
