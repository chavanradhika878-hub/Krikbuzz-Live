package com.krikbuzz.backend.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "leaderboard")
public class LeaderboardEntry {
    @Id
    @Column(name = "user_id")
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId
    @JoinColumn(name = "user_id")
    private User user;

    @Column(nullable = false)
    private Integer points = 0;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public Integer getPoints() { return points; }
    public void setPoints(Integer points) { this.points = points; }
    public void addPoints(int amount) {
        points += amount;
        updatedAt = Instant.now();
    }
    public Instant getUpdatedAt() { return updatedAt; }
}
