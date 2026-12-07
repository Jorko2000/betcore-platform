package com.betcore.sportsbook.repository;

import com.betcore.sportsbook.domain.SportsEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SportsEventRepository extends JpaRepository<SportsEvent, UUID> {
    List<SportsEvent> findByStatusOrderByStartsAtAsc(String status);
}
