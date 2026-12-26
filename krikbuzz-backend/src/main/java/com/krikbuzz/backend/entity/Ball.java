package com.krikbuzz.backend.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "balls",
    uniqueConstraints = @UniqueConstraint(name = "uk_ball_match_seq", columnNames = {"match_id", "seq"}),
    indexes = @Index(name = "idx_ball_match_innings", columnList = "match_id,innings_id"))
public class Ball {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "match_id", nullable = false)
    private Match match;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "innings_id", nullable = false)
    private Innings innings;

    @Column(nullable = false)
    private Long seq;

    @Column(name = "over_number", nullable = false)
    private Integer overNumber;

    @Column(name = "ball_in_over", nullable = false)
    private Integer ballInOver;

    @Column(nullable = false)
    private Integer runs;

    @Column(nullable = false)
    private Boolean wicket = false;

    @Column(name = "legal_delivery", nullable = false)
    private Boolean legalDelivery = true;

    @Column(name = "extra_type")
    private String extraType;

    @Column(length = 500)
    private String commentary;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Match getMatch() { return match; }
    public void setMatch(Match match) { this.match = match; }
    public Innings getInnings() { return innings; }
    public void setInnings(Innings innings) { this.innings = innings; }
    public Long getSeq() { return seq; }
    public void setSeq(Long seq) { this.seq = seq; }
    public Integer getOverNumber() { return overNumber; }
    public void setOverNumber(Integer overNumber) { this.overNumber = overNumber; }
    public Integer getBallInOver() { return ballInOver; }
    public void setBallInOver(Integer ballInOver) { this.ballInOver = ballInOver; }
    public Integer getRuns() { return runs; }
    public void setRuns(Integer runs) { this.runs = runs; }
    public Boolean getWicket() { return wicket; }
    public void setWicket(Boolean wicket) { this.wicket = wicket; }
    public Boolean getLegalDelivery() { return legalDelivery; }
    public void setLegalDelivery(Boolean legalDelivery) { this.legalDelivery = legalDelivery; }
    public String getExtraType() { return extraType; }
    public void setExtraType(String extraType) { this.extraType = extraType; }
    public String getCommentary() { return commentary; }
    public void setCommentary(String commentary) { this.commentary = commentary; }
    public Instant getCreatedAt() { return createdAt; }
    public Long getId() { return id; }
}
