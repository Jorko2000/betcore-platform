package com.betcore.settlement.repository;

import com.betcore.settlement.domain.SettlementOutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.UUID;

public interface SettlementOutboxRepository extends JpaRepository<SettlementOutboxEvent, UUID> {
    List<SettlementOutboxEvent> findTop50ByPublishedAtIsNullOrderByCreatedAtAsc();
}
