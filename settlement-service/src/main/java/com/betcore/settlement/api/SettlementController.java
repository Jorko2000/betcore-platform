package com.betcore.settlement.api;

import com.betcore.settlement.service.SettlementService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/internal/settlements")
public class SettlementController {
    private final SettlementService service;
    public SettlementController(SettlementService service) { this.service = service; }
    @GetMapping("/{betId}")
    public SettlementService.SettlementStatus status(@PathVariable UUID betId) { return service.getStatus(betId); }
}
