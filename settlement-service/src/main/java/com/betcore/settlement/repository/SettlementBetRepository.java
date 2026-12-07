package com.betcore.settlement.repository;

import com.betcore.settlement.domain.SettlementBet;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface SettlementBetRepository extends JpaRepository<SettlementBet, UUID> {
    @EntityGraph(attributePaths = "selections")
    Optional<SettlementBet> findWithSelectionsById(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @EntityGraph(attributePaths = "selections")
    @Query("select b from SettlementBet b where b.id = :id")
    Optional<SettlementBet> findByIdForUpdate(@Param("id") UUID id);
}
