package com.betcore.sportsbook.service;

import com.betcore.events.EventResultDeclaredEvent;
import com.betcore.sportsbook.api.SportsbookDtos;
import com.betcore.sportsbook.domain.MarketSelection;
import com.betcore.sportsbook.domain.SportsEvent;
import com.betcore.sportsbook.repository.MarketSelectionRepository;
import com.betcore.sportsbook.repository.SportsEventRepository;
import com.betcore.sportsbook.repository.OutboxEventRepository;
import com.betcore.sportsbook.domain.OutboxEvent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class SportsbookService {
    private final SportsEventRepository eventRepository;
    private final MarketSelectionRepository selectionRepository;
    private final OutboxEventRepository outboxRepository;
    private final ObjectMapper objectMapper;

    public SportsbookService(SportsEventRepository eventRepository, MarketSelectionRepository selectionRepository,
                             OutboxEventRepository outboxRepository, ObjectMapper objectMapper) {
        this.eventRepository = eventRepository;
        this.selectionRepository = selectionRepository;
        this.outboxRepository = outboxRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = "open-events", key = "'all'")
    public List<SportsbookDtos.EventView> getOpenEvents() {
        List<SportsEvent> events = eventRepository.findByStatusOrderByStartsAtAsc("OPEN");
        List<UUID> ids = events.stream().map(SportsEvent::getId).toList();
        var selections = selectionRepository.findAllByEventIdIn(ids);
        return events.stream().map(event -> new SportsbookDtos.EventView(
                event.getId(), event.getSport(), event.getCompetition(), event.getHomeTeam(), event.getAwayTeam(),
                event.getStartsAt(), event.getStatus(), selections.stream()
                        .filter(selection -> selection.getEventId().equals(event.getId()))
                        .map(this::toSelectionView).toList())).toList();
    }

    @Transactional(readOnly = true)
    public SportsbookDtos.SelectionQuote getQuote(UUID selectionId) {
        MarketSelection selection = selectionRepository.findById(selectionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Selection not found"));
        SportsEvent event = eventRepository.findById(selection.getEventId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
        return new SportsbookDtos.SelectionQuote(selection.getId(), event.getId(), selection.getMarketName(),
                selection.getOutcome(), selection.getOdds(), selection.isActive(), event.getStatus(), event.getStartsAt());
    }

    @Transactional
    @CacheEvict(cacheNames = "open-events", allEntries = true)
    public SportsbookDtos.SelectionQuote updateOdds(UUID selectionId, SportsbookDtos.OddsUpdateRequest request) {
        MarketSelection selection = selectionRepository.findById(selectionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Selection not found"));
        if (!selection.isActive()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Selection is suspended");
        selection.setOdds(request.odds());
        selectionRepository.save(selection);
        return getQuote(selectionId);
    }

    @Transactional
    @CacheEvict(cacheNames = "open-events", allEntries = true)
    public void declareResult(UUID eventId, SportsbookDtos.ResultRequest request) {
        SportsEvent event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Event not found"));
        if (!"OPEN".equals(event.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Result has already been declared");
        }
        MarketSelection winner = selectionRepository.findByIdAndEventId(request.winningSelectionId(), eventId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Winning selection does not belong to this event"));
        if (!winner.isActive()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Winning selection is inactive");
        event.setStatus("SETTLED");
        eventRepository.save(event);
        selectionRepository.findAllByEventIdOrderByMarketNameAscOutcomeAsc(eventId)
                .forEach(selection -> selection.setActive(false));
        try {
            EventResultDeclaredEvent eventResult = new EventResultDeclaredEvent(eventId, winner.getId(), Instant.now());
            outboxRepository.save(new OutboxEvent("event.resulted", objectMapper.writeValueAsString(eventResult)));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not serialize event result", e);
        }
    }

    private SportsbookDtos.SelectionView toSelectionView(MarketSelection s) {
        return new SportsbookDtos.SelectionView(s.getId(), s.getMarketName(), s.getOutcome(), s.getOdds(), s.isActive());
    }
}
