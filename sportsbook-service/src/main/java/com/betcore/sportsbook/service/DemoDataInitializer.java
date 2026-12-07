package com.betcore.sportsbook.service;

import com.betcore.sportsbook.domain.MarketSelection;
import com.betcore.sportsbook.domain.SportsEvent;
import com.betcore.sportsbook.repository.MarketSelectionRepository;
import com.betcore.sportsbook.repository.SportsEventRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Configuration
public class DemoDataInitializer {
    public static final UUID EVENT_1 = UUID.fromString("10000000-0000-4000-8000-000000000001");
    public static final UUID EVENT_2 = UUID.fromString("10000000-0000-4000-8000-000000000002");
    public static final UUID EVENT_1_HOME = UUID.fromString("20000000-0000-4000-8000-000000000001");
    public static final UUID EVENT_1_DRAW = UUID.fromString("20000000-0000-4000-8000-000000000002");
    public static final UUID EVENT_1_AWAY = UUID.fromString("20000000-0000-4000-8000-000000000003");
    public static final UUID EVENT_2_HOME = UUID.fromString("20000000-0000-4000-8000-000000000004");
    public static final UUID EVENT_2_DRAW = UUID.fromString("20000000-0000-4000-8000-000000000005");
    public static final UUID EVENT_2_AWAY = UUID.fromString("20000000-0000-4000-8000-000000000006");

    @Bean
    CommandLineRunner seedDemoData(SportsEventRepository events, MarketSelectionRepository selections) {
        return args -> {
            if (events.count() > 0) return;
            Instant now = Instant.now();
            events.save(new SportsEvent(EVENT_1, "FOOTBALL", "Demo Premier Division", "Sofia United", "Black Sea FC", now.plus(2, ChronoUnit.DAYS), "OPEN"));
            events.save(new SportsEvent(EVENT_2, "FOOTBALL", "Demo Premier Division", "Plovdiv City", "Danube Athletic", now.plus(3, ChronoUnit.DAYS), "OPEN"));
            selections.save(new MarketSelection(EVENT_1_HOME, EVENT_1, "Match Winner", "Sofia United", new BigDecimal("1.85"), true));
            selections.save(new MarketSelection(EVENT_1_DRAW, EVENT_1, "Match Winner", "Draw", new BigDecimal("3.40"), true));
            selections.save(new MarketSelection(EVENT_1_AWAY, EVENT_1, "Match Winner", "Black Sea FC", new BigDecimal("4.20"), true));
            selections.save(new MarketSelection(EVENT_2_HOME, EVENT_2, "Match Winner", "Plovdiv City", new BigDecimal("2.10"), true));
            selections.save(new MarketSelection(EVENT_2_DRAW, EVENT_2, "Match Winner", "Draw", new BigDecimal("3.10"), true));
            selections.save(new MarketSelection(EVENT_2_AWAY, EVENT_2, "Match Winner", "Danube Athletic", new BigDecimal("3.55"), true));
        };
    }
}
