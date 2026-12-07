package com.betcore.sportsbook.api;

import com.betcore.sportsbook.service.SportsbookService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class SportsbookController {
    private final SportsbookService service;
    public SportsbookController(SportsbookService service) { this.service = service; }

    @GetMapping("/events")
    public List<SportsbookDtos.EventView> events() { return service.getOpenEvents(); }

    @GetMapping("/selections/{selectionId}")
    public SportsbookDtos.SelectionQuote quote(@PathVariable UUID selectionId) { return service.getQuote(selectionId); }

    // Demo-only operator endpoint. Never expose this endpoint in a production deployment.
    @PatchMapping("/demo/selections/{selectionId}/odds")
    public SportsbookDtos.SelectionQuote updateOdds(@PathVariable UUID selectionId,
            @Valid @RequestBody SportsbookDtos.OddsUpdateRequest request) {
        return service.updateOdds(selectionId, request);
    }

    // Demo-only operator endpoint. Produces event.resulted for the settlement service.
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping("/demo/events/{eventId}/result")
    public void declareResult(@PathVariable UUID eventId, @Valid @RequestBody SportsbookDtos.ResultRequest request) {
        service.declareResult(eventId, request);
    }
}
