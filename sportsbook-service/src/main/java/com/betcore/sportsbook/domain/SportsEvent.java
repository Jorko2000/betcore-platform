package com.betcore.sportsbook.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "sports_events")
public class SportsEvent {
    @Id
    private UUID id;
    @Column(nullable = false, length = 40)
    private String sport;
    @Column(nullable = false, length = 100)
    private String competition;
    @Column(name = "home_team", nullable = false, length = 100)
    private String homeTeam;
    @Column(name = "away_team", nullable = false, length = 100)
    private String awayTeam;
    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;
    @Column(nullable = false, length = 20)
    private String status;

    protected SportsEvent() {}

    public SportsEvent(UUID id, String sport, String competition, String homeTeam, String awayTeam,
                       Instant startsAt, String status) {
        this.id = id;
        this.sport = sport;
        this.competition = competition;
        this.homeTeam = homeTeam;
        this.awayTeam = awayTeam;
        this.startsAt = startsAt;
        this.status = status;
    }

    public UUID getId() { return id; }
    public String getSport() { return sport; }
    public String getCompetition() { return competition; }
    public String getHomeTeam() { return homeTeam; }
    public String getAwayTeam() { return awayTeam; }
    public Instant getStartsAt() { return startsAt; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
