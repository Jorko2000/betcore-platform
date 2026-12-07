package com.betcore.betting.repository;

import com.betcore.betting.domain.Bet;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BetRepository extends JpaRepository<Bet, UUID> {
    @EntityGraph(attributePaths = "selections")
    Optional<Bet> findByUserIdAndIdempotencyKey(UUID userId, String idempotencyKey);
    @EntityGraph(attributePaths = "selections")
    List<Bet> findTop50ByUserIdOrderByCreatedAtDesc(UUID userId);
}
