package com.krikbuzz.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.krikbuzz.backend.entity.Match;

public interface MatchRepository extends JpaRepository<Match, String> {
}
