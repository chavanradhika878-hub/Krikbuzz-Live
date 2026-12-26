package com.krikbuzz.backend.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.krikbuzz.backend.entity.Innings;

public interface InningsRepository extends JpaRepository<Innings, Long> {
    Optional<Innings> findByMatchIdAndInningsNumber(String matchId, Integer inningsNumber);
    java.util.List<Innings> findByMatchIdOrderByInningsNumberAsc(String matchId);
}
