package com.betcore.settlement.repository;

import com.betcore.settlement.domain.SettlementSelection;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SettlementSelectionRepository extends JpaRepository<SettlementSelection, UUID> {
    @EntityGraph(attributePaths = {"bet", "bet.selections"})
    List<SettlementSelection> findAllByEventId(UUID eventId);
}
