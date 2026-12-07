package com.betcore.wallet.service;

import com.betcore.wallet.api.WalletDtos;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
class WalletDatabaseIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");
    @Container
    static final GenericContainer<?> REDIS = new GenericContainer<>(DockerImageName.parse("redis:7.4-alpine")).withExposedPorts(6379);

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
    }

    @Autowired WalletCommandService walletService;

    @Test
    void demoCreditAndReservationAreAtomicAndLedgerReconciles() {
        UUID userId = UUID.randomUUID();
        walletService.demoCredit(userId, new WalletDtos.AmountRequest(new BigDecimal("100.00"), "it-credit-" + userId));
        walletService.reserve(userId, new WalletDtos.AmountRequest(new BigDecimal("35.50"), "it-reserve-" + userId));

        assertEquals(new BigDecimal("64.50"), walletService.getBalance(userId).availableBalance());
        assertEquals(new BigDecimal("64.50"), walletService.ledgerBalance(userId));
    }
}
