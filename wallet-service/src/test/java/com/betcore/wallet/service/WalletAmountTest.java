package com.betcore.wallet.service;

import com.betcore.wallet.domain.Wallet;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WalletAmountTest {
    @Test
    void creditsAndDebitsMaintainExactCurrencyPrecision() {
        Wallet wallet = new Wallet(UUID.randomUUID());
        wallet.credit(new BigDecimal("100.00"));
        wallet.debit(new BigDecimal("25.50"));
        assertEquals(new BigDecimal("74.50"), wallet.getAvailableBalance());
    }
}
