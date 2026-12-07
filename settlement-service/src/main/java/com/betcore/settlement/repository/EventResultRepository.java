package com.betcore.settlement.repository;

import com.betcore.settlement.domain.EventResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface EventResultRepository extends JpaRepository<EventResult, UUID> {}
