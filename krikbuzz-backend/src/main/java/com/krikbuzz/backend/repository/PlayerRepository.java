package com.krikbuzz.backend.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.krikbuzz.backend.entity.Player;

public interface PlayerRepository extends JpaRepository<Player, Long> {
    List<Player> findByTeamId(Long teamId);
}
